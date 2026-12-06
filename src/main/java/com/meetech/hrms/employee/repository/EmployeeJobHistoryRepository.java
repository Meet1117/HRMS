package com.meetech.hrms.employee.repository;

import java.util.List;
import java.util.Optional;

import com.meetech.hrms.employee.entity.EmployeeJobHistory;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeJobHistoryRepository extends JpaRepository<EmployeeJobHistory, Long> {

    @EntityGraph(attributePaths = {"branch", "department", "designation", "grade", "shift", "employmentType",
            "reportingManager"})
    List<EmployeeJobHistory> findByEmployeeIdOrderByEffectiveFromDescIdDesc(Long employeeId);

    Optional<EmployeeJobHistory> findFirstByEmployeeIdOrderByEffectiveFromDescIdDesc(Long employeeId);
}
