package com.trindade.wallet.transfer;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountRepository;
import com.trindade.wallet.account.SystemAccounts;
import com.trindade.wallet.ledger.LedgerEntry;
import com.trindade.wallet.ledger.LedgerEntryRepository;
import com.trindade.wallet.outbox.OutboxWriter;
import com.trindade.wallet.shared.BadRequestException;
import com.trindade.wallet.shared.BusinessRuleException;
import com.trindade.wallet.shared.ConflictException;
import com.trindade.wallet.shared.Money;
import com.trindade.wallet.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Moves money. Every operation runs in one transaction that:
 * <ol>
 *   <li>takes an advisory lock on the Idempotency-Key and replays a stored result if there is one;</li>
 *   <li>locks both accounts in id order (no deadlocks between opposite transfers);</li>
 *   <li>updates the balances, writes the transfer, its two ledger entries and an outbox event.</li>
 * </ol>
 * Either all of it commits or none of it does.
 */
@Service
@RequiredArgsConstructor
public class TransferService {

    private static final int MAX_KEY_LENGTH = 100;

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerEntryRepository ledger;
    private final IdempotencyLock idempotencyLock;
    private final OutboxWriter outbox;
    private final Clock clock;

    @Transactional
    public TransferResult transfer(String idempotencyKey, UUID payerId, UUID payeeId, Money amount) {
        return apply(idempotencyKey, new TransferRequest(TransferKind.TRANSFER, payerId, payeeId, amount));
    }

    @Transactional
    public TransferResult deposit(String idempotencyKey, UUID accountId, Money amount) {
        return apply(idempotencyKey, new TransferRequest(TransferKind.DEPOSIT, SystemAccounts.CASH_IN, accountId, amount));
    }

    @Transactional(readOnly = true)
    public Transfer get(UUID id) {
        return transfers.findById(id)
                .orElseThrow(() -> new NotFoundException("TRANSFER_NOT_FOUND", "Transfer " + id + " not found"));
    }

    private TransferResult apply(String idempotencyKey, TransferRequest request) {
        validateKey(idempotencyKey);
        idempotencyLock.acquire(idempotencyKey);

        var previous = transfers.findByIdempotencyKey(idempotencyKey);
        if (previous.isPresent()) {
            if (!previous.get().getRequestHash().equals(request.fingerprint())) {
                throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                        "This Idempotency-Key was already used for a different request");
            }
            return new TransferResult(previous.get(), true);
        }

        if (request.sourceAccountId().equals(request.targetAccountId())) {
            throw new BusinessRuleException("SAME_ACCOUNT", "Payer and payee must be different accounts");
        }

        Map<UUID, Account> locked = accounts
                .lockAllOrderedById(List.of(request.sourceAccountId(), request.targetAccountId()))
                .stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
        Account source = customerOrSystem(locked, request.sourceAccountId(), request.kind() == TransferKind.DEPOSIT);
        Account target = customerOrSystem(locked, request.targetAccountId(), false);

        if (request.kind() == TransferKind.TRANSFER && !source.canSendTransfers()) {
            throw new BusinessRuleException("MERCHANT_CANNOT_SEND", "Merchant accounts can only receive transfers");
        }

        Instant now = clock.instant();
        source.debit(request.amount());
        target.credit(request.amount());

        Transfer transfer = transfers.save(Transfer.record(request, idempotencyKey, now));
        ledger.saveAll(List.of(
                LedgerEntry.of(transfer.getId(), source, -request.amount().cents(), now),
                LedgerEntry.of(transfer.getId(), target, request.amount().cents(), now)));
        outbox.append("Transfer", transfer.getId(), TransferCompletedEvent.TYPE, TransferCompletedEvent.of(transfer));

        return new TransferResult(transfer, false);
    }

    /** System accounts exist only as the hidden counterpart of deposits. */
    private static Account customerOrSystem(Map<UUID, Account> locked, UUID id, boolean systemAllowed) {
        Account account = locked.get(id);
        if (account == null || (account.isSystem() && !systemAllowed)) {
            throw new NotFoundException("ACCOUNT_NOT_FOUND", "Account " + id + " not found");
        }
        return account;
    }

    private static void validateKey(String key) {
        if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH) {
            throw new BadRequestException("INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key header must have between 1 and " + MAX_KEY_LENGTH + " characters");
        }
    }
}
