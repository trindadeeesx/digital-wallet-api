package com.trindade.wallet.support;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountService;
import com.trindade.wallet.account.AccountType;
import com.trindade.wallet.shared.Money;
import com.trindade.wallet.transfer.TransferService;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class WalletFixture {

    private final AccountService accounts;
    private final TransferService transfers;

    public WalletFixture(AccountService accounts, TransferService transfers) {
        this.accounts = accounts;
        this.transfers = transfers;
    }

    public Account account(AccountType type, long balanceCents) {
        String document = String.format("%011d", ThreadLocalRandom.current().nextLong(1, 99_999_999_999L));
        Account account = accounts.open("Cliente " + document, document, document + "@example.com", type);
        if (balanceCents > 0) {
            transfers.deposit(key(), account.getId(), Money.ofCents(balanceCents));
        }
        return account;
    }

    public static String key() {
        return UUID.randomUUID().toString();
    }
}
