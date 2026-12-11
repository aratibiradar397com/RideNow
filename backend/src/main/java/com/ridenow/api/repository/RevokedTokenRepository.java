package com.ridenow.api.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ridenow.api.entity.RevokedTokenEntity;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, Long> {
    boolean existsByTokenId(String tokenId);

    @Modifying
    @Query("delete from RevokedTokenEntity token where token.expiresAt < :now")
    int deleteAllExpired(@Param("now") Instant now);
}
