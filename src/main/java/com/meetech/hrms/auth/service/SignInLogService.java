package com.meetech.hrms.auth.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.meetech.hrms.auth.dto.SignInLogResponse;
import com.meetech.hrms.auth.entity.SignInLog;
import com.meetech.hrms.auth.entity.SignInOutcome;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.mapper.AccessMapper;
import com.meetech.hrms.auth.repository.SignInLogRepository;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Setup → User Logs: records every sign-in attempt and lists them. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SignInLogService {

    private final SignInLogRepository repository;
    private final AccessMapper accessMapper;

    /**
     * Records one attempt in the caller's transaction (sign-in commits refused attempts too).
     *
     * @param user  the matched account, or null when none matched {@code typed}
     * @param typed the username/email as typed – kept only for unknown accounts
     */
    @Transactional
    public void record(User user, String typed, SignInOutcome outcome, String ipAddress, String userAgent) {
        repository.save(new SignInLog(user, user == null ? normalize(typed) : null, outcome, ipAddress, userAgent));
    }

    /**
     * @param search  part of the username or name
     * @param outcome only this result (null = all)
     * @param userId  only this account (null = all)
     */
    public Page<SignInLogResponse> list(String search, SignInOutcome outcome, Long userId, Pageable pageable) {
        // Attempts in the same instant keep their real order: newest id last in, first out
        Pageable stable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                pageable.getSort().and(Sort.by(Sort.Direction.DESC, "id")));
        return repository.findAll(matching(search, outcome, userId), stable).map(accessMapper::toSignInLog);
    }

    static Specification<SignInLog> matching(String search, SignInOutcome outcome, Long userId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("username")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("displayName")), pattern, '\\')));
            }
            if (outcome != null) {
                predicates.add(cb.equal(root.get("outcome"), outcome));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String normalize(String typed) {
        return typed == null ? null : typed.trim().toLowerCase(Locale.ROOT);
    }
}
