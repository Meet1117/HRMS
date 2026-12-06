package com.meetech.hrms.employee.service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

import com.meetech.hrms.common.util.EmployeeLookup;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.repository.EmployeeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** "EMP0012 · Meet Patel" labels for other modules (see {@link EmployeeLookup}). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeLookupImpl implements EmployeeLookup {

    private final EmployeeRepository employeeRepository;

    @Override
    public Map<Long, String> labels(Collection<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return employeeRepository.findAllById(employeeIds).stream()
                .collect(Collectors.toMap(Employee::getId, e -> e.getEmployeeCode() + " · " + e.fullName()));
    }
}
