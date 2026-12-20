package com.trindade.wallet.web;

import com.trindade.wallet.transfer.Transfer;
import com.trindade.wallet.transfer.TransferKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

final class TransferDtos {

    private TransferDtos() {
    }

    record TransferRequestBody(
            @NotNull UUID payerId,
            @NotNull UUID payeeId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) @Schema(example = "25.00") BigDecimal amount) {
    }

    record DepositRequestBody(
            @NotNull UUID accountId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) @Schema(example = "150.00") BigDecimal amount) {
    }

    record TransferResponse(UUID id, TransferKind kind,
                            @Schema(description = "Absent for deposits, which come from outside the wallet") UUID payerId,
                            UUID payeeId, @Schema(example = "25.00") BigDecimal amount, String currency,
                            Instant createdAt) {

        static TransferResponse of(Transfer transfer) {
            UUID payer = transfer.getKind() == TransferKind.DEPOSIT ? null : transfer.getSourceAccountId();
            return new TransferResponse(transfer.getId(), transfer.getKind(), payer, transfer.getTargetAccountId(),
                    transfer.amount().toDecimal(), "BRL", transfer.getCreatedAt());
        }
    }
}
