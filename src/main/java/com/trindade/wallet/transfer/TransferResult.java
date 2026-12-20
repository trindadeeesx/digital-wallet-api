package com.trindade.wallet.transfer;

/** @param replayed true when the Idempotency-Key was already used and the stored result is returned */
public record TransferResult(Transfer transfer, boolean replayed) {
}
