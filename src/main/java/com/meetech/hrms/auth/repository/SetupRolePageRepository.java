package com.meetech.hrms.auth.repository;

import java.util.List;

import com.meetech.hrms.auth.entity.SetupRolePage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SetupRolePageRepository extends JpaRepository<SetupRolePage, Long> {

    /** Codes of every permission whose page the Setup role allows. */
    @Query("""
            SELECT p.code FROM Permission p, SetupRolePage srp
            WHERE srp.page.id = p.pageId AND srp.setupRole.id = :setupRoleId""")
    List<String> findAllowedPermissionCodes(@Param("setupRoleId") Long setupRoleId);

    @Query("SELECT srp FROM SetupRolePage srp JOIN FETCH srp.page WHERE srp.setupRole.id = :setupRoleId")
    List<SetupRolePage> findBySetupRoleIdWithPage(@Param("setupRoleId") Long setupRoleId);

    /** [setup role id, number of allowed pages] per role. */
    @Query("SELECT srp.setupRole.id, COUNT(srp) FROM SetupRolePage srp GROUP BY srp.setupRole.id")
    List<Object[]> countPerSetupRole();
}
