package com.meetech.hrms.employee.dto;

import java.time.LocalDate;
import java.util.List;

import com.meetech.hrms.employee.entity.EmployeeStatus;
import com.meetech.hrms.employee.entity.Gender;
import com.meetech.hrms.employee.entity.MaritalStatus;
import com.meetech.hrms.employee.entity.WorkMode;

/**
 * Full employee record (no bank/statutory data – those have their own masked endpoints).
 *
 * @param hrRemarks    internal HR notes – only for users who may edit employees (null otherwise)
 * @param assignedUser the account the employee signs in with (null = none assigned)
 */
public record EmployeeResponse(
        Long id, String employeeCode, String firstName, String middleName, String lastName, String fullName,
        String pseudoName, Gender gender, LocalDate dateOfBirth, String bloodGroup, MaritalStatus maritalStatus,
        String personalEmail, String officialEmail, String mobile, String alternatePhone,
        LocalDate joiningDate, LocalDate confirmationDate, EmployeeStatus status, LocalDate exitDate, String exitReason,
        Ref branch, Ref department, Ref designation, Ref grade, Ref shift, Ref employmentType, Ref reportingManager,
        AddressDetails address, Terms terms, EmergencyContact emergency, Background background, String hrRemarks,
        AssignedUser assignedUser, Long version) {

    /** A linked record: id + display name (+ code). */
    public record Ref(Long id, String code, String name) {
    }

    /**
     * @param probationEndDate joining date + probation months (a reminder; confirmation is recorded separately)
     */
    public record Terms(WorkMode workMode, Integer probationMonths, Integer noticePeriodDays, Ref hrManager,
                        LocalDate probationEndDate) {
    }

    /**
     * The account this employee signs in with (null when none is assigned – see Setup → Users).
     *
     * @param active false when the account is deactivated
     * @param roles  names of its software roles, e.g. ["Employee", "Manager"] (managed in Setup → Users)
     */
    public record AssignedUser(Long id, String username, String displayName, boolean active, List<String> roles) {
    }
}
