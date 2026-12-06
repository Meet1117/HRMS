package com.meetech.hrms.employee.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import org.hibernate.annotations.SQLRestriction;

/**
 * An employee's HR record. The job fields (inherited) always equal the latest job-history row –
 * they change only through a recorded job change, never by a plain edit.
 */
@Getter
@Setter
@Entity
@Table(name = "employees")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Employee extends JobAssignment {

    @ToString.Include
    @Column(name = "employee_code", nullable = false, length = 20)
    private String employeeCode;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 20)
    private Gender gender;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "blood_group", length = 5)
    private String bloodGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status", length = 20)
    private MaritalStatus maritalStatus;

    @Column(name = "personal_email", length = 150)
    private String personalEmail;

    @Column(name = "official_email", length = 150)
    private String officialEmail;

    @Column(name = "mobile", length = 15)
    private String mobile;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(name = "confirmation_date")
    private LocalDate confirmationDate;

    @Column(name = "exit_date")
    private LocalDate exitDate;

    @Column(name = "exit_reason", length = 500)
    private String exitReason;

    /** Preferred name, e.g. "Raj" for Rajesh – shown next to the real name. */
    @Column(name = "pseudo_name", length = 100)
    private String pseudoName;

    @Column(name = "alternate_phone", length = 15)
    private String alternatePhone;

    @Embedded
    @AttributeOverride(name = "line1", column = @Column(name = "current_address_line1", length = 200))
    @AttributeOverride(name = "line2", column = @Column(name = "current_address_line2", length = 200))
    @AttributeOverride(name = "line3", column = @Column(name = "current_address_line3", length = 200))
    @AttributeOverride(name = "city", column = @Column(name = "current_city", length = 100))
    @AttributeOverride(name = "state", column = @Column(name = "current_state", length = 60))
    @AttributeOverride(name = "country", column = @Column(name = "current_country", length = 60, nullable = false))
    @AttributeOverride(name = "postalCode", column = @Column(name = "current_postal_code", length = 10))
    private Address currentAddress = Address.empty();

    @Column(name = "permanent_same_as_current", nullable = false)
    private boolean permanentSameAsCurrent = true;

    @Embedded
    @AttributeOverride(name = "line1", column = @Column(name = "permanent_address_line1", length = 200))
    @AttributeOverride(name = "line2", column = @Column(name = "permanent_address_line2", length = 200))
    @AttributeOverride(name = "line3", column = @Column(name = "permanent_address_line3", length = 200))
    @AttributeOverride(name = "city", column = @Column(name = "permanent_city", length = 100))
    @AttributeOverride(name = "state", column = @Column(name = "permanent_state", length = 60))
    @AttributeOverride(name = "country", column = @Column(name = "permanent_country", length = 60, nullable = false))
    @AttributeOverride(name = "postalCode", column = @Column(name = "permanent_postal_code", length = 10))
    private Address permanentAddress = Address.empty();

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", length = 10)
    private WorkMode workMode;

    @Column(name = "probation_months")
    private Short probationMonths;

    @Column(name = "notice_period_days")
    private Short noticePeriodDays;

    /** The HR person who looks after this employee (not the approval line – that is the reporting manager). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hr_manager_id")
    private Employee hrManager;

    @Column(name = "emergency_contact_name", length = 150)
    private String emergencyContactName;

    @Column(name = "emergency_contact_relation", length = 50)
    private String emergencyContactRelation;

    @Column(name = "emergency_contact_phone", length = 15)
    private String emergencyContactPhone;

    @Column(name = "qualification", length = 150)
    private String qualification;

    /** Work experience before joining, in years (e.g. 3.5). */
    @Column(name = "experience_years", precision = 4, scale = 1)
    private BigDecimal experienceYears;

    @Column(name = "personal_bio", length = 2000)
    private String personalBio;

    /** Comma-separated tags. */
    @Column(name = "skills", length = 1000)
    private String skills;

    /** Comma-separated tags. */
    @Column(name = "languages_spoken", length = 500)
    private String languagesSpoken;

    @Column(name = "license_number", length = 50)
    private String licenseNumber;

    @Column(name = "license_issue_date")
    private LocalDate licenseIssueDate;

    @Column(name = "license_expiry_date")
    private LocalDate licenseExpiryDate;

    /** Internal HR notes – never shown to the employee. */
    @Column(name = "hr_remarks", length = 2000)
    private String hrRemarks;

    /** "Rahul Sharma" (first + last). */
    public String fullName() {
        return firstName + " " + lastName;
    }

    /** The address used as permanent: the current one while "same as current" is ticked. */
    public Address effectivePermanentAddress() {
        return permanentSameAsCurrent ? currentAddress : permanentAddress;
    }
}
