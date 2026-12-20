package com.trindade.wallet.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A positive amount of money in BRL, stored as whole cents so arithmetic is exact.
 * Amounts with more than two decimal places are rejected instead of rounded.
 */
public record Money(long cents) {

    public Money {
        if (cents <= 0) {
            throw new BusinessRuleException("INVALID_AMOUNT", "Amount must be greater than zero");
        }
    }

    public static Money of(BigDecimal amount) {
        if (amount == null) {
            throw new BusinessRuleException("INVALID_AMOUNT", "Amount is required");
        }
        try {
            return new Money(amount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact());
        } catch (ArithmeticException e) {
            throw new BusinessRuleException("INVALID_AMOUNT", "Amount must have at most two decimal places");
        }
    }

    public static Money ofCents(long cents) {
        return new Money(cents);
    }

    public BigDecimal toDecimal() {
        return toDecimal(cents);
    }

    /** Formats any number of cents, including negative ledger amounts and balances. */
    public static BigDecimal toDecimal(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
