package com.trindade.wallet.transfer;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serializes requests that share an Idempotency-Key with a PostgreSQL transaction-level
 * advisory lock. The second request waits for the first to commit, then finds its result
 * and replays it, instead of racing it or failing on the unique constraint.
 */
@Component
@RequiredArgsConstructor
class IdempotencyLock {

    private final JdbcTemplate jdbc;

    @Transactional(propagation = Propagation.MANDATORY)
    void acquire(String idempotencyKey) {
        jdbc.queryForObject("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(?, 0))",
                Integer.class, idempotencyKey);
    }
}
