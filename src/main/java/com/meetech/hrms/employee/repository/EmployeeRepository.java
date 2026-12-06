package com.meetech.hrms.employee.repository;

import java.util.List;
import java.util.Optional;

import com.meetech.hrms.employee.entity.Employee;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    @EntityGraph(attributePaths = {"branch", "department", "designation", "grade", "shift", "employmentType",
            "reportingManager"})
    @Query("SELECT e FROM Employee e WHERE e.id = :id")
    Optional<Employee> findWithJobById(@Param("id") Long id);

    boolean existsByEmployeeCode(String employeeCode);

    @Query("SELECT COUNT(e) > 0 FROM Employee e WHERE LOWER(e.officialEmail) = LOWER(:email) AND (:excludeId IS NULL OR e.id <> :excludeId)")
    boolean existsOfficialEmail(@Param("email") String email, @Param("excludeId") Long excludeId);

    Optional<Employee> findByEmployeeCode(String employeeCode);

    /** Serialises code generation (one transaction at a time) for the rest of the transaction. */
    @Query(value = "SELECT pg_advisory_xact_lock(:key)", nativeQuery = true)
    void lockForCodeGeneration(@Param("key") long key);

    /** Highest number used by codes of the form EMP0001 (0 if none). */
    @Query(value = """
            SELECT COALESCE(MAX(CAST(SUBSTRING(employee_code FROM 4) AS INTEGER)), 0)
            FROM employees WHERE employee_code ~ '^EMP[0-9]{1,9}$'""", nativeQuery = true)
    int maxGeneratedCodeNumber();

    /** Everyone reporting to the manager, directly or indirectly (UNION also stops loops). */
    @Query(value = """
            WITH RECURSIVE team AS (
                SELECT id FROM employees WHERE reporting_manager_id = :managerId AND NOT is_deleted
                UNION
                SELECT e.id FROM employees e JOIN team t ON e.reporting_manager_id = t.id WHERE NOT e.is_deleted
            ) SELECT id FROM team""", nativeQuery = true)
    List<Long> findTeamIds(@Param("managerId") Long managerId);

    /** True if {@code employeeId} is in the reporting tree under {@code managerId}. */
    @Query(value = """
            WITH RECURSIVE chain AS (
                SELECT reporting_manager_id AS manager_id FROM employees WHERE id = :employeeId
                UNION
                SELECT e.reporting_manager_id FROM employees e JOIN chain c ON e.id = c.manager_id
            ) SELECT EXISTS (SELECT 1 FROM chain WHERE manager_id = :managerId)""", nativeQuery = true)
    boolean reportsTo(@Param("employeeId") Long employeeId, @Param("managerId") Long managerId);

    /** The department and all its sub-departments. */
    @Query(value = """
            WITH RECURSIVE tree AS (
                SELECT id FROM departments WHERE id = :departmentId
                UNION
                SELECT d.id FROM departments d JOIN tree t ON d.parent_department_id = t.id
            ) SELECT id FROM tree""", nativeQuery = true)
    List<Long> findDepartmentSubtreeIds(@Param("departmentId") Long departmentId);

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.reportingManager.id = :managerId AND e.status <> 'EXITED'")
    long countActiveReports(@Param("managerId") Long managerId);
}
