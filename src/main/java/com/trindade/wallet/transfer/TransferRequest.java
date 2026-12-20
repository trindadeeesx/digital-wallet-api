package com.trindade.wallet.transfer;

import com.trindade.wallet.shared.Money;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/** What the client asked for, independent of the HTTP shape. */
public record TransferRequest(TransferKind kind, UUID sourceAccountId, UUID targetAccountId, Money amount) {

    /**
     * Stable hash of the request. A retry with the same Idempotency-Key must carry the same
     * fingerprint; a different one means the key was reused for another operation.
     */
    public String fingerprint() {
        String canonical = kind + "|" + sourceAccountId + "|" + targetAccountId + "|" + amount.cents();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }
}
