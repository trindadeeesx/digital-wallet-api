package com.trindade.wallet.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.UUID;

/** Writes events in the caller's transaction, so they commit or roll back with the business change. */
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxEventRepository events;
    private final JsonMapper json;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String aggregateType, UUID aggregateId, String eventType, Object payload) {
        events.save(OutboxEvent.pending(aggregateType, aggregateId, eventType,
                json.writeValueAsString(payload), clock.instant()));
    }
}
