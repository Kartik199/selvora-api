package com.selvora.application.loan;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.loan.Loan;
import com.selvora.domain.loan.LoanRepository;
import com.selvora.domain.loan.LoanSchedule;
import com.selvora.domain.loan.LoanScheduleRepository;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.loan.CreateLoanRequest;
import com.selvora.presentation.dto.loan.LoanResponse;
import com.selvora.presentation.dto.loan.LoanScheduleResponse;
import com.selvora.presentation.dto.loan.LoanSummaryResponse;
import com.selvora.presentation.dto.loan.RecordPaymentRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock private LoanRepository loanRepository;
    @Mock private LoanScheduleRepository scheduleRepository;
    @Mock private OutboxEventPublisher outboxEventPublisher;

    @InjectMocks
    private LoanService loanService;

    private final Long userId = 1L;
    private final Long loanId = 100L;

    @BeforeEach
    void stubSaves() {
        lenient().when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            if (l.getId() == null) l.setId(loanId);
            return l;
        });
        lenient().when(scheduleRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(scheduleRepository.save(any(LoanSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private CreateLoanRequest carLoanRequest(BigDecimal principal, BigDecimal rate, int tenureMonths) {
        CreateLoanRequest request = new CreateLoanRequest();
        request.setName("Car Loan");
        request.setLoanType("CAR_LOAN");
        request.setPrincipal(principal);
        request.setInterestRate(rate);
        request.setTenureMonths(tenureMonths);
        request.setStartDate(LocalDate.of(2024, 11, 1));
        return request;
    }

    @Test
    void createLoan_computesEmiViaReducingBalanceFormula() {
        // Principal 9,00,000 @ 9.2% annual for 84 months — value confirmed by running
        // LoanService.calculateEmi() directly against these inputs.
        LoanResponse response = loanService.createLoan(userId, carLoanRequest(
                new BigDecimal("900000"), new BigDecimal("9.2"), 84));

        assertEquals(0, response.getEmiAmount().compareTo(new BigDecimal("14571.69")));
    }

    @Test
    void createLoan_zeroInterestRate_usesFlatDivision() {
        LoanResponse response = loanService.createLoan(userId, carLoanRequest(
                new BigDecimal("120000"), BigDecimal.ZERO, 12));

        assertEquals(0, response.getEmiAmount().compareTo(new BigDecimal("10000.00")));
        assertEquals(12, response.getSchedule().size());
        for (LoanScheduleResponse row : response.getSchedule()) {
            assertEquals(0, row.getInterestComponent().compareTo(BigDecimal.ZERO));
        }
        assertEquals(0, response.getSchedule().get(11).getClosingBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void createLoan_scheduleInvariants_principalSumsToLoanAndLastRowZeroesBalance() {
        BigDecimal principal = new BigDecimal("900000");
        LoanResponse response = loanService.createLoan(userId, carLoanRequest(principal, new BigDecimal("9.2"), 84));

        List<LoanScheduleResponse> schedule = response.getSchedule();
        assertEquals(84, schedule.size());

        BigDecimal principalSum = schedule.stream()
                .map(LoanScheduleResponse::getPrincipalComponent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, principalSum.compareTo(principal));

        LoanScheduleResponse last = schedule.get(83);
        assertEquals(0, last.getClosingBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void recordPayment_happyPath_marksInstallmentPaidAndPublishesOutboxEvent() {
        Loan loan = Loan.builder().id(loanId).ownerId(userId).name("Car Loan")
                .loanType(Loan.LoanType.CAR_LOAN).principal(new BigDecimal("900000"))
                .interestRate(new BigDecimal("9.2")).tenureMonths(84)
                .startDate(LocalDate.of(2024, 11, 1)).emiAmount(new BigDecimal("14571.69"))
                .status(Loan.LoanStatus.ACTIVE).build();

        LoanSchedule installment = LoanSchedule.builder()
                .id(1L).loan(loan).installmentNumber(1).dueDate(LocalDate.of(2024, 12, 1))
                .emiAmount(new BigDecimal("14571.69")).principalComponent(new BigDecimal("7671.69"))
                .interestComponent(new BigDecimal("6900.00")).openingBalance(new BigDecimal("900000.00"))
                .closingBalance(new BigDecimal("892328.31")).status(LoanSchedule.ScheduleStatus.PENDING)
                .build();

        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.of(loan));
        when(scheduleRepository.findByLoanIdAndInstallmentNumber(loanId, 1)).thenReturn(Optional.of(installment));
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId)).thenReturn(List.of(installment));

        RecordPaymentRequest payReq = new RecordPaymentRequest();
        payReq.setInstallmentNumber(1);
        payReq.setPaidDate(LocalDate.of(2024, 12, 1));
        payReq.setPaidAmount(new BigDecimal("14571.69"));

        LoanScheduleResponse response = loanService.recordPayment(userId, loanId, payReq);

        assertEquals("PAID", response.getStatus());
        assertEquals(LocalDate.of(2024, 12, 1), response.getPaidDate());
        verify(scheduleRepository).save(installment);

        ArgumentCaptor<String> eventType = ArgumentCaptor.forClass(String.class);
        verify(outboxEventPublisher).publish(eq(userId), eq("LOAN"), eq(loanId), eventType.capture(), anyMap());
        assertEquals("EMI_PAID", eventType.getValue());
    }

    @Test
    void recordPayment_alreadyPaidInstallment_throws() {
        Loan loan = Loan.builder().id(loanId).ownerId(userId).build();
        LoanSchedule installment = LoanSchedule.builder()
                .id(1L).loan(loan).installmentNumber(1).status(LoanSchedule.ScheduleStatus.PAID).build();

        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.of(loan));
        when(scheduleRepository.findByLoanIdAndInstallmentNumber(loanId, 1)).thenReturn(Optional.of(installment));

        RecordPaymentRequest payReq = new RecordPaymentRequest();
        payReq.setInstallmentNumber(1);
        payReq.setPaidDate(LocalDate.now());
        payReq.setPaidAmount(BigDecimal.TEN);

        assertThrows(IllegalArgumentException.class, () -> loanService.recordPayment(userId, loanId, payReq));
        verify(outboxEventPublisher, never()).publish(any(), any(), any(), any(), anyMap());
    }

    @Test
    void recordPayment_unknownInstallmentNumber_throws() {
        Loan loan = Loan.builder().id(loanId).ownerId(userId).build();
        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.of(loan));
        when(scheduleRepository.findByLoanIdAndInstallmentNumber(loanId, 99)).thenReturn(Optional.empty());

        RecordPaymentRequest payReq = new RecordPaymentRequest();
        payReq.setInstallmentNumber(99);
        payReq.setPaidDate(LocalDate.now());
        payReq.setPaidAmount(BigDecimal.TEN);

        assertThrows(IllegalArgumentException.class, () -> loanService.recordPayment(userId, loanId, payReq));
    }

    @Test
    void getLoanSummary_afterPartialPayments_computesTotalsFromPaidRowsOnly() {
        Loan loan = Loan.builder().id(loanId).ownerId(userId).principal(new BigDecimal("30000"))
                .name("Small Loan").emiAmount(new BigDecimal("10000")).tenureMonths(3).build();

        LoanSchedule paid1 = LoanSchedule.builder().installmentNumber(1).status(LoanSchedule.ScheduleStatus.PAID)
                .emiAmount(new BigDecimal("10000")).paidAmount(new BigDecimal("10000"))
                .principalComponent(new BigDecimal("9000")).interestComponent(new BigDecimal("1000")).build();
        LoanSchedule paid2 = LoanSchedule.builder().installmentNumber(2).status(LoanSchedule.ScheduleStatus.PAID)
                .emiAmount(new BigDecimal("10000")).paidAmount(new BigDecimal("10000"))
                .principalComponent(new BigDecimal("9200")).interestComponent(new BigDecimal("800")).build();
        LoanSchedule pending3 = LoanSchedule.builder().installmentNumber(3).status(LoanSchedule.ScheduleStatus.PENDING)
                .emiAmount(new BigDecimal("10000"))
                .principalComponent(new BigDecimal("9400")).interestComponent(new BigDecimal("600")).build();

        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.of(loan));
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId))
                .thenReturn(List.of(paid1, paid2, pending3));

        LoanSummaryResponse summary = loanService.getLoanSummary(userId, loanId);

        assertEquals(2, summary.getPaidInstallments());
        assertEquals(1, summary.getPendingInstallments());
        assertEquals(0, summary.getTotalPrincipalPaid().compareTo(new BigDecimal("18200.00")));
        assertEquals(0, summary.getTotalInterestPaid().compareTo(new BigDecimal("1800.00")));
        // outstandingPrincipal = principal - totalPrincipalPaid = 30000 - 18200
        assertEquals(0, summary.getOutstandingPrincipal().compareTo(new BigDecimal("11800.00")));
    }

    @Test
    void closeLoan_setsStatusToClosed_andReturnsUpdatedLoan() {
        Loan loan = Loan.builder().id(loanId).ownerId(userId).status(Loan.LoanStatus.ACTIVE)
                .loanType(Loan.LoanType.PERSONAL_LOAN).build();
        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.of(loan));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        LoanResponse response = loanService.closeLoan(userId, loanId);

        ArgumentCaptor<Loan> saved = ArgumentCaptor.forClass(Loan.class);
        verify(loanRepository).save(saved.capture());
        assertEquals(Loan.LoanStatus.CLOSED, saved.getValue().getStatus());
        assertEquals("CLOSED", response.getStatus());
        assertEquals(loanId, response.getId());
    }

    @Test
    void getLoan_crossUserAccess_throwsUnauthorized() {
        when(loanRepository.findByIdAndOwnerId(loanId, userId)).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> loanService.getLoan(userId, loanId));
    }
}
