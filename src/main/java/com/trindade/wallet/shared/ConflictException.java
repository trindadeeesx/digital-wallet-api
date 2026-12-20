package com.trindade.wallet.shared;

/** The resource already exists. */
public class ConflictException extends WalletException {

    public ConflictException(String code, String message) {
        super(code, message);
    }
}
