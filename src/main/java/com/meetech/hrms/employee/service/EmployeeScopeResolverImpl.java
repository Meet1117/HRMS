package com.meetech.hrms.employee.service;

import java.util.Objects;

import com.meetech.hrms.common.security.DataScope;
import com.meetech.hrms.common.security.EmployeeScopeResolver;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.repository.EmployeeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Real data scopes from employee data (replaces the Step 2 placeholder):
 * TEAM = direct and indirect reports · DEPARTMENT = same department or one of its sub-departments ·
 * BRANCH = same branch.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeScopeResolverImpl implements EmployeeScopeResolver {

    private final EmployeeRepository employeeRepository;

    @Override
    public boolean isInScope(DataScope scope, Long viewerEmployeeId, Long targetEmployeeId) {
        if (viewerEmployeeId == null || targetEmployeeId == null) {
            return false;
        }
        return switch (scope) {
            case ALL -> true;
            case SELF -> viewerEmployeeId.equals(targetEmployeeId);
            case TEAM -> employeeRepository.reportsTo(targetEmployeeId, viewerEmployeeId);
            case DEPARTMENT -> sameDepartmentTree(viewerEmployeeId, targetEmployeeId);
            case BRANCH -> sameBranch(viewerEmployeeId, targetEmployeeId);
        };
    }

    private boolean sameDepartmentTree(Long viewerId, Long targetId) {
        Employee viewer = employeeRepository.findById(viewerId).orElse(null);
        Employee target = employeeRepository.findById(targetId).orElse(null);
        return viewer != null && target != null && employeeRepository
                .findDepartmentSubtreeIds(viewer.getDepartment().getId()).contains(target.getDepartment().getId());
    }

    private boolean sameBranch(Long viewerId, Long targetId) {
        Employee viewer = employeeRepository.findById(viewerId).orElse(null);
        Employee target = employeeRepository.findById(targetId).orElse(null);
        return viewer != null && target != null
                && Objects.equals(viewer.getBranch().getId(), target.getBranch().getId());
    }
}
