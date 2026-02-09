package com.dinoventures.wallet.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class BalanceRepo {
    private final JdbcTemplate jdbc;
    public BalanceRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public Map<UUID, Long> lockBalances(List<UUID> accountIds) {
        List<UUID> sorted = accountIds.stream().sorted((a,b)->a.toString().compareTo(b.toString())).toList();
        String inClause = sorted.stream().map(x -> "?").collect(Collectors.joining(","));
        String sql = "select account_id, balance from account_balance where account_id in ("+inClause+") order by account_id for update";

        return jdbc.query(sql, rs -> {
            Map<UUID, Long> m = new java.util.HashMap<>();
            while(rs.next()){
                m.put(UUID.fromString(rs.getString("account_id")), rs.getLong("balance"));
            }
            return m;
        }, sorted.toArray());
    }

    public void applyDelta(UUID accountId, long delta) {
        jdbc.update("update account_balance set balance = balance + ?, updated_at = now() where account_id=?",
                delta, accountId);
    }
}
