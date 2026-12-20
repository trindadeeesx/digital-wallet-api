package com.trindade.wallet.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void convertsDecimalAmountsToExactCents() {
        assertThat(Money.of(new BigDecimal("10.5")).cents()).isEqualTo(1050);
        assertThat(Money.of(new BigDecimal("0.01")).cents()).isEqualTo(1);
        assertThat(Money.of(new BigDecimal("1234567.89")).toDecimal()).isEqualByComparingTo("1234567.89");
    }

    @Test
    void rejectsFractionsOfACentInsteadOfRounding() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("10.005")))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code").isEqualTo("INVALID_AMOUNT");
    }

    @Test
    void rejectsZeroAndNegativeAmounts() {
        assertThatThrownBy(() -> Money.of(BigDecimal.ZERO)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Money.of(new BigDecimal("-1.00"))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void formatsSignedCentsForStatements() {
        assertThat(Money.toDecimal(-2500)).isEqualByComparingTo("-25.00");
    }
}
