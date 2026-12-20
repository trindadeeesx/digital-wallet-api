package com.trindade.wallet.outbox;

/** Delivers events to the outside world (a broker, a webhook). Throws when delivery fails. */
public interface EventPublisher {

    void publish(IntegrationEvent event);
}
