package com.meetech.hrms.common.security;

/**
 * Answers "is employee B inside viewer A's TEAM / DEPARTMENT / BRANCH?". Needs reporting lines,
 * departments and branches, which arrive with the employee master (Step 4).
 */
public interface EmployeeScopeResolver {

    boolean isInScope(DataScope scope, Long viewerEmployeeId, Long targetEmployeeId);
}
