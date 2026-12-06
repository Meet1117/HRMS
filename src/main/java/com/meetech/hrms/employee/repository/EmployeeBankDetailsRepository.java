package com.meetech.hrms.employee.repository;

import java.util.Optional;

import com.meetech.hrms.employee.entity.EmployeeBankDetails;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeBankDetailsRepository extends JpaRepository<EmployeeBankDetails, Long> {

    Optional<EmployeeBankDetails> findByEmployeeId(Long employeeId);
}
