package com.trindade.wallet.shared;

/** A business rule rejected the operation. */
public class BusinessRuleException extends WalletException {

    public BusinessRuleException(String code, String message) {
        super(code, message);
    }
}
