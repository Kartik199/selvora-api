package com.selvora.application.loan;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.loan.*;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.loan.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final LoanScheduleRepository scheduleRepository;
    private final OutboxEventPublisher outboxEventPublisher;

    @Transactional
    public LoanResponse createLoan(Long userId, CreateLoanRequest request) {
        BigDecimal emi = calculateEmi(request.getPrincipal(), request.getInterestRate(), request.getTenureMonths());

        Loan loan = Loan.builder()
                .ownerId(userId)
                .name(request.getName())
                .loanType(Loan.LoanType.valueOf(request.getLoanType()))
                .principal(request.getPrincipal())
                .interestRate(request.getInterestRate())
                .tenureMonths(request.getTenureMonths())
                .startDate(request.getStartDate())
                .emiAmount(emi)
                .accountId(request.getAccountId())
                .status(Loan.LoanStatus.ACTIVE)
                .lender(request.getLender())
                .notes(request.getNotes())
                .build();

        Loan saved = loanRepository.save(loan);
        List<LoanSchedule> schedule = generateSchedule(saved);
        scheduleRepository.saveAll(schedule);

        log.info("Loan created: {} ({}) for user {}, EMI={}", saved.getName(), saved.getId(), userId, emi);

        LoanResponse response = LoanResponse.from(saved);
        response.setSchedule(schedule.stream().map(LoanScheduleResponse::from).collect(Collectors.toList()));
        return response;
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getLoans(Long userId) {
        return loanRepository.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .map(LoanResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoan(Long userId, Long loanId) {
        Loan loan = requireOwnedLoan(userId, loanId);
        List<LoanScheduleResponse> schedule = scheduleRepository
                .findByLoanIdOrderByInstallmentNumberAsc(loanId).stream()
                .map(LoanScheduleResponse::from)
                .collect(Collectors.toList());
        LoanResponse response = LoanResponse.from(loan);
        response.setSchedule(schedule);
        return response;
    }

    @Transactional(readOnly = true)
    public List<LoanScheduleResponse> getSchedule(Long userId, Long loanId) {
        requireOwnedLoan(userId, loanId);
        return scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId).stream()
                .map(LoanScheduleResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public LoanScheduleResponse recordPayment(Long userId, Long loanId, RecordPaymentRequest request) {
        requireOwnedLoan(userId, loanId);

        LoanSchedule installment = scheduleRepository
                .findByLoanIdAndInstallmentNumber(loanId, request.getInstallmentNumber())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Installment " + request.getInstallmentNumber() + " not found for loan " + loanId));

        if (installment.getStatus() == LoanSchedule.ScheduleStatus.PAID) {
            throw new IllegalArgumentException("Installment " + request.getInstallmentNumber() + " is already paid");
        }

        installment.setStatus(LoanSchedule.ScheduleStatus.PAID);
        installment.setPaidDate(request.getPaidDate());
        installment.setPaidAmount(request.getPaidAmount());
        installment.setTransactionId(request.getTransactionId());

        LoanSchedule saved = scheduleRepository.save(installment);
        log.info("Payment recorded: loan {} installment {} paid on {} by user {}",
                loanId, request.getInstallmentNumber(), request.getPaidDate(), userId);

        LoanSummaryResponse summary = getLoanSummary(userId, loanId);
        outboxEventPublisher.publish(userId, "LOAN", loanId, "EMI_PAID", Map.of(
                "loanName", installment.getLoan().getName(),
                "installmentNumber", request.getInstallmentNumber(),
                "paidAmount", request.getPaidAmount(),
                "outstandingPrincipal", summary.getOutstandingPrincipal()
        ));

        return LoanScheduleResponse.from(saved);
    }

    @Transactional
    public LoanResponse closeLoan(Long userId, Long loanId) {
        Loan loan = requireOwnedLoan(userId, loanId);
        loan.setStatus(Loan.LoanStatus.CLOSED);
        Loan saved = loanRepository.save(loan);
        log.info("Loan {} closed by user {}", loanId, userId);
        return LoanResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public LoanSummaryResponse getLoanSummary(Long userId, Long loanId) {
        Loan loan = requireOwnedLoan(userId, loanId);
        List<LoanSchedule> schedule = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId);

        BigDecimal totalAmountPaid = BigDecimal.ZERO;
        BigDecimal totalInterestPaid = BigDecimal.ZERO;
        BigDecimal totalPrincipalPaid = BigDecimal.ZERO;
        int paidCount = 0;

        for (LoanSchedule s : schedule) {
            if (s.getStatus() == LoanSchedule.ScheduleStatus.PAID) {
                totalAmountPaid = totalAmountPaid.add(
                        s.getPaidAmount() != null ? s.getPaidAmount() : s.getEmiAmount());
                totalInterestPaid = totalInterestPaid.add(s.getInterestComponent());
                totalPrincipalPaid = totalPrincipalPaid.add(s.getPrincipalComponent());
                paidCount++;
            }
        }

        BigDecimal totalInterestPayable = schedule.stream()
                .map(LoanSchedule::getInterestComponent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAmountPayable = loan.getPrincipal().add(totalInterestPayable);
        BigDecimal outstandingPrincipal = loan.getPrincipal().subtract(totalPrincipalPaid)
                .setScale(2, RoundingMode.HALF_UP);

        return LoanSummaryResponse.builder()
                .loanId(loan.getId())
                .loanName(loan.getName())
                .originalPrincipal(loan.getPrincipal())
                .emiAmount(loan.getEmiAmount())
                .totalInstallments(loan.getTenureMonths())
                .paidInstallments(paidCount)
                .pendingInstallments(loan.getTenureMonths() - paidCount)
                .totalAmountPaid(totalAmountPaid.setScale(2, RoundingMode.HALF_UP))
                .totalInterestPaid(totalInterestPaid.setScale(2, RoundingMode.HALF_UP))
                .totalPrincipalPaid(totalPrincipalPaid.setScale(2, RoundingMode.HALF_UP))
                .outstandingPrincipal(outstandingPrincipal)
                .totalInterestPayable(totalInterestPayable.setScale(2, RoundingMode.HALF_UP))
                .totalAmountPayable(totalAmountPayable.setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    // EMI = P * r * (1+r)^n / ((1+r)^n - 1)
    private BigDecimal calculateEmi(BigDecimal principal, BigDecimal annualRate, int tenureMonths) {
        BigDecimal r = annualRate.divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);

        if (r.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        }

        BigDecimal onePlusR = BigDecimal.ONE.add(r);
        BigDecimal onePlusRPowN = onePlusR.pow(tenureMonths, new MathContext(15, RoundingMode.HALF_UP));
        BigDecimal numerator = principal.multiply(r).multiply(onePlusRPowN);
        BigDecimal denominator = onePlusRPowN.subtract(BigDecimal.ONE);
        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private List<LoanSchedule> generateSchedule(Loan loan) {
        List<LoanSchedule> schedule = new ArrayList<>();
        BigDecimal r = loan.getInterestRate().divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);
        BigDecimal balance = loan.getPrincipal();
        BigDecimal emi = loan.getEmiAmount();

        for (int i = 1; i <= loan.getTenureMonths(); i++) {
            BigDecimal interest = balance.multiply(r).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principal;

            if (i == loan.getTenureMonths()) {
                // Last installment absorbs any rounding difference
                principal = balance;
                emi = principal.add(interest);
            } else {
                principal = emi.subtract(interest);
            }

            BigDecimal closingBalance = balance.subtract(principal).setScale(2, RoundingMode.HALF_UP);

            schedule.add(LoanSchedule.builder()
                    .loan(loan)
                    .installmentNumber(i)
                    .dueDate(loan.getStartDate().plusMonths(i))
                    .emiAmount(emi)
                    .principalComponent(principal.setScale(2, RoundingMode.HALF_UP))
                    .interestComponent(interest)
                    .openingBalance(balance.setScale(2, RoundingMode.HALF_UP))
                    .closingBalance(closingBalance.max(BigDecimal.ZERO))
                    .status(LoanSchedule.ScheduleStatus.PENDING)
                    .build());

            balance = closingBalance.max(BigDecimal.ZERO);
        }

        return schedule;
    }

    private Loan requireOwnedLoan(Long userId, Long loanId) {
        return loanRepository.findByIdAndOwnerId(loanId, userId)
                .orElseThrow(() -> new UnauthorizedException("Access denied to loan"));
    }
}
