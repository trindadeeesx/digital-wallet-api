package com.trindade.wallet.ledger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Page<LedgerEntry> findByAccountIdOrderByIdDesc(UUID accountId, Pageable pageable);

    List<LedgerEntry> findByTransferId(UUID transferId);

    @Query("select coalesce(sum(e.amountCents), 0) from LedgerEntry e where e.accountId = :accountId")
    long sumByAccount(@Param("accountId") UUID accountId);

    @Query("select coalesce(sum(e.amountCents), 0) from LedgerEntry e")
    long sumAll();
}
