package com.meetech.hrms.auth.repository;

import java.util.List;

import com.meetech.hrms.auth.entity.PasswordHistory;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, Long> {

    /** Most recent first. */
    List<PasswordHistory> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Limit limit);

    /** Hard delete of every row of one account (Setup → Users → Delete user) – soft-deleted rows too. */
    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM password_history WHERE user_id = :userId", nativeQuery = true)
    int deleteAllOfUser(@Param("userId") Long userId);
}
