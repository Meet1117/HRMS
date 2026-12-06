package com.meetech.hrms.auth.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.meetech.hrms.auth.entity.User;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {


    /** Sign-in and "Forgot password" look accounts up by username only (unique, stored lower-case). */
    Optional<User> findByUsername(String username);

    /**
     * Accounts an employee can be given (no employee yet, or {@code employeeId}'s own), matching
     * {@code contains} in username, name or email – best matches first: exact username, username
     * starting with the text, name starting with it, a later word of the name starting with it, then
     * anything containing it. With a page size this is a top-N query (PostgreSQL keeps only the best N
     * rows in a small heap instead of sorting every match).
     *
     * @param exact     the typed text, lower-case
     * @param prefix    exact + "%" (LIKE-escaped)
     * @param wordStart "% " + exact + "%"
     * @param contains  "%" + exact + "%"
     */
    @Query("""
            SELECT u FROM User u
            WHERE (u.employeeId IS NULL OR u.employeeId = :employeeId)
              AND (LOWER(u.username) LIKE :contains ESCAPE '\\'
                   OR LOWER(u.displayName) LIKE :contains ESCAPE '\\'
                   OR LOWER(u.email) LIKE :contains ESCAPE '\\')
            ORDER BY CASE
                       WHEN LOWER(u.username) = :exact THEN 0
                       WHEN LOWER(u.username) LIKE :prefix ESCAPE '\\' THEN 1
                       WHEN LOWER(u.displayName) LIKE :prefix ESCAPE '\\' THEN 2
                       WHEN LOWER(u.displayName) LIKE :wordStart ESCAPE '\\' THEN 3
                       ELSE 4
                     END,
                     u.displayName, u.id""")
    List<User> searchAssignable(@Param("exact") String exact, @Param("prefix") String prefix,
                                @Param("wordStart") String wordStart, @Param("contains") String contains,
                                @Param("employeeId") Long employeeId, Pageable pageable);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    /** Active accounts whose Setup role lets them open Setup (Administrator always does). */
    @Query("""
            SELECT COUNT(u) FROM User u, SetupRole sr
            WHERE sr.id = u.setupRoleId AND u.active = TRUE
              AND (sr.code = 'ADMINISTRATOR' OR sr.setupAccess = TRUE)""")
    long countActiveWithSetupAccess();

    /** Like {@link #countActiveWithSetupAccess()}, but ignoring the accounts of one Setup role. */
    @Query("""
            SELECT COUNT(u) FROM User u, SetupRole sr
            WHERE sr.id = u.setupRoleId AND u.active = TRUE AND sr.id <> :setupRoleId
              AND (sr.code = 'ADMINISTRATOR' OR sr.setupAccess = TRUE)""")
    long countActiveWithSetupAccessOutside(@Param("setupRoleId") Long setupRoleId);

    /** [setup role id, number of accounts] per Setup role (active or not). */
    @Query("SELECT u.setupRoleId, COUNT(u) FROM User u GROUP BY u.setupRoleId")
    List<Object[]> countPerSetupRole();

    long countBySetupRoleId(Long setupRoleId);

    Optional<User> findByEmployeeId(Long employeeId);

    List<User> findByEmployeeIdIn(Collection<Long> employeeIds);

    /**
     * Hard delete of the account row (Setup → Users → Delete user). Its roles, password links and
     * password history must be deleted first; its sign-in logs keep their snapshots (user_id → NULL).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM users WHERE id = :id", nativeQuery = true)
    int hardDelete(@Param("id") Long id);
}
