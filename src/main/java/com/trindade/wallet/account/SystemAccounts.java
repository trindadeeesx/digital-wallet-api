package com.trindade.wallet.account;

import java.util.UUID;

/** Accounts created by the database migrations. */
public final class SystemAccounts {

    /** Counterpart of every deposit. */
    public static final UUID CASH_IN = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private SystemAccounts() {
    }
}
