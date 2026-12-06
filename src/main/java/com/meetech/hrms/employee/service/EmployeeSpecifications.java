package com.meetech.hrms.employee.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import com.meetech.hrms.employee.dto.EmployeeFilter;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.entity.EmployeeStatus;

import org.springframework.data.jpa.domain.Specification;

/** Filters for the employee list. Scope restrictions are added separately ({@link #idIn} etc.). */
final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    /** The list filter (see {@link EmployeeFilter}), with the list's associations fetched (no N+1). */
    static Specification<Employee> matching(EmployeeFilter filter) {
        return (root, query, cb) -> {
            boolean isCountQuery = query != null
                    && (Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType()));
            if (!isCountQuery) {
                root.fetch("branch", JoinType.LEFT);
                root.fetch("department", JoinType.LEFT);
                root.fetch("designation", JoinType.LEFT);
                root.fetch("employmentType", JoinType.LEFT);
                root.fetch("reportingManager", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + escapeLike(filter.search().trim().toLowerCase(Locale.ROOT)) + "%";
                Expression<String> fullName = cb.concat(cb.concat(root.get("firstName"), " "), root.get("lastName"));
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("employeeCode")), pattern, '\\'),
                        cb.like(cb.lower(fullName), pattern, '\\'),
                        cb.like(cb.lower(root.get("pseudoName")), pattern, '\\'),
                        cb.like(cb.lower(root.get("officialEmail")), pattern, '\\'),
                        cb.like(cb.lower(root.get("personalEmail")), pattern, '\\'),
                        cb.like(root.get("mobile"), pattern, '\\')));
            }
            if (EmployeeFilter.CURRENT.equals(filter.status())) {
                predicates.add(cb.notEqual(root.get("status"), EmployeeStatus.EXITED));
            } else if (filter.status() != null && !filter.status().isBlank()) {
                predicates.add(cb.equal(root.get("status"), EmployeeStatus.valueOf(filter.status())));
            }
            addEqual(predicates, cb, root.get("branch").get("id"), filter.branchId());
            addEqual(predicates, cb, root.get("department").get("id"), filter.departmentId());
            addEqual(predicates, cb, root.get("designation").get("id"), filter.designationId());
            addEqual(predicates, cb, root.get("employmentType").get("id"), filter.employmentTypeId());
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addEqual(List<Predicate> predicates, CriteriaBuilder cb, Expression<?> path, Long value) {
        if (value != null) {
            predicates.add(cb.equal(path, value));
        }
    }

    static Specification<Employee> idIn(Collection<Long> ids) {
        return (root, query, cb) -> ids.isEmpty() ? cb.disjunction() : root.get("id").in(ids);
    }

    static Specification<Employee> departmentIn(Collection<Long> departmentIds) {
        return (root, query, cb) -> departmentIds.isEmpty() ? cb.disjunction()
                : root.get("department").get("id").in(departmentIds);
    }

    static Specification<Employee> branchIs(Long branchId) {
        return (root, query, cb) -> cb.equal(root.get("branch").get("id"), branchId);
    }

    static Specification<Employee> none() {
        return (root, query, cb) -> cb.disjunction();
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
