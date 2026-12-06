package com.meetech.hrms.common.util;

import java.util.Collection;
import java.util.Map;

/**
 * Short labels of employee records for modules that can't depend on the employee module (e.g. Setup →
 * Users shows which employee an account is assigned to). Implemented by the employee module.
 */
public interface EmployeeLookup {

    /** employee id → "EMP0012 · Meet Patel" for the given ids (unknown ids are left out). */
    Map<Long, String> labels(Collection<Long> employeeIds);
}
