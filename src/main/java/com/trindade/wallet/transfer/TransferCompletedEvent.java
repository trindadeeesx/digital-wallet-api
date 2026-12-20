package com.trindade.wallet.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Payload of the TransferCompleted event published through the outbox. */
public record TransferCompletedEvent(
        UUID transferId,
        TransferKind kind,
        UUID sourceAccountId,
        UUID targetAccountId,
        BigDecimal amount,
        String currency,
        Instant occurredAt) {

    public static final String TYPE = "TransferCompleted";

    static TransferCompletedEvent of(Transfer transfer) {
        return new TransferCompletedEvent(transfer.getId(), transfer.getKind(), transfer.getSourceAccountId(),
                transfer.getTargetAccountId(), transfer.amount().toDecimal(), "BRL", transfer.getCreatedAt());
    }
}
