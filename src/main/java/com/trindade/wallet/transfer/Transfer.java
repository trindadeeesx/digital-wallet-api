package com.trindade.wallet.transfer;

import com.trindade.wallet.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** An applied movement of money. Immutable once written. */
@Entity
@Table(name = "transfers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transfer {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private TransferKind kind;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, updatable = false)
    private String requestHash;

    @Column(name = "source_account_id", nullable = false, updatable = false)
    private UUID sourceAccountId;

    @Column(name = "target_account_id", nullable = false, updatable = false)
    private UUID targetAccountId;

    @Column(name = "amount_cents", nullable = false, updatable = false)
    private long amountCents;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    static Transfer record(TransferRequest request, String idempotencyKey, Instant now) {
        Transfer transfer = new Transfer();
        transfer.id = UUID.randomUUID();
        transfer.kind = request.kind();
        transfer.idempotencyKey = idempotencyKey;
        transfer.requestHash = request.fingerprint();
        transfer.sourceAccountId = request.sourceAccountId();
        transfer.targetAccountId = request.targetAccountId();
        transfer.amountCents = request.amount().cents();
        transfer.createdAt = now;
        return transfer;
    }

    public Money amount() {
        return Money.ofCents(amountCents);
    }
}
