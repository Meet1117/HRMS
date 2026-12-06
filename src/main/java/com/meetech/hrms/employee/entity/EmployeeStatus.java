package com.meetech.hrms.employee.entity;

/** Employment status (Development Plan §4.2). EXITED employees keep their data but lose their login. */
public enum EmployeeStatus {
    ACTIVE,
    PROBATION,
    NOTICE_PERIOD,
    EXITED
}
