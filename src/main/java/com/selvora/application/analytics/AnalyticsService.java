package com.selvora.application.analytics;

import com.selvora.domain.investment.*;
import com.selvora.domain.ledger.*;
import com.selvora.domain.loan.Loan;
import com.selvora.domain.loan.LoanRepository;
import com.selvora.domain.loan.LoanSchedule;
import com.selvora.domain.loan.LoanScheduleRepository;
import com.selvora.presentation.dto.analytics.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final AccountRepository accountRepository;
    private final EntryRepository entryRepository;
    private final TransactionRepository transactionRepository;
    private final AssetRepository assetRepository;
    private final InvestmentLotRepository lotRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final LoanRepository loanRepository;
    private final LoanScheduleRepository scheduleRepository;

    @Transactional(readOnly = true)
    public NetWorthResponse getEnhancedNetWorth(Long userId) {
        List<Account> accounts = accountRepository.findByOwnerId(userId);

        BigDecimal liquidAssets = BigDecimal.ZERO;
        BigDecimal totalLiabilities = BigDecimal.ZERO;
        List<NetWorthResponse.AllocationItem> allocation = new ArrayList<>();

        for (Account account : accounts) {
            BigDecimal balance = accountBalance(account.getId());
            if (account.getType() == Account.AccountType.ASSET) {
                liquidAssets = liquidAssets.add(balance);
                if (balance.compareTo(BigDecimal.ZERO) > 0) {
                    allocation.add(NetWorthResponse.AllocationItem.builder()
                            .label(account.getSubType().name())
                            .value(balance.setScale(2, RoundingMode.HALF_UP))
                            .build());
                }
            } else if (account.getType() == Account.AccountType.LIABILITY) {
                // LIABILITY balance is debits-credits → negative for normal credit-side liabilities
                totalLiabilities = totalLiabilities.add(balance.negate());
            }
        }

        // Add investment current values to allocation
        BigDecimal investmentValue = BigDecimal.ZERO;
        List<InvestmentLot> lots = lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId);
        Map<Long, List<InvestmentLot>> byAsset = lots.stream()
                .collect(Collectors.groupingBy(l -> l.getAsset().getId()));

        for (Map.Entry<Long, List<InvestmentLot>> entry : byAsset.entrySet()) {
            Long assetId = entry.getKey();
            List<InvestmentLot> assetLots = entry.getValue();

            BigDecimal netUnits = BigDecimal.ZERO;
            for (InvestmentLot lot : assetLots) {
                netUnits = lot.getLotType() == InvestmentLot.LotType.BUY
                        ? netUnits.add(lot.getUnits()) : netUnits.subtract(lot.getUnits());
            }
            if (netUnits.compareTo(BigDecimal.ZERO) <= 0) continue;

            final BigDecimal finalNetUnits = netUnits;
            var latestPrice = priceHistoryRepository.findTopByAssetIdOrderByPriceDateDesc(assetId);
            if (latestPrice.isPresent()) {
                BigDecimal value = finalNetUnits.multiply(latestPrice.get().getPrice())
                        .setScale(2, RoundingMode.HALF_UP);
                investmentValue = investmentValue.add(value);

                String assetType = assetLots.get(0).getAsset().getType().name();
                allocation.add(NetWorthResponse.AllocationItem.builder()
                        .label(assetType)
                        .value(value)
                        .build());
            }
        }

        // Merge allocation items of the same label
        Map<String, BigDecimal> merged = new LinkedHashMap<>();
        for (NetWorthResponse.AllocationItem item : allocation) {
            merged.merge(item.getLabel(), item.getValue(), BigDecimal::add);
        }

        BigDecimal totalAssets = liquidAssets.add(investmentValue).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netWorth = totalAssets.subtract(totalLiabilities).setScale(2, RoundingMode.HALF_UP);

        List<NetWorthResponse.AllocationItem> allocationWithPercent = merged.entrySet().stream()
                .map(e -> {
                    BigDecimal pct = totalAssets.compareTo(BigDecimal.ZERO) > 0
                            ? e.getValue().divide(totalAssets, 4, RoundingMode.HALF_UP)
                              .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    return NetWorthResponse.AllocationItem.builder()
                            .label(e.getKey())
                            .value(e.getValue().setScale(2, RoundingMode.HALF_UP))
                            .percent(pct)
                            .build();
                })
                .collect(Collectors.toList());

        return NetWorthResponse.builder()
                .liquidAssets(liquidAssets.setScale(2, RoundingMode.HALF_UP))
                .investmentValue(investmentValue.setScale(2, RoundingMode.HALF_UP))
                .totalAssets(totalAssets)
                .totalLiabilities(totalLiabilities.setScale(2, RoundingMode.HALF_UP))
                .netWorth(netWorth)
                .assetAllocation(allocationWithPercent)
                .build();
    }

    @Transactional(readOnly = true)
    public CashFlowResponse getCashFlow(Long userId, LocalDate from, LocalDate to) {
        List<Account> incomeAccounts = accountRepository.findByOwnerIdAndType(userId, Account.AccountType.INCOME);
        List<Account> expenseAccounts = accountRepository.findByOwnerIdAndType(userId, Account.AccountType.EXPENSE);

        List<Transaction> postedInPeriod = transactionRepository
                .findByOwnerIdAndTransactionDateBetween(userId, from, to).stream()
                .filter(t -> t.getStatus() == Transaction.TransactionStatus.POSTED)
                .collect(Collectors.toList());

        Set<Long> postedTxnIds = postedInPeriod.stream().map(Transaction::getId).collect(Collectors.toSet());

        Map<String, BigDecimal> incomeBySubType = new LinkedHashMap<>();
        Map<String, BigDecimal> expenseBySubType = new LinkedHashMap<>();

        for (Account acc : incomeAccounts) {
            List<Entry> entries = entryRepository.findByAccountId(acc.getId()).stream()
                    .filter(e -> postedTxnIds.contains(e.getTransaction().getId()))
                    .collect(Collectors.toList());
            BigDecimal credits = entries.stream()
                    .filter(e -> e.getType() == Entry.EntryType.CREDIT)
                    .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (credits.compareTo(BigDecimal.ZERO) > 0) {
                incomeBySubType.merge(acc.getSubType().name(), credits, BigDecimal::add);
            }
        }

        for (Account acc : expenseAccounts) {
            List<Entry> entries = entryRepository.findByAccountId(acc.getId()).stream()
                    .filter(e -> postedTxnIds.contains(e.getTransaction().getId()))
                    .collect(Collectors.toList());
            BigDecimal debits = entries.stream()
                    .filter(e -> e.getType() == Entry.EntryType.DEBIT)
                    .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (debits.compareTo(BigDecimal.ZERO) > 0) {
                expenseBySubType.merge(acc.getSubType().name(), debits, BigDecimal::add);
            }
        }

        BigDecimal totalIncome = incomeBySubType.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpenses = expenseBySubType.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        return CashFlowResponse.builder()
                .periodStart(from.toString())
                .periodEnd(to.toString())
                .totalIncome(totalIncome.setScale(2, RoundingMode.HALF_UP))
                .totalExpenses(totalExpenses.setScale(2, RoundingMode.HALF_UP))
                .netCashFlow(totalIncome.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP))
                .incomeBreakdown(toBreakdown(incomeBySubType))
                .expenseBreakdown(toBreakdown(expenseBySubType))
                .build();
    }

    @Transactional(readOnly = true)
    public List<LoanBalanceResponse> getLoanBalances(Long userId) {
        return loanRepository.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE)
                .map(loan -> {
                    List<LoanSchedule> schedule = scheduleRepository
                            .findByLoanIdOrderByInstallmentNumberAsc(loan.getId());
                    List<LoanBalanceResponse.BalancePoint> curve = schedule.stream()
                            .map(s -> LoanBalanceResponse.BalancePoint.builder()
                                    .date(s.getDueDate())
                                    .openingBalance(s.getOpeningBalance())
                                    .principalPaid(s.getPrincipalComponent())
                                    .interestPaid(s.getInterestComponent())
                                    .status(s.getStatus().name())
                                    .build())
                            .collect(Collectors.toList());
                    return LoanBalanceResponse.builder()
                            .loanId(loan.getId())
                            .loanName(loan.getName())
                            .originalPrincipal(loan.getPrincipal())
                            .balanceCurve(curve)
                            .build();
                })
                .collect(Collectors.toList());
    }

    private BigDecimal accountBalance(Long accountId) {
        List<Entry> entries = entryRepository.findPostedByAccountId(accountId);
        BigDecimal debits = entries.stream().filter(e -> e.getType() == Entry.EntryType.DEBIT)
                .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = entries.stream().filter(e -> e.getType() == Entry.EntryType.CREDIT)
                .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return debits.subtract(credits);
    }

    private List<CashFlowResponse.CategoryBreakdown> toBreakdown(Map<String, BigDecimal> map) {
        return map.entrySet().stream()
                .map(e -> CashFlowResponse.CategoryBreakdown.builder()
                        .subType(e.getKey())
                        .amount(e.getValue().setScale(2, RoundingMode.HALF_UP))
                        .build())
                .collect(Collectors.toList());
    }
}
