package com.trindade.wallet.transfer;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountRepository;
import com.trindade.wallet.account.AccountType;
import com.trindade.wallet.shared.ConflictException;
import com.trindade.wallet.shared.Money;
import com.trindade.wallet.support.Concurrently;
import com.trindade.wallet.support.Concurrently.Outcome;
import com.trindade.wallet.support.IntegrationTest;
import com.trindade.wallet.support.WalletFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class IdempotencyIntegrationTest {

    @Autowired TransferService transfers;
    @Autowired TransferRepository transferRepository;
    @Autowired AccountRepository accounts;
    @Autowired WalletFixture fixture;

    @Test
    void theSameRequestSentManyTimesAtOnceMovesTheMoneyOnce() throws Exception {
        Account payer = fixture.account(AccountType.PERSONAL, 50_00);
        Account payee = fixture.account(AccountType.MERCHANT, 0);
        String key = WalletFixture.key();

        List<Outcome<TransferResult>> outcomes = Concurrently.run(20, i -> () ->
                transfers.transfer(key, payer.getId(), payee.getId(), Money.ofCents(30_00)));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(outcomes).extracting(o -> o.value().transfer().getId()).containsOnly(
                outcomes.getFirst().value().transfer().getId());
        assertThat(outcomes).filteredOn(o -> !o.value().replayed()).hasSize(1);
        assertThat(transferRepository.countByIdempotencyKey(key)).isEqualTo(1);
        assertThat(accounts.findById(payer.getId()).orElseThrow().getBalanceCents()).isEqualTo(20_00);
    }

    @Test
    void reusingAKeyForADifferentRequestIsRejected() {
        Account payer = fixture.account(AccountType.PERSONAL, 50_00);
        Account payee = fixture.account(AccountType.PERSONAL, 0);
        String key = WalletFixture.key();
        transfers.transfer(key, payer.getId(), payee.getId(), Money.ofCents(10_00));

        assertThatThrownBy(() -> transfers.transfer(key, payer.getId(), payee.getId(), Money.ofCents(20_00)))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo("IDEMPOTENCY_KEY_REUSED");
        assertThat(accounts.findById(payer.getId()).orElseThrow().getBalanceCents()).isEqualTo(40_00);
    }

    @Test
    void aRejectedRequestWritesNothingAndCanBeRetriedWithTheSameKey() {
        Account payer = fixture.account(AccountType.PERSONAL, 5_00);
        Account payee = fixture.account(AccountType.PERSONAL, 0);
        String key = WalletFixture.key();

        assertThatThrownBy(() -> transfers.transfer(key, payer.getId(), payee.getId(), Money.ofCents(10_00)))
                .extracting("code").isEqualTo("INSUFFICIENT_FUNDS");
        transfers.deposit(WalletFixture.key(), payer.getId(), Money.ofCents(5_00));

        TransferResult retry = transfers.transfer(key, payer.getId(), payee.getId(), Money.ofCents(10_00));
        assertThat(retry.replayed()).isFalse();
        assertThat(accounts.findById(payee.getId()).orElseThrow().getBalanceCents()).isEqualTo(10_00);
    }
}
