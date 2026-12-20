package com.trindade.wallet.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the relay on a fixed delay. Turned off in tests, which drive the relay directly. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "wallet.outbox.poller.enabled", havingValue = "true", matchIfMissing = true)
class OutboxPoller {

    private final OutboxRelay relay;

    @Scheduled(fixedDelayString = "${wallet.outbox.poll-interval-ms:1000}")
    void poll() {
        relay.relayBatch();
    }
}
