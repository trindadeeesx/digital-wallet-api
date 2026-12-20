package com.trindade.wallet.outbox;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Default publisher: logs the event. Swap it for a broker client without touching the outbox. */
@Slf4j
@Component
class LoggingEventPublisher implements EventPublisher {

    @Override
    public void publish(IntegrationEvent event) {
        log.info("Published {} {} for {}: {}", event.type(), event.id(), event.aggregateId(), event.payload());
    }
}
