package com.trindade.wallet.transfer;

public enum TransferKind {
    /** Money entering the wallet, from the cash-in system account. */
    DEPOSIT,
    /** Money moving between two customer accounts. */
    TRANSFER
}
