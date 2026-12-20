package com.trindade.wallet.outbox;

import java.util.UUID;

/** What leaves the service. Consumers deduplicate by {@code id}: delivery is at least once. */
public record IntegrationEvent(UUID id, String type, UUID aggregateId, String payload) {
}
