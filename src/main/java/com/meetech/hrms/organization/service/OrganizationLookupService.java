package com.meetech.hrms.organization.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.entity.Designation;
import com.meetech.hrms.organization.entity.EmploymentType;
import com.meetech.hrms.organization.entity.Grade;
import com.meetech.hrms.organization.entity.MasterData;
import com.meetech.hrms.organization.entity.Shift;
import com.meetech.hrms.organization.repository.BranchRepository;
import com.meetech.hrms.organization.repository.DepartmentRepository;
import com.meetech.hrms.organization.repository.DesignationRepository;
import com.meetech.hrms.organization.repository.EmploymentTypeRepository;
import com.meetech.hrms.organization.repository.GradeRepository;
import com.meetech.hrms.organization.repository.MasterDataRepository;
import com.meetech.hrms.organization.repository.ShiftRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How other modules (employees, later attendance/leave) pick organization masters: by id from a
 * form, or by code from an Excel import. New selections must be ACTIVE; a record keeps an inactive
 * master it already had (pass it as {@code current}).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationLookupService {

    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final GradeRepository gradeRepository;
    private final ShiftRepository shiftRepository;
    private final EmploymentTypeRepository employmentTypeRepository;

    public Branch branch(Long id, Branch current, String field) {
        return require(branchRepository, id, current, field, "branch");
    }

    public Department department(Long id, Department current, String field) {
        return require(departmentRepository, id, current, field, "department");
    }

    public Designation designation(Long id, Designation current, String field) {
        return require(designationRepository, id, current, field, "designation");
    }

    public Grade grade(Long id, Grade current, String field) {
        return id == null ? null : require(gradeRepository, id, current, field, "grade");
    }

    public Shift shift(Long id, Shift current, String field) {
        return id == null ? null : require(shiftRepository, id, current, field, "shift");
    }

    public EmploymentType employmentType(Long id, EmploymentType current, String field) {
        return require(employmentTypeRepository, id, current, field, "employment type");
    }

    /** For Excel imports: active master by its code (case-insensitive). */
    public Optional<Branch> activeBranchByCode(String code) {
        return byCode(branchRepository, code);
    }

    public Optional<Department> activeDepartmentByCode(String code) {
        return byCode(departmentRepository, code);
    }

    public Optional<Designation> activeDesignationByCode(String code) {
        return byCode(designationRepository, code);
    }

    public Optional<Grade> activeGradeByCode(String code) {
        return byCode(gradeRepository, code);
    }

    public Optional<Shift> activeShiftByCode(String code) {
        return byCode(shiftRepository, code);
    }

    public Optional<EmploymentType> activeEmploymentTypeByCode(String code) {
        return byCode(employmentTypeRepository, code);
    }

    /** The six code + name masters an employee's job is made of (Excel template lists, import). */
    public enum MasterKind {
        BRANCH, DEPARTMENT, DESIGNATION, GRADE, SHIFT, EMPLOYMENT_TYPE
    }

    /** Active masters of one kind, by name. */
    public List<MasterData> activeList(MasterKind kind) {
        return repositoryOf(kind).findAll().stream()
                .filter(MasterData::isActive)
                .map(MasterData.class::cast)
                .sorted(Comparator.comparing(MasterData::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Active master of one kind by its code (case-insensitive). */
    public Optional<MasterData> activeByCode(MasterKind kind, String code) {
        return byCode(repositoryOf(kind), code).map(MasterData.class::cast);
    }

    private MasterDataRepository<? extends MasterData> repositoryOf(MasterKind kind) {
        return switch (kind) {
            case BRANCH -> branchRepository;
            case DEPARTMENT -> departmentRepository;
            case DESIGNATION -> designationRepository;
            case GRADE -> gradeRepository;
            case SHIFT -> shiftRepository;
            case EMPLOYMENT_TYPE -> employmentTypeRepository;
        };
    }

    private static <E extends MasterData> E require(MasterDataRepository<E> repository, Long id, E current,
                                                    String field, String label) {
        if (id == null) {
            throw invalid(field, "Choose a " + label + ".");
        }
        E entity = repository.findById(id).orElseThrow(() -> invalid(field, capitalize(label) + " not found."));
        boolean keepsCurrent = current != null && current.getId().equals(id);
        if (!entity.isActive() && !keepsCurrent) {
            throw invalid(field, "Choose an active " + label + ".");
        }
        return entity;
    }

    private static <E extends MasterData> Optional<E> byCode(MasterDataRepository<E> repository, String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return repository.findByCode(code.trim().toUpperCase(Locale.ROOT)).filter(MasterData::isActive);
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
