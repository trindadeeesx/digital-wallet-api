package com.trindade.wallet.account;

public enum AccountType {
    /** Can send and receive money. */
    PERSONAL,
    /** Shops: can receive payments but not send transfers. */
    MERCHANT,
    /** Internal counterpart accounts, such as cash-in. Never exposed through the API. */
    SYSTEM
}
