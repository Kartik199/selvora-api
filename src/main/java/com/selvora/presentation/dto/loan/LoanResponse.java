package com.selvora.presentation.dto.loan;

import com.selvora.domain.loan.Loan;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class LoanResponse {

    private Long id;
    private String name;
    private String loanType;
    private BigDecimal principal;
    private BigDecimal interestRate;
    private Integer tenureMonths;
    private LocalDate startDate;
    private BigDecimal emiAmount;
    private Long accountId;
    private String status;
    private String lender;
    private String notes;
    private LocalDateTime createdAt;
    private List<LoanScheduleResponse> schedule;

    public static LoanResponse from(Loan loan) {
        return LoanResponse.builder()
                .id(loan.getId())
                .name(loan.getName())
                .loanType(loan.getLoanType().name())
                .principal(loan.getPrincipal())
                .interestRate(loan.getInterestRate())
                .tenureMonths(loan.getTenureMonths())
                .startDate(loan.getStartDate())
                .emiAmount(loan.getEmiAmount())
                .accountId(loan.getAccountId())
                .status(loan.getStatus().name())
                .lender(loan.getLender())
                .notes(loan.getNotes())
                .createdAt(loan.getCreatedAt())
                .build();
    }
}
