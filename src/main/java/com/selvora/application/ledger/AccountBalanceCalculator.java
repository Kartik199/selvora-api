package com.selvora.application.ledger;

import com.selvora.domain.ledger.Entry;
import com.selvora.domain.ledger.EntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AccountBalanceCalculator {

    private final EntryRepository entryRepository;

    public Map<Long, BigDecimal> resolve(List<Long> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, BigDecimal> balances = new HashMap<>();
        for (EntryRepository.AccountBalanceRow row : entryRepository.sumPostedAmountsByAccountIds(accountIds)) {
            BigDecimal signed = row.getType() == Entry.EntryType.DEBIT ? row.getTotal() : row.getTotal().negate();
            balances.merge(row.getAccountId(), signed, BigDecimal::add);
        }
        return balances;
    }

    public BigDecimal resolve(Long accountId) {
        return resolve(List.of(accountId)).getOrDefault(accountId, BigDecimal.ZERO);
    }
}
