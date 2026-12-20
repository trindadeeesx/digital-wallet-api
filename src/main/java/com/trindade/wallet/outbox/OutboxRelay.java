package com.trindade.wallet.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Publishes pending outbox events. A failure is recorded on the event and retried on the next
 * run, up to {@code wallet.outbox.max-attempts}; events past that stay in the table for review.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository events;
    private final EventPublisher publisher;
    private final Clock clock;

    @Value("${wallet.outbox.batch-size:50}")
    private int batchSize;

    @Value("${wallet.outbox.max-attempts:10}")
    private int maxAttempts;

    /** @return how many events were published in this run */
    @Transactional
    public int relayBatch() {
        List<OutboxEvent> batch = events.claimPending(maxAttempts, batchSize);
        int published = 0;
        for (OutboxEvent event : batch) {
            try {
                publisher.publish(new IntegrationEvent(event.getId(), event.getEventType(),
                        event.getAggregateId(), event.getPayload()));
                event.markPublished(clock.instant());
                published++;
            } catch (RuntimeException e) {
                event.markFailed(e.getMessage());
                log.warn("Could not publish outbox event {} (attempt {}): {}",
                        event.getId(), event.getAttempts(), e.getMessage());
            }
        }
        return published;
    }
}
