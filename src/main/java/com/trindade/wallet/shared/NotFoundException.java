package com.trindade.wallet.shared;

/** Requested resource does not exist. */
public class NotFoundException extends WalletException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
