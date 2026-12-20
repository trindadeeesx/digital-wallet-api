package com.trindade.wallet.shared;

/** Base of the errors the API reports to clients. {@code code} is stable and machine-readable. */
public abstract class WalletException extends RuntimeException {

    private final String code;

    protected WalletException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
