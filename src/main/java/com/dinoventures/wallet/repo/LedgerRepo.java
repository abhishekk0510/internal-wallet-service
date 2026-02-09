package com.dinoventures.wallet.repo;

import com.dinoventures.wallet.domain.TxType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class LedgerRepo {
    private final JdbcTemplate jdbc;
    public LedgerRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public UUID createLedgerEntry(TxType type, String reference, String idempotencyKey) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into ledger_entry(id, tx_type, reference, idempotency_key, created_at) values (?,?,?,?, now())",
                id, type.name(), reference, idempotencyKey);
        return id;
    }

    public void addPosting(UUID ledgerEntryId, UUID accountId, long delta) {
        jdbc.update("insert into ledger_posting(id, ledger_entry_id, account_id, delta) values (?,?,?,?)",
                UUID.randomUUID(), ledgerEntryId, accountId, delta);
    }

    public Optional<LedgerEntryView> getLedgerEntry(UUID id) {
        return jdbc.query("select id, tx_type, reference, idempotency_key, created_at from ledger_entry where id=?",
                rs -> rs.next() ? Optional.of(map(rs)) : Optional.empty(),
                id);
    }

    private LedgerEntryView map(ResultSet rs) throws SQLException {
        return new LedgerEntryView(
                UUID.fromString(rs.getString("id")),
                rs.getString("tx_type"),
                rs.getString("reference"),
                rs.getString("idempotency_key"),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    public record LedgerEntryView(UUID id, String txType, String reference, String idempotencyKey, Instant createdAt) {}
}
