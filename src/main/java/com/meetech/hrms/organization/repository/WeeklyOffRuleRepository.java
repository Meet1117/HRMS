package com.meetech.hrms.organization.repository;

import java.time.DayOfWeek;
import java.util.List;

import com.meetech.hrms.organization.entity.WeeklyOffRule;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeeklyOffRuleRepository extends JpaRepository<WeeklyOffRule, Long> {

    @EntityGraph(attributePaths = {"branch", "shift"})
    @Query("""
            SELECT r FROM WeeklyOffRule r
            WHERE (:branchId IS NULL OR r.branch.id = :branchId) AND (:active IS NULL OR r.active = :active)""")
    Page<WeeklyOffRule> search(@Param("branchId") Long branchId, @Param("active") Boolean active, Pageable pageable);

    /** Another ACTIVE rule for the same branch + shift (or branch-level) + weekday? */
    @Query("""
            SELECT COUNT(r) > 0 FROM WeeklyOffRule r
            WHERE r.active = TRUE AND r.branch.id = :branchId AND r.dayOfWeek = :day
              AND ((:shiftId IS NULL AND r.shift IS NULL) OR r.shift.id = :shiftId)
              AND (:excludeId IS NULL OR r.id <> :excludeId)""")
    boolean existsActiveDuplicate(@Param("branchId") Long branchId, @Param("shiftId") Long shiftId,
                                  @Param("day") DayOfWeek day, @Param("excludeId") Long excludeId);

    @Query("SELECT r FROM WeeklyOffRule r LEFT JOIN FETCH r.shift WHERE r.active = TRUE AND r.branch.id = :branchId")
    List<WeeklyOffRule> findActiveByBranchId(@Param("branchId") Long branchId);
}
