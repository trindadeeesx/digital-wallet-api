package com.trindade.wallet.account;

import com.trindade.wallet.shared.BusinessRuleException;
import com.trindade.wallet.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Account {

    @Id
    private UUID id;

    @Column(name = "holder_name", nullable = false)
    private String holderName;

    @Column(nullable = false)
    private String document;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType type;

    @Column(name = "balance_cents", nullable = false)
    private long balanceCents;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static Account open(String holderName, String document, String email, AccountType type, Instant now) {
        if (type == AccountType.SYSTEM) {
            throw new BusinessRuleException("INVALID_ACCOUNT_TYPE", "System accounts cannot be opened through the API");
        }
        Account account = new Account();
        account.id = UUID.randomUUID();
        account.holderName = holderName;
        account.document = document;
        account.email = email;
        account.type = type;
        account.balanceCents = 0;
        account.createdAt = now;
        return account;
    }

    /** Must be called with the account row locked. System accounts may go negative. */
    public void debit(Money amount) {
        if (type != AccountType.SYSTEM && balanceCents < amount.cents()) {
            throw new BusinessRuleException("INSUFFICIENT_FUNDS", "Insufficient funds in account " + id);
        }
        balanceCents = Math.subtractExact(balanceCents, amount.cents());
    }

    /** Must be called with the account row locked. */
    public void credit(Money amount) {
        balanceCents = Math.addExact(balanceCents, amount.cents());
    }

    public boolean canSendTransfers() {
        return type == AccountType.PERSONAL;
    }

    public boolean isSystem() {
        return type == AccountType.SYSTEM;
    }
}
