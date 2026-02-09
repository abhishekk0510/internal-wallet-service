package com.dinoventures.wallet.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AssetRepo {
    private final JdbcTemplate jdbc;
    public AssetRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public Optional<UUID> findAssetIdByCode(String code) {
        return jdbc.query("select id from asset_type where code = ?",
                rs -> rs.next() ? Optional.of(UUID.fromString(rs.getString("id"))) : Optional.empty(),
                code);
    }
}
