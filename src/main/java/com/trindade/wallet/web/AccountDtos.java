package com.trindade.wallet.web;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountType;
import com.trindade.wallet.ledger.LedgerEntry;
import com.trindade.wallet.shared.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

final class AccountDtos {

    private AccountDtos() {
    }

    record OpenAccountRequest(
            @NotBlank @Size(max = 120) @Schema(example = "Maria Souza") String holderName,
            @NotBlank @Pattern(regexp = "\\d{11}|\\d{14}", message = "must be a CPF (11 digits) or CNPJ (14 digits)")
            @Schema(example = "12345678909", description = "CPF or CNPJ, digits only") String document,
            @NotBlank @Email @Size(max = 160) @Schema(example = "maria@example.com") String email,
            @NotNull @Schema(allowableValues = {"PERSONAL", "MERCHANT"}) AccountType type) {
    }

    record AccountResponse(UUID id, String holderName, String document, String email, AccountType type,
                           @Schema(example = "150.00") BigDecimal balance, String currency, Instant createdAt) {

        static AccountResponse of(Account account) {
            return new AccountResponse(account.getId(), account.getHolderName(), account.getDocument(),
                    account.getEmail(), account.getType(), Money.toDecimal(account.getBalanceCents()), "BRL",
                    account.getCreatedAt());
        }
    }

    record StatementEntryResponse(
            UUID transferId,
            @Schema(description = "Negative when money left the account", example = "-25.00") BigDecimal amount,
            @Schema(example = "125.00") BigDecimal balanceAfter,
            Instant createdAt) {

        static StatementEntryResponse of(LedgerEntry entry) {
            return new StatementEntryResponse(entry.getTransferId(), Money.toDecimal(entry.getAmountCents()),
                    Money.toDecimal(entry.getBalanceAfterCents()), entry.getCreatedAt());
        }
    }
}
