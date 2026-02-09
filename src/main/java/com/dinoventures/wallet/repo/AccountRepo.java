package com.dinoventures.wallet.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountRepo {
    private final JdbcTemplate jdbc;
    public AccountRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public Optional<UUID> findAccountId(UUID walletId, UUID assetTypeId) {
        return jdbc.query("select id from account where wallet_id = ? and asset_type_id = ?",
                rs -> rs.next() ? Optional.of(UUID.fromString(rs.getString("id"))) : Optional.empty(),
                walletId, assetTypeId);
    }

    public Optional<Long> getBalance(UUID accountId) {
        return jdbc.query("select balance from account_balance where account_id = ?",
                rs -> rs.next() ? Optional.of(rs.getLong("balance")) : Optional.empty(),
                accountId);
    }
}
