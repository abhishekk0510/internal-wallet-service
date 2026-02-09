package com.dinoventures.wallet.repo;

import com.dinoventures.wallet.domain.OwnerType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class WalletRepo {
    private final JdbcTemplate jdbc;
    public WalletRepo(JdbcTemplate jdbc){ this.jdbc = jdbc; }

    public Optional<UUID> findWalletId(OwnerType ownerType, UUID ownerId) {
        return jdbc.query("select id from wallet where owner_type = ? and owner_id = ? and name='PRIMARY'",
                rs -> rs.next() ? Optional.of(UUID.fromString(rs.getString("id"))) : Optional.empty(),
                ownerType.name(), ownerId);
    }
}
