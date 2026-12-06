package com.meetech.hrms.auth.repository;

import java.util.Collection;
import java.util.List;

import com.meetech.hrms.auth.entity.RolePermission;
import com.meetech.hrms.common.security.DataScope;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    /** A granted permission code + its scope (one row per role that grants it). */
    record Grant(String code, DataScope scope) {
    }

    @Query("""
            SELECT new com.meetech.hrms.auth.repository.RolePermissionRepository$Grant(p.code, rp.dataScope)
            FROM RolePermission rp JOIN rp.permission p JOIN rp.role r
            WHERE r.code IN :roleCodes""")
    List<Grant> findGrantsByRoleCodes(@Param("roleCodes") Collection<String> roleCodes);

    @Query("SELECT rp FROM RolePermission rp JOIN FETCH rp.permission WHERE rp.role.id = :roleId")
    List<RolePermission> findByRoleIdWithPermission(@Param("roleId") Long roleId);

    @Query("SELECT rp.role.id, COUNT(rp) FROM RolePermission rp GROUP BY rp.role.id")
    List<Object[]> countPerRole();
}
