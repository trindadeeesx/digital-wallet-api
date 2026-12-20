package com.trindade.wallet.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    /**
     * Claims a batch of pending events. SKIP LOCKED lets several relay instances run side by
     * side: each one takes different rows instead of waiting or publishing the same event.
     */
    @Query(value = """
            SELECT * FROM outbox_events
            WHERE published_at IS NULL AND attempts < :maxAttempts
            ORDER BY created_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> claimPending(@Param("maxAttempts") int maxAttempts, @Param("limit") int limit);

    List<OutboxEvent> findByAggregateId(UUID aggregateId);
}
