package com.selvora.domain.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanScheduleRepository extends JpaRepository<LoanSchedule, Long> {
    List<LoanSchedule> findByLoanIdOrderByInstallmentNumberAsc(Long loanId);
    Optional<LoanSchedule> findByLoanIdAndInstallmentNumber(Long loanId, Integer installmentNumber);
    List<LoanSchedule> findByLoanIdAndStatus(Long loanId, LoanSchedule.ScheduleStatus status);
    List<LoanSchedule> findByLoan_OwnerIdAndStatusAndDueDateBefore(Long ownerId, LoanSchedule.ScheduleStatus status, LocalDate date);
}
