package com.trindade.wallet.shared;

/** The request is malformed. */
public class BadRequestException extends WalletException {

    public BadRequestException(String code, String message) {
        super(code, message);
    }
}
