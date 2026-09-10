package com.selvora.application.ledger;

import com.selvora.application.ledger.AccountBalanceCalculator;
import com.selvora.domain.ledger.Account;
import com.selvora.domain.ledger.AccountRepository;
import com.selvora.domain.ledger.TransactionRepository;
import com.selvora.presentation.dto.AccountResponse;
import com.selvora.presentation.dto.CreateAccountRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountBalanceCalculator accountBalanceCalculator;

    @InjectMocks
    private LedgerService ledgerService;

    private Long testUserId = 1L;
    private Account testAccount;

    @BeforeEach
    void setUp() {
        testAccount = Account.builder()
                .id(1L)
                .ownerId(testUserId)
                .accountNumber("TEST-001")
                .name("Test Account")
                .type(Account.AccountType.ASSET)
                .subType(Account.AccountSubType.BANK_ACCOUNT)
                .status(Account.AccountStatus.ACTIVE)
                .build();
    }

    @Test
    void testCreateAccount_Success() {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .accountNumber("ACC-001")
                .name("My Bank Account")
                .type("ASSET")
                .subType("BANK_ACCOUNT")
                .description("Primary bank account")
                .build();

        when(accountRepository.existsByOwnerIdAndAccountNumber(testUserId, "ACC-001"))
                .thenReturn(false);
        when(accountRepository.save(any(Account.class)))
                .thenReturn(testAccount);

        AccountResponse response = ledgerService.createAccount(testUserId, request);

        assertNotNull(response);
        assertEquals("TEST-001", response.getAccountNumber());
        assertEquals("Test Account", response.getName());
        verify(accountRepository, times(1)).save(any(Account.class));
    }

    @Test
    void testCreateAccount_DuplicateNumber() {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .accountNumber("ACC-001")
                .name("My Bank Account")
                .type("ASSET")
                .subType("BANK_ACCOUNT")
                .build();

        when(accountRepository.existsByOwnerIdAndAccountNumber(testUserId, "ACC-001"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> 
                ledgerService.createAccount(testUserId, request));
    }

    @Test
    void testGetAccounts() {
        when(accountRepository.findByOwnerId(testUserId))
                .thenReturn(Arrays.asList(testAccount));
        when(accountBalanceCalculator.resolve(List.of(testAccount.getId())))
                .thenReturn(Map.of());

        List<AccountResponse> accounts = ledgerService.getAccounts(testUserId);

        assertNotNull(accounts);
        assertEquals(1, accounts.size());
        assertEquals("TEST-001", accounts.get(0).getAccountNumber());
    }

    @Test
    void testGetAccount_Success() {
        when(accountRepository.findById(testAccount.getId()))
                .thenReturn(Optional.of(testAccount));
        when(accountBalanceCalculator.resolve(testAccount.getId()))
                .thenReturn(BigDecimal.ZERO);

        AccountResponse response = ledgerService.getAccount(testUserId, testAccount.getId());

        assertNotNull(response);
        assertEquals("TEST-001", response.getAccountNumber());
    }

    @Test
    void testGetAccount_NotFound() {
        when(accountRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> 
                ledgerService.getAccount(testUserId, 999L));
    }

    @Test
    void testCalculateNetWorth() {
        Account asset = Account.builder()
                .id(1L)
                .type(Account.AccountType.ASSET)
                .ownerId(testUserId)
                .build();

        when(accountRepository.findByOwnerId(testUserId))
                .thenReturn(Arrays.asList(asset));
        when(accountBalanceCalculator.resolve(List.of(1L)))
                .thenReturn(Map.of());

        BigDecimal netWorth = ledgerService.calculateNetWorth(testUserId);

        assertNotNull(netWorth);
        assertEquals(BigDecimal.ZERO, netWorth);
    }
}
