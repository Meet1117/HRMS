package com.meetech.hrms.auth.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.meetech.hrms.auth.entity.PasswordResetToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Query("SELECT t FROM PasswordResetToken t JOIN FETCH t.user WHERE t.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findByTokenHash(@Param("tokenHash") String tokenHash);

    @Query("SELECT t FROM PasswordResetToken t WHERE t.user.id = :userId AND t.usedAt IS NULL AND t.expiresAt > :now")
    List<PasswordResetToken> findUsableByUserId(@Param("userId") Long userId, @Param("now") Instant now);

    /** Hard delete of every row of one account (Setup → Users → Delete user) – soft-deleted rows too. */
    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM password_reset_tokens WHERE user_id = :userId", nativeQuery = true)
    int deleteAllOfUser(@Param("userId") Long userId);
}
