package com.meetech.hrms.auth.repository;

import java.util.Collection;
import java.util.List;

import com.meetech.hrms.auth.entity.UserRole;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    /** userId + role code, for loading the roles of a page of users in one query. */
    record UserRoleCode(Long userId, String roleCode) {
    }

    @Query("SELECT r.code FROM UserRole ur JOIN ur.role r WHERE ur.user.id = :userId ORDER BY r.sortOrder")
    List<String> findRoleCodesByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT new com.meetech.hrms.auth.repository.UserRoleRepository$UserRoleCode(ur.user.id, r.code)
            FROM UserRole ur JOIN ur.role r
            WHERE ur.user.id IN :userIds
            ORDER BY r.sortOrder""")
    List<UserRoleCode> findRoleCodesByUserIds(@Param("userIds") Collection<Long> userIds);

    @Query("SELECT ur FROM UserRole ur JOIN FETCH ur.role WHERE ur.user.id = :userId")
    List<UserRole> findByUserIdWithRole(@Param("userId") Long userId);

    /** Active users holding the role (used to protect the last Super Admin). */
    @Query("SELECT COUNT(ur) FROM UserRole ur WHERE ur.role.code = :roleCode AND ur.user.active = TRUE")
    long countActiveUsersWithRole(@Param("roleCode") String roleCode);

    /** Hard delete of every row of one account (Setup → Users → Delete user) – soft-deleted rows too. */
    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM user_roles WHERE user_id = :userId", nativeQuery = true)
    int deleteAllOfUser(@Param("userId") Long userId);
}
