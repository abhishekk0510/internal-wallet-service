package com.dinoventures.wallet.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class BalanceQueryRepo {
    private final JdbcTemplate jdbc;
    public BalanceQueryRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public List<Row> listBalancesByWallet(UUID walletId) {
        return jdbc.query(
                "select at.code as asset_code, ab.balance as balance " +
                        "from account a " +
                        "join asset_type at on at.id = a.asset_type_id " +
                        "join account_balance ab on ab.account_id = a.id " +
                        "where a.wallet_id = ? order by at.code",
                (rs, n) -> new Row(rs.getString("asset_code"), rs.getLong("balance")),
                walletId
        );
    }

    public record Row(String assetCode, long balance) {}
}
