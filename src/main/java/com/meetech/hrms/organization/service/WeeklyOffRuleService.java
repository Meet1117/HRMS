package com.meetech.hrms.organization.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.meetech.hrms.common.exception.DuplicateResourceException;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.organization.dto.WeeklyOffRuleRequest;
import com.meetech.hrms.organization.dto.WeeklyOffRuleResponse;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Shift;
import com.meetech.hrms.organization.entity.WeeklyOffRule;
import com.meetech.hrms.organization.repository.BranchRepository;
import com.meetech.hrms.organization.repository.ShiftRepository;
import com.meetech.hrms.organization.repository.WeeklyOffRuleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Weekly-off rules per branch / shift, and the "is this date a weekly off?" question for later modules. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WeeklyOffRuleService {

    private static final String[] ORDINALS = {"", "1st", "2nd", "3rd", "4th", "5th"};

    private final WeeklyOffRuleRepository ruleRepository;
    private final BranchRepository branchRepository;
    private final ShiftRepository shiftRepository;

    public Page<WeeklyOffRuleResponse> list(Long branchId, Boolean active, Pageable pageable) {
        return ruleRepository.search(branchId, active, pageable).map(WeeklyOffRuleService::toResponse);
    }

    public WeeklyOffRuleResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public WeeklyOffRuleResponse create(WeeklyOffRuleRequest request) {
        WeeklyOffRule rule = new WeeklyOffRule();
        apply(rule, request);
        WeeklyOffRule saved = ruleRepository.saveAndFlush(rule);
        log.info("Weekly-off rule created: id={}", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public WeeklyOffRuleResponse update(Long id, WeeklyOffRuleRequest request) {
        WeeklyOffRule rule = find(id);
        if (request.version() == null || !Objects.equals(rule.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(WeeklyOffRule.class, id);
        }
        apply(rule, request);
        log.info("Weekly-off rule updated: id={}", id);
        return toResponse(ruleRepository.saveAndFlush(rule));
    }

    @Transactional
    public WeeklyOffRuleResponse setActive(Long id, boolean active) {
        WeeklyOffRule rule = find(id);
        if (active) {
            checkNoDuplicate(rule.getBranch().getId(), rule.getShift() == null ? null : rule.getShift().getId(),
                    rule.getDayOfWeek(), id);
        }
        rule.setActive(active);
        log.info("Weekly-off rule {}: id={}", active ? "activated" : "deactivated", id);
        return toResponse(ruleRepository.saveAndFlush(rule));
    }

    /**
     * Is {@code date} a weekly off for an employee of {@code branchId} on {@code shiftId}?
     * For night shifts pass the shift's start date (= attendance date).
     */
    public boolean isWeeklyOff(Long branchId, Long shiftId, LocalDate date) {
        List<WeeklyOffCalendar.Rule> rules = ruleRepository.findActiveByBranchId(branchId).stream()
                .map(rule -> new WeeklyOffCalendar.Rule(
                        rule.getShift() == null ? null : rule.getShift().getId(),
                        rule.getDayOfWeek(), rule.getWeekNumberList()))
                .toList();
        return WeeklyOffCalendar.isWeeklyOff(rules, shiftId, date);
    }

    private void apply(WeeklyOffRule rule, WeeklyOffRuleRequest request) {
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> invalid("branchId", "Branch not found"));
        Shift shift = null;
        if (request.shiftId() != null) {
            shift = shiftRepository.findById(request.shiftId()).orElseThrow(() -> invalid("shiftId", "Shift not found"));
            if (shift.getBranch() != null && !shift.getBranch().getId().equals(branch.getId())) {
                throw invalid("shiftId", "This shift belongs to another branch.");
            }
        }
        checkNoDuplicate(branch.getId(), request.shiftId(), request.dayOfWeek(), rule.getId());
        rule.setBranch(branch);
        rule.setShift(shift);
        rule.setDayOfWeek(request.dayOfWeek());
        rule.setWeekNumberList(request.weekNumbers());
    }

    private void checkNoDuplicate(Long branchId, Long shiftId, DayOfWeek day, Long excludeId) {
        if (ruleRepository.existsActiveDuplicate(branchId, shiftId, day, excludeId)) {
            throw new DuplicateResourceException(
                    "There is already an active " + dayName(day) + " rule for this branch and shift. Edit that one instead.");
        }
    }

    private WeeklyOffRule find(Long id) {
        return ruleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Weekly-off rule", id));
    }

    static WeeklyOffRuleResponse toResponse(WeeklyOffRule rule) {
        return new WeeklyOffRuleResponse(rule.getId(), rule.getBranch().getId(), rule.getBranch().getName(),
                rule.getShift() == null ? null : rule.getShift().getId(),
                rule.getShift() == null ? null : rule.getShift().getName(),
                rule.getDayOfWeek(), rule.getWeekNumberList(), describe(rule), rule.isActive(), rule.getVersion());
    }

    /** "Every Sunday", "2nd & 4th Saturday", "1st, 3rd & 5th Saturday". */
    static String describe(WeeklyOffRule rule) {
        List<Integer> weeks = rule.getWeekNumberList();
        String day = dayName(rule.getDayOfWeek());
        if (weeks.isEmpty()) {
            return "Every " + day;
        }
        List<String> names = weeks.stream().map(week -> ORDINALS[week]).toList();
        String joined = names.size() == 1 ? names.getFirst()
                : names.subList(0, names.size() - 1).stream().collect(Collectors.joining(", "))
                        + " & " + names.getLast();
        return joined + " " + day;
    }

    private static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }
}
