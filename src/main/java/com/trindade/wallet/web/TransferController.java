package com.trindade.wallet.web;

import com.trindade.wallet.shared.Money;
import com.trindade.wallet.transfer.TransferResult;
import com.trindade.wallet.transfer.TransferService;
import com.trindade.wallet.web.TransferDtos.DepositRequestBody;
import com.trindade.wallet.web.TransferDtos.TransferRequestBody;
import com.trindade.wallet.web.TransferDtos.TransferResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@Tag(name = "Transfers", description = "Money movements. Every write needs an Idempotency-Key.")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class TransferController {

    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    static final String REPLAYED = "Idempotent-Replayed";
    private static final String KEY_DOC = "Unique key chosen by the client (a UUID works). Retrying with the same "
            + "key and body returns the original result instead of moving the money twice.";

    private final TransferService transfers;

    @Operation(summary = "Transfer between accounts",
            description = "Moves money from a PERSONAL account to any other customer account. Returns 201 the first "
                    + "time and 200 with `Idempotent-Replayed: true` on a retry with the same key.")
    @PostMapping("/transfers")
    ResponseEntity<TransferResponse> transfer(
            @Parameter(description = KEY_DOC, required = true) @RequestHeader(IDEMPOTENCY_KEY) String key,
            @RequestBody @Valid TransferRequestBody body) {
        return respond(transfers.transfer(key, body.payerId(), body.payeeId(), Money.of(body.amount())));
    }

    @Operation(summary = "Deposit into an account",
            description = "Adds money to an account, as a cash-in from outside the wallet. Same idempotency rules.")
    @PostMapping("/deposits")
    ResponseEntity<TransferResponse> deposit(
            @Parameter(description = KEY_DOC, required = true) @RequestHeader(IDEMPOTENCY_KEY) String key,
            @RequestBody @Valid DepositRequestBody body) {
        return respond(transfers.deposit(key, body.accountId(), Money.of(body.amount())));
    }

    @Operation(summary = "Get a transfer or deposit")
    @GetMapping("/transfers/{id}")
    TransferResponse get(@PathVariable UUID id) {
        return TransferResponse.of(transfers.get(id));
    }

    private static ResponseEntity<TransferResponse> respond(TransferResult result) {
        var body = TransferResponse.of(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.status(HttpStatus.OK).header(REPLAYED, "true").body(body);
        }
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/transfers/{id}").build(body.id());
        return ResponseEntity.created(location).body(body);
    }
}
