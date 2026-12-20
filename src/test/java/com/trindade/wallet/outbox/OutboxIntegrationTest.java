package com.trindade.wallet.outbox;

import com.trindade.wallet.account.Account;
import com.trindade.wallet.account.AccountType;
import com.trindade.wallet.shared.Money;
import com.trindade.wallet.support.IntegrationTest;
import com.trindade.wallet.support.WalletFixture;
import com.trindade.wallet.transfer.TransferCompletedEvent;
import com.trindade.wallet.transfer.TransferResult;
import com.trindade.wallet.transfer.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@IntegrationTest
class OutboxIntegrationTest {

    @MockitoBean EventPublisher publisher;

    @Autowired TransferService transfers;
    @Autowired OutboxRelay relay;
    @Autowired OutboxEventRepository events;
    @Autowired WalletFixture fixture;

    private Account payer;
    private Account payee;

    @BeforeEach
    void setUp() {
        payer = fixture.account(AccountType.PERSONAL, 100_00);
        payee = fixture.account(AccountType.PERSONAL, 0);
        drain();
    }

    @Test
    void aCompletedTransferIsPublishedOnceThroughTheOutbox() {
        TransferResult result = transfers.transfer(WalletFixture.key(), payer.getId(), payee.getId(), Money.ofCents(12_34));
        UUID transferId = result.transfer().getId();

        assertThat(events.findByAggregateId(transferId)).singleElement()
                .satisfies(event -> {
                    assertThat(event.getEventType()).isEqualTo(TransferCompletedEvent.TYPE);
                    assertThat(event.isPublished()).isFalse();
                    assertThat(event.getPayload().replace(" ", "")).contains("\"amount\":12.34", transferId.toString());
                });

        relay.relayBatch();

        verify(publisher).publish(argThat(e -> e.aggregateId().equals(transferId)));
        assertThat(events.findByAggregateId(transferId)).singleElement()
                .satisfies(event -> assertThat(event.isPublished()).isTrue());
        assertThat(relay.relayBatch()).isZero();
    }

    @Test
    void aFailedDeliveryIsKeptAndRetriedOnTheNextRun() {
        doThrow(new IllegalStateException("broker unavailable")).when(publisher).publish(any());
        UUID transferId = transfers.transfer(WalletFixture.key(), payer.getId(), payee.getId(), Money.ofCents(5_00))
                .transfer().getId();

        relay.relayBatch();

        assertThat(events.findByAggregateId(transferId)).singleElement().satisfies(event -> {
            assertThat(event.isPublished()).isFalse();
            assertThat(event.getAttempts()).isEqualTo(1);
            assertThat(event.getLastError()).isEqualTo("broker unavailable");
        });

        doNothing().when(publisher).publish(any());
        relay.relayBatch();

        assertThat(events.findByAggregateId(transferId)).singleElement().satisfies(event -> {
            assertThat(event.isPublished()).isTrue();
            assertThat(event.getAttempts()).isEqualTo(2);
        });
    }

    @Test
    void aRolledBackTransferLeavesNoEvent() {
        long before = events.count();

        assertThatThrownBy(() -> transfers.transfer(WalletFixture.key(), payer.getId(), payee.getId(),
                Money.ofCents(1_000_00))).extracting("code").isEqualTo("INSUFFICIENT_FUNDS");

        assertThat(events.count()).isEqualTo(before);
    }

    private void drain() {
        while (relay.relayBatch() > 0) {
            // publishes what earlier tests and the fixture deposits left behind
        }
    }
}
