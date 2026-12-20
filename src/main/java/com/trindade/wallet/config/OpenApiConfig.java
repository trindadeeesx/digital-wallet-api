package com.trindade.wallet.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The JSON at /v3/api-docs is exported in CI and published as static docs on GitHub Pages. */
@Configuration
public class OpenApiConfig {

    private static final String DESCRIPTION = """
            Digital wallet that moves money correctly under concurrency and retries.

            ## Guarantees

            - **No double spending.** Both accounts of a transfer are locked (`SELECT ... FOR UPDATE`) \
            in id order, so concurrent transfers are serialized and opposite ones never deadlock. A \
            database `CHECK` keeps customer balances from ever going negative.
            - **Exactly-once effect.** Writes require an `Idempotency-Key` header. A retry with the \
            same key and body returns the original result (`200` with `Idempotent-Replayed: true`); \
            the same key with another body is rejected with `409`.
            - **Double-entry ledger.** Every operation writes a debit and a credit of the same size. \
            The statement of an account is its ledger, and the ledger always sums to zero.
            - **Reliable events.** A `TransferCompleted` event is written to an outbox in the same \
            transaction and relayed afterwards, with retries (at-least-once delivery).

            ## Errors

            Errors follow RFC 9457 (`application/problem+json`) with a stable `code` field.

            | Status | Codes |
            |---|---|
            | 400 | Validation errors, `INVALID_IDEMPOTENCY_KEY`, missing `Idempotency-Key` |
            | 404 | `ACCOUNT_NOT_FOUND`, `TRANSFER_NOT_FOUND` |
            | 409 | `IDEMPOTENCY_KEY_REUSED`, `DOCUMENT_IN_USE`, `EMAIL_IN_USE` |
            | 422 | `INSUFFICIENT_FUNDS`, `MERCHANT_CANNOT_SEND`, `SAME_ACCOUNT`, `INVALID_AMOUNT` |

            Authentication is out of scope for this project: account ids travel in the request.
            """;

    @Bean
    OpenAPI walletOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Digital Wallet API")
                .version("v1")
                .description(DESCRIPTION)
                .license(new License().name("MIT")));
    }
}
