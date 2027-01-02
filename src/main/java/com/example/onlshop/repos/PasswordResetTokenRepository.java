package com.example.onlshop.repos;

import com.example.onlshop.entity.PasswordResetToken;
import com.example.onlshop.entity.User;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    boolean existsByUserAndCreatedAtAfter(User user, Instant time);

    @Modifying
    @Query("update PasswordResetToken t set t.used = true where t.user = :user")
    void invalidateAll(@Param("user") User user);

    @Modifying
    @Query("update RefreshToken r set r.revoked = true where r.user = :user")
    void revokeSessions(@Param("user") User user);

    // Chỉ một request được "dùng" token, kể cả khi gửi cùng lúc
    @Modifying
    @Query("update PasswordResetToken t set t.used = true where t.id = :id and t.used = false")
    int markUsed(@Param("id") Long id);
}
