package com.meetech.hrms.employee.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.meetech.hrms.auth.service.UserAccountService;
import com.meetech.hrms.common.entity.BaseEntity;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.DuplicateResourceException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.security.DataScope;
import com.meetech.hrms.common.security.DataScopeService;
import com.meetech.hrms.common.security.SecurityUtils;
import com.meetech.hrms.common.util.AppConstants;
import com.meetech.hrms.employee.dto.AddressDetails;
import com.meetech.hrms.employee.dto.AddressDto;
import com.meetech.hrms.employee.dto.Background;
import com.meetech.hrms.employee.dto.EmergencyContact;
import com.meetech.hrms.employee.dto.EmployeeCreateRequest;
import com.meetech.hrms.employee.dto.EmployeeFilter;
import com.meetech.hrms.employee.dto.EmployeeListItem;
import com.meetech.hrms.employee.dto.EmployeeOption;
import com.meetech.hrms.employee.dto.EmployeeResponse;
import com.meetech.hrms.employee.dto.EmployeeUpdateRequest;
import com.meetech.hrms.employee.dto.EmploymentTerms;
import com.meetech.hrms.employee.dto.ExitRequest;
import com.meetech.hrms.employee.dto.JobChangeRequest;
import com.meetech.hrms.employee.dto.JobDetails;
import com.meetech.hrms.employee.dto.JobHistoryResponse;
import com.meetech.hrms.employee.dto.PersonalDetails;
import com.meetech.hrms.employee.dto.RejoinRequest;
import com.meetech.hrms.employee.entity.Address;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.entity.EmployeeJobHistory;
import com.meetech.hrms.employee.entity.EmployeeStatus;
import com.meetech.hrms.employee.entity.JobAssignment;
import com.meetech.hrms.employee.entity.JobChangeType;
import com.meetech.hrms.employee.mapper.EmployeeMapper;
import com.meetech.hrms.employee.repository.EmployeeJobHistoryRepository;
import com.meetech.hrms.employee.repository.EmployeeRepository;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.service.OrganizationLookupService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The employee master: list (limited to the viewer's data scope), view, create, edits, job changes
 * recorded as history with an effective date, and exit / re-join.
 *
 * <p>An employee signs in with the user account assigned to them ("Assign User" – the account itself is
 * created in Setup → Users). Exit deactivates that account (and signs it out); re-join activates it.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    static final String VIEW = "employee.view";
    static final String EDIT = "employee.edit";
    private static final int MAX_OPTIONS = 2000;

    private final EmployeeRepository employeeRepository;
    private final EmployeeJobHistoryRepository jobHistoryRepository;
    private final OrganizationLookupService lookup;
    private final EmployeeCodeGenerator codeGenerator;
    private final UserAccountService userAccountService;
    private final DataScopeService dataScope;
    private final EmployeeMapper mapper;
    private final Clock clock;

    // ------------------------------------------------------------------ read

    /** The list, limited to the viewer's data scope. */
    public Page<EmployeeListItem> list(EmployeeFilter filter, Pageable pageable) {
        Page<Employee> page = employeeRepository.findAll(filtered(filter), pageable);
        Map<Long, Boolean> accounts =
                userAccountService.accountActiveByEmployee(page.map(Employee::getId).getContent());
        return page.map(employee -> mapper.toListItem(employee, accountStatus(accounts.get(employee.getId()))));
    }

    /** Every employee matching the filter in the viewer's scope (Excel export), by code. */
    public List<Employee> listAll(EmployeeFilter filter) {
        return employeeRepository.findAll(filtered(filter), Sort.by("employeeCode"));
    }

    /** Current (not exited) employees for the reporting-manager / HR-manager pickers. */
    public List<EmployeeOption> options() {
        return employeeRepository.findAll(EmployeeSpecifications.matching(EmployeeFilter.current()),
                        Sort.by("firstName", "lastName"))
                .stream().limit(MAX_OPTIONS).map(mapper::toOption).toList();
    }

    public EmployeeResponse get(Long id) {
        dataScope.checkAccess(VIEW, id);
        return toResponse(find(id));
    }

    public List<JobHistoryResponse> jobHistory(Long id) {
        dataScope.checkAccess(VIEW, id);
        return jobHistoryRepository.findByEmployeeIdOrderByEffectiveFromDescIdDesc(id).stream()
                .map(mapper::toJobHistory).toList();
    }

    // ------------------------------------------------------------------ create

    @Transactional
    public EmployeeResponse create(EmployeeCreateRequest request) {
        JobDetails job = request.job();
        if (job.status() != EmployeeStatus.ACTIVE && job.status() != EmployeeStatus.PROBATION) {
            throw invalid("job.status", "A new employee starts as Active or Probation.");
        }
        Employee employee = new Employee();
        employee.setEmployeeCode(resolveCode(request.employeeCode()));
        applyPersonal(employee, request.personal(), request.joiningDate(), request.confirmationDate());
        applyJob(employee, job, null, null);
        applySections(employee, request.address(), request.terms(), request.emergency(), request.background());

        Employee saved = employeeRepository.save(employee);
        EmployeeJobHistory joining = newHistory(saved, request.joiningDate(), JobChangeType.JOINING, "Joined");
        joining.copyJobFrom(saved);
        jobHistoryRepository.save(joining);

        userAccountService.assignToEmployee(saved.getId(), request.assignedUsername());
        log.info("Employee created: id={}, code={}", saved.getId(), saved.getEmployeeCode());
        return toResponse(saved);
    }

    // ------------------------------------------------------------------ edit (everything but the job)

    /** Saves the record; sections sent as null stay as they are (a page tab saves only its part). */
    @Transactional
    public EmployeeResponse update(Long id, EmployeeUpdateRequest request) {
        dataScope.checkAccess(EDIT, id);
        Employee employee = find(id);
        checkVersion(employee, request.version());
        LocalDate oldJoining = employee.getJoiningDate();
        applyPersonal(employee, request.personal(), request.joiningDate(), request.confirmationDate());
        if (!request.joiningDate().equals(oldJoining)) {
            moveJoiningDate(employee, request.joiningDate());
        }
        applySections(employee, request.address(), request.terms(), request.emergency(), request.background());
        if (request.hrRemarks() != null) {
            employee.setHrRemarks(blankToNull(request.hrRemarks()));
        }
        employeeRepository.saveAndFlush(employee);

        userAccountService.assignToEmployee(id, request.assignedUsername());
        log.info("Employee updated: id={}", id);
        return toResponse(employee);
    }

    // ------------------------------------------------------------------ job changes

    /**
     * Records a promotion, transfer, manager change… effective today or earlier, never before the last
     * recorded change. The employee's current job becomes the new snapshot.
     */
    @Transactional
    public EmployeeResponse changeJob(Long id, JobChangeRequest request) {
        dataScope.checkAccess(EDIT, id);
        Employee employee = find(id);
        checkVersion(employee, request.version());
        if (request.changeType() == JobChangeType.JOINING) {
            throw invalid("changeType", "Joining is recorded when the employee is created.");
        }
        checkEffectiveDate(id, request.effectiveFrom(), "effectiveFrom");

        EmployeeJobHistory change = newHistory(employee, request.effectiveFrom(), request.changeType(),
                blankToNull(request.reason()));
        applyJob(change, request.job(), employee, employee.getId());
        if (sameJob(change, employee)) {
            throw invalid("job", "Nothing changed – pick the new values first.");
        }
        boolean wasExited = employee.getStatus() == EmployeeStatus.EXITED;
        applyExit(employee, change.getStatus(), request.exitDate(), blankToNull(request.reason()));

        employee.copyJobFrom(change);
        jobHistoryRepository.save(change);
        employeeRepository.saveAndFlush(employee);
        syncAccount(id, wasExited, employee.getStatus());
        log.info("Job change recorded: employeeId={}, type={}, effectiveFrom={}", id, request.changeType(),
                request.effectiveFrom());
        return toResponse(employee);
    }

    /**
     * The employee leaves: status Exited from the last working day (today or earlier), the reason is kept,
     * and the assigned account is deactivated and signed out. Refused while people still report to them.
     */
    @Transactional
    public EmployeeResponse exit(Long id, ExitRequest request) {
        dataScope.checkAccess(EDIT, id);
        Employee employee = find(id);
        checkVersion(employee, request.version());
        if (employee.getStatus() == EmployeeStatus.EXITED) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, employee.fullName() + " has already left.");
        }
        checkEffectiveDate(id, request.exitDate(), "exitDate");
        String reason = request.exitReason().trim();

        EmployeeJobHistory change =
                newHistory(employee, request.exitDate(), JobChangeType.STATUS_CHANGE, "Exit: " + reason);
        change.copyJobFrom(employee);
        change.setStatus(EmployeeStatus.EXITED);
        applyExit(employee, EmployeeStatus.EXITED, request.exitDate(), reason);
        employee.setStatus(EmployeeStatus.EXITED);
        jobHistoryRepository.save(change);
        employeeRepository.saveAndFlush(employee);
        userAccountService.deactivateForExit(id);
        log.info("Employee exited: id={}, exitDate={}", id, request.exitDate());
        return toResponse(employee);
    }

    /**
     * An exited employee comes back (Active or Probation) from {@code rejoinDate}: after the last working
     * day, today or earlier. The exit stays in the job history; the assigned account is activated again.
     */
    @Transactional
    public EmployeeResponse rejoin(Long id, RejoinRequest request) {
        dataScope.checkAccess(EDIT, id);
        Employee employee = find(id);
        checkVersion(employee, request.version());
        if (employee.getStatus() != EmployeeStatus.EXITED) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, employee.fullName() + " hasn't left.");
        }
        if (request.status() != EmployeeStatus.ACTIVE && request.status() != EmployeeStatus.PROBATION) {
            throw invalid("status", "Re-join as Active or Probation.");
        }
        if (employee.getExitDate() != null && !request.rejoinDate().isAfter(employee.getExitDate())) {
            throw invalid("rejoinDate", "Must be after the last working day (" + employee.getExitDate() + ").");
        }
        checkEffectiveDate(id, request.rejoinDate(), "rejoinDate");

        String reason = blankToNull(request.reason());
        EmployeeJobHistory change = newHistory(employee, request.rejoinDate(), JobChangeType.STATUS_CHANGE,
                reason == null ? "Re-joined" : "Re-joined: " + reason);
        change.copyJobFrom(employee);
        change.setStatus(request.status());
        employee.setStatus(request.status());
        employee.setExitDate(null);
        employee.setExitReason(null);
        jobHistoryRepository.save(change);
        employeeRepository.saveAndFlush(employee);
        userAccountService.reactivateForRejoin(id);
        log.info("Employee re-joined: id={}, rejoinDate={}", id, request.rejoinDate());
        return toResponse(employee);
    }

    // ------------------------------------------------------------------ rules

    private String resolveCode(String requested) {
        if (requested == null || requested.isBlank()) {
            return codeGenerator.next();
        }
        String code = requested.trim().toUpperCase(Locale.ROOT);
        if (employeeRepository.existsByEmployeeCode(code)) {
            throw new DuplicateResourceException("Employee code " + code + " is already used.");
        }
        return code;
    }

    private void applyPersonal(Employee employee, PersonalDetails personal, LocalDate joiningDate,
                               LocalDate confirmationDate) {
        if (!personal.dateOfBirth().isBefore(joiningDate)) {
            throw invalid("personal.dateOfBirth", "Date of birth must be before the joining date.");
        }
        if (confirmationDate != null && confirmationDate.isBefore(joiningDate)) {
            throw invalid("confirmationDate", "Confirmation can't be before joining.");
        }
        String officialEmail = normalizeEmail(personal.officialEmail());
        if (officialEmail != null && employeeRepository.existsOfficialEmail(officialEmail, employee.getId())) {
            throw invalid("personal.officialEmail", "Another employee already has this official email.");
        }
        employee.setFirstName(personal.firstName().trim());
        employee.setMiddleName(blankToNull(personal.middleName()));
        employee.setLastName(personal.lastName().trim());
        employee.setPseudoName(blankToNull(personal.pseudoName()));
        employee.setGender(personal.gender());
        employee.setDateOfBirth(personal.dateOfBirth());
        employee.setBloodGroup(blankToNull(personal.bloodGroup()));
        employee.setMaritalStatus(personal.maritalStatus());
        employee.setPersonalEmail(normalizeEmail(personal.personalEmail()));
        employee.setOfficialEmail(officialEmail);
        employee.setMobile(blankToNull(personal.mobile()));
        employee.setAlternatePhone(blankToNull(personal.alternatePhone()));
        employee.setJoiningDate(joiningDate);
        employee.setConfirmationDate(confirmationDate);
    }

    /** Address, terms, emergency contact and background – each only when sent. */
    private void applySections(Employee employee, AddressDetails address, EmploymentTerms terms,
                               EmergencyContact emergency, Background background) {
        if (address != null) {
            employee.setCurrentAddress(toAddress(address.current(), "address.current"));
            employee.setPermanentSameAsCurrent(address.permanentSameAsCurrent());
            employee.setPermanentAddress(address.permanentSameAsCurrent()
                    ? employee.getCurrentAddress().copy()
                    : toAddress(address.permanent(), "address.permanent"));
        }
        if (terms != null) {
            employee.setWorkMode(terms.workMode());
            employee.setProbationMonths(terms.probationMonths() == null ? null : terms.probationMonths().shortValue());
            employee.setNoticePeriodDays(
                    terms.noticePeriodDays() == null ? null : terms.noticePeriodDays().shortValue());
            employee.setHrManager(hrManager(terms.hrManagerId(), employee.getId()));
        }
        if (emergency != null) {
            employee.setEmergencyContactName(blankToNull(emergency.name()));
            employee.setEmergencyContactRelation(blankToNull(emergency.relation()));
            employee.setEmergencyContactPhone(blankToNull(emergency.phone()));
        }
        if (background != null) {
            if (background.licenseIssueDate() != null && background.licenseExpiryDate() != null
                    && background.licenseExpiryDate().isBefore(background.licenseIssueDate())) {
                throw invalid("background.licenseExpiryDate", "Expiry can't be before the issue date.");
            }
            employee.setQualification(blankToNull(background.qualification()));
            employee.setExperienceYears(background.experienceYears());
            employee.setPersonalBio(blankToNull(background.personalBio()));
            employee.setSkills(joinTags(background.skills(), 1000, "background.skills"));
            employee.setLanguagesSpoken(joinTags(background.languages(), 500, "background.languages"));
            employee.setLicenseNumber(blankToNull(background.licenseNumber()));
            employee.setLicenseIssueDate(background.licenseIssueDate());
            employee.setLicenseExpiryDate(background.licenseExpiryDate());
        }
    }

    /** In India the state must be a known state and the PIN 6 digits; abroad both are free text. */
    static Address toAddress(AddressDto dto, String field) {
        if (dto == null) {
            return Address.empty();
        }
        String country = blankToNull(dto.country()) == null ? Address.INDIA : dto.country().trim();
        String state = blankToNull(dto.state());
        String postalCode = blankToNull(dto.postalCode());
        if (Address.INDIA.equalsIgnoreCase(country)) {
            country = Address.INDIA;
            if (state != null) {
                state = state.toUpperCase(Locale.ROOT);
                try {
                    IndianState.valueOf(state);
                } catch (IllegalArgumentException ex) {
                    throw invalid(field + ".state", "Choose a state from the list.");
                }
            }
            if (postalCode != null && !postalCode.matches("^[1-9][0-9]{5}$")) {
                throw invalid(field + ".postalCode", "An Indian PIN code has 6 digits.");
            }
        }
        return new Address(blankToNull(dto.line1()), blankToNull(dto.line2()), blankToNull(dto.line3()),
                blankToNull(dto.city()), state, country, postalCode);
    }

    /**
     * Sets the job fields on {@code target} (employee or history row), checking masters are active
     * (a master the employee already has may stay) and the manager is valid.
     */
    private void applyJob(JobAssignment target, JobDetails job, JobAssignment current, Long employeeId) {
        target.setBranch(lookup.branch(job.branchId(), current == null ? null : current.getBranch(), "job.branchId"));
        target.setDepartment(lookup.department(job.departmentId(), current == null ? null : current.getDepartment(),
                "job.departmentId"));
        target.setDesignation(lookup.designation(job.designationId(), current == null ? null : current.getDesignation(),
                "job.designationId"));
        target.setGrade(lookup.grade(job.gradeId(), current == null ? null : current.getGrade(), "job.gradeId"));
        target.setShift(lookup.shift(job.shiftId(), current == null ? null : current.getShift(), "job.shiftId"));
        target.setEmploymentType(lookup.employmentType(job.employmentTypeId(),
                current == null ? null : current.getEmploymentType(), "job.employmentTypeId"));
        target.setReportingManager(manager(job.reportingManagerId(), employeeId));
        target.setStatus(job.status());
    }

    private Employee manager(Long managerId, Long employeeId) {
        if (managerId == null) {
            return null;
        }
        if (managerId.equals(employeeId)) {
            throw invalid("job.reportingManagerId", "An employee can't report to themselves.");
        }
        Employee manager = employeeRepository.findById(managerId)
                .orElseThrow(() -> invalid("job.reportingManagerId", "Reporting manager not found."));
        if (manager.getStatus() == EmployeeStatus.EXITED) {
            throw invalid("job.reportingManagerId", "The reporting manager has left the company.");
        }
        if (employeeId != null && employeeRepository.reportsTo(managerId, employeeId)) {
            throw invalid("job.reportingManagerId",
                    manager.fullName() + " reports to this employee – that would make a loop.");
        }
        return manager;
    }

    private Employee hrManager(Long hrManagerId, Long employeeId) {
        if (hrManagerId == null) {
            return null;
        }
        if (hrManagerId.equals(employeeId)) {
            throw invalid("terms.hrManagerId", "An employee can't be their own HR manager.");
        }
        Employee hr = employeeRepository.findById(hrManagerId)
                .orElseThrow(() -> invalid("terms.hrManagerId", "HR manager not found."));
        if (hr.getStatus() == EmployeeStatus.EXITED) {
            throw invalid("terms.hrManagerId", "The HR manager has left the company.");
        }
        return hr;
    }

    private void applyExit(Employee employee, EmployeeStatus newStatus, LocalDate exitDate, String reason) {
        if (newStatus == EmployeeStatus.EXITED) {
            if (exitDate == null) {
                throw invalid("exitDate", "Enter the last working day.");
            }
            if (exitDate.isBefore(employee.getJoiningDate())) {
                throw invalid("exitDate", "The last working day can't be before joining.");
            }
            long reports = employeeRepository.countActiveReports(employee.getId());
            if (reports > 0) {
                throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                        reports + (reports == 1 ? " person reports" : " people report") + " to " + employee.fullName()
                                + ". Give them a new reporting manager first.");
            }
            employee.setExitDate(exitDate);
            employee.setExitReason(reason);
        } else {
            employee.setExitDate(null);
            employee.setExitReason(null);
        }
    }

    /** Exit switches the account off; coming back from Exited (by a job change) switches it on again. */
    private void syncAccount(Long employeeId, boolean wasExited, EmployeeStatus now) {
        if (now == EmployeeStatus.EXITED && !wasExited) {
            userAccountService.deactivateForExit(employeeId);
        } else if (wasExited && now != EmployeeStatus.EXITED) {
            userAccountService.reactivateForRejoin(employeeId);
        }
    }

    /** Job-history dates: today or earlier (IST), and never before the last recorded change. */
    private void checkEffectiveDate(Long employeeId, LocalDate date, String field) {
        LocalDate today = LocalDate.now(clock.withZone(AppConstants.IST));
        if (date.isAfter(today)) {
            throw invalid(field, "Use today or an earlier date.");
        }
        EmployeeJobHistory latest = jobHistoryRepository.findFirstByEmployeeIdOrderByEffectiveFromDescIdDesc(employeeId)
                .orElseThrow(() -> new IllegalStateException("Employee without job history: " + employeeId));
        if (date.isBefore(latest.getEffectiveFrom())) {
            throw invalid(field, "Must be on or after the last job change (" + latest.getEffectiveFrom() + ").");
        }
    }

    /** The joining date may move only while no other job change exists (the JOINING row moves with it). */
    private void moveJoiningDate(Employee employee, LocalDate newJoining) {
        List<EmployeeJobHistory> history =
                jobHistoryRepository.findByEmployeeIdOrderByEffectiveFromDescIdDesc(employee.getId());
        if (history.size() > 1) {
            throw invalid("joiningDate", "The joining date can't change after job changes were recorded.");
        }
        history.forEach(row -> row.setEffectiveFrom(newJoining));
    }

    private static boolean sameJob(JobAssignment a, JobAssignment b) {
        return Objects.equals(idOf(a.getBranch()), idOf(b.getBranch()))
                && Objects.equals(idOf(a.getDepartment()), idOf(b.getDepartment()))
                && Objects.equals(idOf(a.getDesignation()), idOf(b.getDesignation()))
                && Objects.equals(idOf(a.getGrade()), idOf(b.getGrade()))
                && Objects.equals(idOf(a.getShift()), idOf(b.getShift()))
                && Objects.equals(idOf(a.getEmploymentType()), idOf(b.getEmploymentType()))
                && Objects.equals(idOf(a.getReportingManager()), idOf(b.getReportingManager()))
                && a.getStatus() == b.getStatus();
    }

    private static Long idOf(BaseEntity entity) {
        return entity == null ? -1L : entity.getId();
    }

    // ------------------------------------------------------------------ helpers

    private Specification<Employee> filtered(EmployeeFilter filter) {
        return EmployeeSpecifications.matching(filter).and(scopeRestriction(VIEW));
    }

    /** Limits a list to the viewer's data scope for {@code permission}. */
    private Specification<Employee> scopeRestriction(String permission) {
        DataScope scope = dataScope.scopeFor(permission);
        if (scope == DataScope.ALL) {
            return (root, query, cb) -> cb.conjunction();
        }
        Long me = SecurityUtils.currentUser().map(CurrentUser::employeeId).orElse(null);
        if (me == null) {
            return EmployeeSpecifications.none();
        }
        Employee viewer = find(me);
        return switch (scope) {
            case SELF -> EmployeeSpecifications.idIn(List.of(me));
            case TEAM -> {
                List<Long> ids = new ArrayList<>(employeeRepository.findTeamIds(me));
                ids.add(me);
                yield EmployeeSpecifications.idIn(ids);
            }
            case DEPARTMENT -> EmployeeSpecifications.departmentIn(
                    employeeRepository.findDepartmentSubtreeIds(viewer.getDepartment().getId()));
            case BRANCH -> EmployeeSpecifications.branchIs(viewer.getBranch().getId());
            case ALL -> (root, query, cb) -> cb.conjunction();
        };
    }

    private EmployeeResponse toResponse(Employee employee) {
        EmployeeResponse.AssignedUser assignedUser = userAccountService.assignedUserOf(employee.getId())
                .map(user -> new EmployeeResponse.AssignedUser(user.id(), user.username(), user.displayName(),
                        user.active(), user.roles()))
                .orElse(null);
        return mapper.toResponse(employee, assignedUser, dataScope.canAccess(EDIT, employee.getId()));
    }

    private static String accountStatus(Boolean active) {
        if (active == null) {
            return EmployeeListItem.NO_ACCOUNT;
        }
        return active ? "ACTIVE" : "INACTIVE";
    }

    private Employee find(Long id) {
        return employeeRepository.findWithJobById(id).orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    private static EmployeeJobHistory newHistory(Employee employee, LocalDate effectiveFrom, JobChangeType type,
                                                 String reason) {
        EmployeeJobHistory history = new EmployeeJobHistory();
        history.setEmployee(employee);
        history.setEffectiveFrom(effectiveFrom);
        history.setChangeType(type);
        history.setReason(reason);
        return history;
    }

    private static void checkVersion(Employee employee, Long version) {
        if (!Objects.equals(employee.getVersion(), version)) {
            throw new ObjectOptimisticLockingFailureException(Employee.class, employee.getId());
        }
    }

    /** ["Java", " java ", "SQL"] → "Java, SQL" (trimmed, duplicates ignoring case removed). */
    static String joinTags(Collection<String> tags, int maxLength, String field) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> kept = new ArrayList<>();
        for (String tag : tags) {
            String clean = tag == null ? "" : tag.trim().replace(",", " ");
            if (!clean.isEmpty() && seen.add(clean.toLowerCase(Locale.ROOT))) {
                kept.add(clean);
            }
        }
        String joined = String.join(", ", kept);
        if (joined.length() > maxLength) {
            throw invalid(field, "Too many entries – keep it under " + maxLength + " characters.");
        }
        return joined.isEmpty() ? null : joined;
    }

    private static String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }
}
