package com.meetech.hrms.employee.entity;

/** Why a job-history row was added. JOINING is created automatically with the employee. */
public enum JobChangeType {
    JOINING,
    TRANSFER,
    PROMOTION,
    REDESIGNATION,
    MANAGER_CHANGE,
    SHIFT_CHANGE,
    EMPLOYMENT_TYPE_CHANGE,
    STATUS_CHANGE,
    CORRECTION
}
