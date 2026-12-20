package com.trindade.wallet.web;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountService;
import com.trindade.wallet.web.AccountDtos.AccountResponse;
import com.trindade.wallet.web.AccountDtos.OpenAccountRequest;
import com.trindade.wallet.web.AccountDtos.StatementEntryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@Tag(name = "Accounts", description = "Wallets of people (PERSONAL) and shops (MERCHANT).")
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
class AccountController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AccountService accounts;

    @Operation(summary = "Open an account",
            description = "Creates an empty wallet. Document (CPF or CNPJ) and e-mail must be unique.")
    @PostMapping
    ResponseEntity<AccountResponse> open(@RequestBody @Valid OpenAccountRequest request) {
        Account account = accounts.open(request.holderName(), request.document(), request.email(), request.type());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(account.getId());
        return ResponseEntity.created(location).body(AccountResponse.of(account));
    }

    @Operation(summary = "Get an account", description = "Includes the current balance.")
    @GetMapping("/{id}")
    AccountResponse get(@PathVariable UUID id) {
        return AccountResponse.of(accounts.get(id));
    }

    @Operation(summary = "Account statement",
            description = "Ledger entries of the account, newest first. Each entry carries the balance right after it.")
    @GetMapping("/{id}/statement")
    PageResponse<StatementEntryResponse> statement(@PathVariable UUID id,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
        return PageResponse.of(accounts.statement(id, pageable), StatementEntryResponse::of);
    }
}
