package com.selvora.application.analytics;

import com.selvora.application.ledger.AccountBalanceCalculator;
import com.selvora.domain.investment.AssetRepository;
import com.selvora.domain.investment.InvestmentLotRepository;
import com.selvora.domain.investment.PriceHistoryRepository;
import com.selvora.domain.ledger.Account;
import com.selvora.domain.ledger.AccountRepository;
import com.selvora.domain.ledger.Entry;
import com.selvora.domain.ledger.EntryRepository;
import com.selvora.domain.loan.LoanRepository;
import com.selvora.domain.loan.LoanScheduleRepository;
import com.selvora.presentation.dto.analytics.CashFlowResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private EntryRepository entryRepository;
    @Mock private AssetRepository assetRepository;
    @Mock private InvestmentLotRepository lotRepository;
    @Mock private PriceHistoryRepository priceHistoryRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private LoanScheduleRepository scheduleRepository;
    @Mock private AccountBalanceCalculator accountBalanceCalculator;

    @InjectMocks
    private AnalyticsService analyticsService;

    private final Long userId = 1L;
    private final LocalDate from = LocalDate.of(2026, 1, 1);
    private final LocalDate to = LocalDate.of(2026, 1, 31);

    private EntryRepository.CashFlowRow row(Account.AccountType accountType, Account.AccountSubType subType,
                                             Entry.EntryType entryType, String total) {
        return new EntryRepository.CashFlowRow() {
            public Account.AccountType getAccountType() { return accountType; }
            public Account.AccountSubType getSubType() { return subType; }
            public Entry.EntryType getEntryType() { return entryType; }
            public BigDecimal getTotal() { return new BigDecimal(total); }
        };
    }

    @Test
    void getCashFlow_aggregatesIncomeAndExpenseFromSingleQuery() {
        when(entryRepository.aggregateCashFlow(eq(userId), eq(from), eq(to), anyList())).thenReturn(List.of(
                row(Account.AccountType.INCOME, Account.AccountSubType.SALARY_INCOME, Entry.EntryType.CREDIT, "100000"),
                row(Account.AccountType.EXPENSE, Account.AccountSubType.GROCERIES, Entry.EntryType.DEBIT, "5000")
        ));

        CashFlowResponse response = analyticsService.getCashFlow(userId, from, to);

        assertEquals(0, response.getTotalIncome().compareTo(new BigDecimal("100000.00")));
        assertEquals(0, response.getTotalExpenses().compareTo(new BigDecimal("5000.00")));
        assertEquals(0, response.getNetCashFlow().compareTo(new BigDecimal("95000.00")));
        assertEquals(1, response.getIncomeBreakdown().size());
        assertEquals("SALARY_INCOME", response.getIncomeBreakdown().get(0).getSubType());
        assertEquals(1, response.getExpenseBreakdown().size());
        assertEquals("GROCERIES", response.getExpenseBreakdown().get(0).getSubType());

        // One aggregate query — never the old per-account entry load.
        verify(entryRepository, times(1)).aggregateCashFlow(any(), any(), any(), anyList());
        verify(entryRepository, never()).findByAccountId(any());
    }

    @Test
    void getCashFlow_ignoresWrongDirectionEntries_debitOnIncomeAndCreditOnExpense() {
        // A refund/reversal: a DEBIT against an income account, or a CREDIT against an
        // expense account, must not count toward income/expense totals.
        when(entryRepository.aggregateCashFlow(eq(userId), eq(from), eq(to), anyList())).thenReturn(List.of(
                row(Account.AccountType.INCOME, Account.AccountSubType.SALARY_INCOME, Entry.EntryType.CREDIT, "100000"),
                row(Account.AccountType.INCOME, Account.AccountSubType.SALARY_INCOME, Entry.EntryType.DEBIT, "2000"),
                row(Account.AccountType.EXPENSE, Account.AccountSubType.GROCERIES, Entry.EntryType.DEBIT, "5000"),
                row(Account.AccountType.EXPENSE, Account.AccountSubType.GROCERIES, Entry.EntryType.CREDIT, "500")
        ));

        CashFlowResponse response = analyticsService.getCashFlow(userId, from, to);

        assertEquals(0, response.getTotalIncome().compareTo(new BigDecimal("100000.00")));
        assertEquals(0, response.getTotalExpenses().compareTo(new BigDecimal("5000.00")));
    }

    @Test
    void getCashFlow_noActivity_returnsZeroTotals() {
        when(entryRepository.aggregateCashFlow(eq(userId), eq(from), eq(to), anyList())).thenReturn(List.of());

        CashFlowResponse response = analyticsService.getCashFlow(userId, from, to);

        assertEquals(0, response.getTotalIncome().compareTo(BigDecimal.ZERO));
        assertEquals(0, response.getTotalExpenses().compareTo(BigDecimal.ZERO));
        assertEquals(0, response.getIncomeBreakdown().size());
        assertEquals(0, response.getExpenseBreakdown().size());
    }
}
