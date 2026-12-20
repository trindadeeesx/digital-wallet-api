package com.trindade.wallet.transfer;

import com.trindade.wallet.shared.Money;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TransferRequestTest {

    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test
    void sameRequestHasTheSameFingerprint() {
        var first = new TransferRequest(TransferKind.TRANSFER, a, b, Money.ofCents(100));
        var retry = new TransferRequest(TransferKind.TRANSFER, a, b, Money.ofCents(100));
        assertThat(first.fingerprint()).isEqualTo(retry.fingerprint()).hasSize(64);
    }

    @Test
    void anyChangeInTheRequestChangesTheFingerprint() {
        var base = new TransferRequest(TransferKind.TRANSFER, a, b, Money.ofCents(100)).fingerprint();
        assertThat(new TransferRequest(TransferKind.TRANSFER, a, b, Money.ofCents(101)).fingerprint()).isNotEqualTo(base);
        assertThat(new TransferRequest(TransferKind.TRANSFER, b, a, Money.ofCents(100)).fingerprint()).isNotEqualTo(base);
        assertThat(new TransferRequest(TransferKind.DEPOSIT, a, b, Money.ofCents(100)).fingerprint()).isNotEqualTo(base);
    }
}
