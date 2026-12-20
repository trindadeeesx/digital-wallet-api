package com.trindade.wallet.account;

import com.trindade.wallet.ledger.LedgerEntry;
import com.trindade.wallet.ledger.LedgerEntryRepository;
import com.trindade.wallet.shared.ConflictException;
import com.trindade.wallet.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accounts;
    private final LedgerEntryRepository ledger;
    private final Clock clock;

    /** Duplicates are checked here for a clear message; the unique indexes cover the race. */
    @Transactional
    public Account open(String holderName, String document, String email, AccountType type) {
        if (accounts.existsByDocument(document)) {
            throw new ConflictException("DOCUMENT_IN_USE", "There is already an account for this document");
        }
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("EMAIL_IN_USE", "There is already an account for this e-mail");
        }
        return accounts.save(Account.open(holderName.strip(), document, email.strip(), type, clock.instant()));
    }

    @Transactional(readOnly = true)
    public Account get(UUID id) {
        return accounts.findById(id)
                .filter(account -> !account.isSystem())
                .orElseThrow(() -> new NotFoundException("ACCOUNT_NOT_FOUND", "Account " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Page<LedgerEntry> statement(UUID id, Pageable pageable) {
        get(id);
        return ledger.findByAccountIdOrderByIdDesc(id, pageable);
    }
}
