package com.trindade.wallet.ledger;

import com.trindade.wallet.account.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** One side of a transfer: negative for the account that pays, positive for the one that receives. */
@Entity
@Table(name = "ledger_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    private UUID transferId;

    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "amount_cents", nullable = false, updatable = false)
    private long amountCents;

    @Column(name = "balance_after_cents", nullable = false, updatable = false)
    private long balanceAfterCents;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Records a movement already applied to {@code account}, whose balance is the one after it. */
    public static LedgerEntry of(UUID transferId, Account account, long signedAmountCents, Instant now) {
        LedgerEntry entry = new LedgerEntry();
        entry.transferId = transferId;
        entry.accountId = account.getId();
        entry.amountCents = signedAmountCents;
        entry.balanceAfterCents = account.getBalanceCents();
        entry.createdAt = now;
        return entry;
    }
}
