package com.dinoventures.wallet.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class IdempotencyRepo {
    private final JdbcTemplate jdbc;
    public IdempotencyRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public Optional<UUID> findLedgerEntryByKey(String endpoint, String key) {
        return jdbc.query("select ledger_entry_id from idempotency_record where endpoint=? and idempotency_key=?",
                rs -> rs.next() ? Optional.of(UUID.fromString(rs.getString("ledger_entry_id"))) : Optional.empty(),
                endpoint, key);
    }

    public boolean tryInsert(String endpoint, String key, String requestHash, UUID ledgerEntryId) {
        int updated = jdbc.update(
                "insert into idempotency_record(id, endpoint, idempotency_key, request_hash, ledger_entry_id) " +
                        "values (?,?,?,?,?) on conflict (endpoint, idempotency_key) do nothing",
                UUID.randomUUID(), endpoint, key, requestHash, ledgerEntryId
        );
        return updated == 1;
    }
}
