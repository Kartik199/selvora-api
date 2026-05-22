package com.selvora.application.goal;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.goal.*;
import com.selvora.domain.investment.*;
import com.selvora.domain.ledger.Account;
import com.selvora.domain.ledger.EntryRepository;
import com.selvora.domain.ledger.AccountRepository;
import com.selvora.domain.ledger.Entry;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.goal.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalAssetLinkRepository linkRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final AssetRepository assetRepository;
    private final InvestmentLotRepository lotRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final AccountRepository accountRepository;
    private final EntryRepository entryRepository;

    private static final List<String> PREDEFINED_CATEGORIES = List.of(
            "EMERGENCY_FUND", "VACATION", "HOME_PURCHASE", "VEHICLE",
            "EDUCATION", "RETIREMENT", "WEDDING", "OTHER"
    );

    public List<String> getCategories(Long userId) {
        List<String> userCategories = goalRepository.findDistinctCategoriesByOwnerId(userId);
        List<String> merged = new ArrayList<>(PREDEFINED_CATEGORIES);
        userCategories.stream()
                .filter(c -> !merged.contains(c))
                .forEach(merged::add);
        return merged;
    }

    @Transactional
    public GoalResponse createGoal(Long userId, CreateGoalRequest request) {
        String category = request.getCategory().trim().toUpperCase().replace(' ', '_');
        Goal goal = Goal.builder()
                .ownerId(userId)
                .name(request.getName())
                .category(category)
                .targetAmount(request.getTargetAmount())
                .targetDate(request.getTargetDate())
                .status(Goal.GoalStatus.IN_PROGRESS)
                .description(request.getDescription())
                .build();
        Goal saved = goalRepository.save(goal);
        log.info("Goal created: {} for user {}", saved.getName(), userId);
        return buildResponse(saved, List.of());
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> getGoals(Long userId) {
        return goalRepository.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .map(goal -> buildResponse(goal, linkRepository.findByGoalId(goal.getId())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public GoalResponse getGoal(Long userId, Long goalId) {
        Goal goal = requireOwnedGoal(userId, goalId);
        List<GoalAssetLink> links = linkRepository.findByGoalId(goalId);
        return buildResponse(goal, links);
    }

    @Transactional
    public GoalLinkResponse addLink(Long userId, Long goalId, LinkAssetRequest request) {
        Goal goal = requireOwnedGoal(userId, goalId);
        GoalAssetLink.LinkedType linkedType = GoalAssetLink.LinkedType.valueOf(request.getLinkedType());

        validateLinkedResource(userId, linkedType, request.getLinkedId());

        if (linkRepository.existsByGoalIdAndLinkedTypeAndLinkedId(goalId, linkedType, request.getLinkedId())) {
            throw new IllegalArgumentException("This resource is already linked to the goal");
        }

        GoalAssetLink link = GoalAssetLink.builder()
                .goal(goal)
                .linkedType(linkedType)
                .linkedId(request.getLinkedId())
                .notes(request.getNotes())
                .build();
        GoalAssetLink saved = linkRepository.save(link);

        String name = resolveLinkedName(linkedType, request.getLinkedId());
        BigDecimal value = resolveCurrentValue(userId, linkedType, request.getLinkedId());
        log.info("Linked {} {} to goal {} for user {}", linkedType, request.getLinkedId(), goalId, userId);
        return GoalLinkResponse.from(saved, name, value);
    }

    @Transactional
    public void removeLink(Long userId, Long goalId, Long linkId) {
        requireOwnedGoal(userId, goalId);
        GoalAssetLink link = linkRepository.findById(linkId)
                .orElseThrow(() -> new IllegalArgumentException("Link not found: " + linkId));
        if (!link.getGoal().getId().equals(goalId)) {
            throw new UnauthorizedException("Link does not belong to this goal");
        }
        linkRepository.delete(link);
        log.info("Removed link {} from goal {} by user {}", linkId, goalId, userId);
    }

    @Transactional
    public GoalResponse updateStatus(Long userId, Long goalId, String status) {
        Goal goal = requireOwnedGoal(userId, goalId);
        goal.setStatus(Goal.GoalStatus.valueOf(status));
        Goal saved = goalRepository.save(goal);
        log.info("Goal {} status updated to {} by user {}", goalId, status, userId);

        if (saved.getStatus() == Goal.GoalStatus.ACHIEVED) {
            outboxEventPublisher.publish(userId, "GOAL", goalId, "GOAL_ACHIEVED", Map.of(
                    "goalName", saved.getName(),
                    "targetAmount", saved.getTargetAmount()
            ));
        }

        return buildResponse(saved, linkRepository.findByGoalId(goalId));
    }

    // ── progress calculation ──────────────────────────────────────────────────

    private GoalResponse buildResponse(Goal goal, List<GoalAssetLink> links) {
        List<GoalLinkResponse> linkResponses = links.stream()
                .map(link -> {
                    String name = resolveLinkedName(link.getLinkedType(), link.getLinkedId());
                    BigDecimal value = resolveCurrentValue(goal.getOwnerId(), link.getLinkedType(), link.getLinkedId());
                    return GoalLinkResponse.from(link, name, value);
                })
                .collect(Collectors.toList());

        BigDecimal currentValue = linkResponses.stream()
                .map(l -> l.getCurrentValue() != null ? l.getCurrentValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal progressPercent = null;
        if (goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
            progressPercent = currentValue
                    .divide(goal.getTargetAmount(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        GoalResponse response = GoalResponse.from(goal);
        response.setCurrentValue(currentValue.setScale(2, RoundingMode.HALF_UP));
        response.setProgressPercent(progressPercent);
        response.setLinks(linkResponses);
        return response;
    }

    private BigDecimal resolveCurrentValue(Long userId, GoalAssetLink.LinkedType type, Long linkedId) {
        if (type == GoalAssetLink.LinkedType.ASSET) {
            return resolveAssetValue(userId, linkedId);
        } else {
            return resolveAccountBalance(linkedId);
        }
    }

    private BigDecimal resolveAssetValue(Long userId, Long assetId) {
        List<InvestmentLot> lots = lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId);
        BigDecimal netUnits = BigDecimal.ZERO;
        for (InvestmentLot lot : lots) {
            if (lot.getLotType() == InvestmentLot.LotType.BUY) {
                netUnits = netUnits.add(lot.getUnits());
            } else {
                netUnits = netUnits.subtract(lot.getUnits());
            }
        }
        if (netUnits.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;

        final BigDecimal finalNetUnits = netUnits;
        return priceHistoryRepository.findTopByAssetIdOrderByPriceDateDesc(assetId)
                .map(ph -> finalNetUnits.multiply(ph.getPrice()).setScale(2, RoundingMode.HALF_UP))
                .orElse(null);
    }

    private BigDecimal resolveAccountBalance(Long accountId) {
        List<com.selvora.domain.ledger.Entry> entries = entryRepository.findByAccountId(accountId);
        BigDecimal debits = entries.stream()
                .filter(e -> e.getType() == Entry.EntryType.DEBIT)
                .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = entries.stream()
                .filter(e -> e.getType() == Entry.EntryType.CREDIT)
                .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return debits.subtract(credits).setScale(2, RoundingMode.HALF_UP);
    }

    private String resolveLinkedName(GoalAssetLink.LinkedType type, Long linkedId) {
        if (type == GoalAssetLink.LinkedType.ASSET) {
            return assetRepository.findById(linkedId).map(Asset::getName).orElse("Unknown Asset");
        } else {
            return accountRepository.findById(linkedId).map(Account::getName).orElse("Unknown Account");
        }
    }

    private void validateLinkedResource(Long userId, GoalAssetLink.LinkedType type, Long linkedId) {
        if (type == GoalAssetLink.LinkedType.ASSET) {
            assetRepository.findById(linkedId)
                    .filter(a -> a.getOwnerId().equals(userId))
                    .orElseThrow(() -> new UnauthorizedException("Access denied to asset"));
        } else {
            accountRepository.findById(linkedId)
                    .filter(a -> a.getOwnerId().equals(userId))
                    .orElseThrow(() -> new UnauthorizedException("Access denied to account"));
        }
    }

    private Goal requireOwnedGoal(Long userId, Long goalId) {
        return goalRepository.findByIdAndOwnerId(goalId, userId)
                .orElseThrow(() -> new UnauthorizedException("Access denied to goal"));
    }
}
