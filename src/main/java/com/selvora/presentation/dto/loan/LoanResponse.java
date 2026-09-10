package com.selvora.presentation.dto.loan;

import com.selvora.domain.loan.Loan;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @Schema(allowableValues = {"HOME_LOAN", "CAR_LOAN", "BIKE_LOAN", "PERSONAL_LOAN", "EDUCATION_LOAN", "GOLD_LOAN", "OTHER"})
    private String loanType;
    private BigDecimal principal;
    private BigDecimal interestRate;
    private Integer tenureMonths;
    private LocalDate startDate;
    private BigDecimal emiAmount;
    private Long accountId;
    @Schema(allowableValues = {"ACTIVE", "CLOSED", "PREPAID"})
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
