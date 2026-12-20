-- Accounts keep a cached balance for fast reads and locking. The ledger is the source of
-- truth: for every account, the sum of its ledger entries equals balance_cents.
CREATE TABLE accounts (
    id            UUID PRIMARY KEY,
    holder_name   VARCHAR(120) NOT NULL,
    document      VARCHAR(14)  NOT NULL UNIQUE,
    email         VARCHAR(160) NOT NULL,
    type          VARCHAR(16)  NOT NULL CHECK (type IN ('PERSONAL', 'MERCHANT', 'SYSTEM')),
    balance_cents BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Last line of defense: even a bug in the application cannot overdraw a customer.
    CONSTRAINT accounts_balance_not_negative CHECK (type = 'SYSTEM' OR balance_cents >= 0)
);

CREATE UNIQUE INDEX accounts_email_unique ON accounts (lower(email));

-- Only operations that were applied are stored. A rejected request writes nothing, so it
-- can be retried with the same Idempotency-Key.
CREATE TABLE transfers (
    id                UUID PRIMARY KEY,
    kind              VARCHAR(16)  NOT NULL CHECK (kind IN ('DEPOSIT', 'TRANSFER')),
    idempotency_key   VARCHAR(100) NOT NULL UNIQUE,
    request_hash      VARCHAR(64)  NOT NULL,
    source_account_id UUID         NOT NULL REFERENCES accounts (id),
    target_account_id UUID         NOT NULL REFERENCES accounts (id),
    amount_cents      BIGINT       NOT NULL CHECK (amount_cents > 0),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT transfers_distinct_accounts CHECK (source_account_id <> target_account_id)
);

CREATE INDEX transfers_source_idx ON transfers (source_account_id, created_at DESC);
CREATE INDEX transfers_target_idx ON transfers (target_account_id, created_at DESC);

-- Double entry: each transfer writes one negative (debit) and one positive (credit) entry
-- of the same size, so the entries of a transfer, and of the whole ledger, sum to zero.
CREATE TABLE ledger_entries (
    id                  BIGSERIAL PRIMARY KEY,
    transfer_id         UUID        NOT NULL REFERENCES transfers (id),
    account_id          UUID        NOT NULL REFERENCES accounts (id),
    amount_cents        BIGINT      NOT NULL CHECK (amount_cents <> 0),
    balance_after_cents BIGINT      NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ledger_entries_account_idx ON ledger_entries (account_id, id DESC);
CREATE INDEX ledger_entries_transfer_idx ON ledger_entries (transfer_id);

-- Transactional outbox: events are written in the same transaction as the transfer and
-- relayed afterwards, so a committed transfer is never left without its event.
CREATE TABLE outbox_events (
    id             UUID PRIMARY KEY,
    aggregate_type VARCHAR(40)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(60)  NOT NULL,
    payload        JSONB        NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ,
    attempts       INT          NOT NULL DEFAULT 0,
    last_error     TEXT
);

CREATE INDEX outbox_events_pending_idx ON outbox_events (created_at) WHERE published_at IS NULL;

-- Money enters the wallet through this system account, the counterpart of every deposit.
-- Its balance goes negative by design: it mirrors the money held by customers.
INSERT INTO accounts (id, holder_name, document, email, type)
VALUES ('00000000-0000-0000-0000-000000000001', 'Cash-in', '00000000000', 'cash-in@wallet.internal', 'SYSTEM');
