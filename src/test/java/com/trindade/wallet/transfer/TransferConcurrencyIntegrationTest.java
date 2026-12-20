package com.trindade.wallet.transfer;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountRepository;
import com.trindade.wallet.account.AccountType;
import com.trindade.wallet.ledger.LedgerEntryRepository;
import com.trindade.wallet.shared.BusinessRuleException;
import com.trindade.wallet.shared.Money;
import com.trindade.wallet.support.Concurrently;
import com.trindade.wallet.support.Concurrently.Outcome;
import com.trindade.wallet.support.IntegrationTest;
import com.trindade.wallet.support.WalletFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class TransferConcurrencyIntegrationTest {

    @Autowired TransferService transfers;
    @Autowired AccountRepository accounts;
    @Autowired LedgerEntryRepository ledger;
    @Autowired WalletFixture fixture;

    @Test
    void concurrentTransfersNeverSpendMoreThanTheBalance() throws Exception {
        Account payer = fixture.account(AccountType.PERSONAL, 10_00);
        Account payee = fixture.account(AccountType.PERSONAL, 0);

        List<Outcome<TransferResult>> outcomes = Concurrently.run(50, i -> () ->
                transfers.transfer(WalletFixture.key(), payer.getId(), payee.getId(), Money.ofCents(1_00)));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(10);
        assertThat(outcomes).filteredOn(o -> !o.succeeded())
                .allSatisfy(o -> assertThat(o.error())
                        .isInstanceOf(BusinessRuleException.class)
                        .extracting("code").isEqualTo("INSUFFICIENT_FUNDS"));
        assertThat(balance(payer)).isZero();
        assertThat(balance(payee)).isEqualTo(10_00);
        assertLedgerMatchesBalances(payer, payee);
    }

    @Test
    void oppositeTransfersAtTheSameTimeDoNotDeadlockOrLoseMoney() throws Exception {
        Account a = fixture.account(AccountType.PERSONAL, 100_00);
        Account b = fixture.account(AccountType.PERSONAL, 100_00);

        List<Outcome<TransferResult>> outcomes = Concurrently.run(60, i -> () -> i % 2 == 0
                ? transfers.transfer(WalletFixture.key(), a.getId(), b.getId(), Money.ofCents(1_00))
                : transfers.transfer(WalletFixture.key(), b.getId(), a.getId(), Money.ofCents(1_00)));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(balance(a)).isEqualTo(100_00);
        assertThat(balance(b)).isEqualTo(100_00);
        assertLedgerMatchesBalances(a, b);
    }

    @Test
    void theWholeLedgerAlwaysSumsToZero() {
        // Every transfer is a debit and a credit of the same size, deposits included
        // (their debit lands on the cash-in system account).
        assertThat(ledger.sumAll()).isZero();
    }

    private long balance(Account account) {
        return accounts.findById(account.getId()).orElseThrow().getBalanceCents();
    }

    private void assertLedgerMatchesBalances(Account... checked) {
        for (Account account : checked) {
            assertThat(ledger.sumByAccount(account.getId())).isEqualTo(balance(account));
        }
        assertThat(ledger.sumAll()).isZero();
    }
}
