package com.meetech.hrms.organization.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import com.meetech.hrms.organization.entity.MasterData;

import org.springframework.data.jpa.domain.Specification;

/** Search + active filter for the master lists, with optional fetch joins (no N+1). */
final class MasterDataSpecifications {

    private MasterDataSpecifications() {
    }

    static <E extends MasterData> Specification<E> matching(String search, Boolean active, String... fetches) {
        return (root, query, cb) -> {
            boolean isCountQuery = query != null
                    && (Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType()));
            if (!isCountQuery) {
                for (String fetch : fetches) {
                    root.fetch(fetch, JoinType.LEFT);
                }
            }
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern, '\\'),
                        cb.like(cb.lower(root.get("name")), pattern, '\\')));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** Typed text is data, not a pattern: % and _ match themselves. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
