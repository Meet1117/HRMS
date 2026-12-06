package com.meetech.hrms.employee.service;

import com.meetech.hrms.employee.repository.EmployeeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Next employee code: EMP + at least 4 digits (EMP0001, EMP0002 … EMP10000), one higher than the
 * highest EMP code in use – so imported codes are never reused. Must run inside the transaction that
 * saves the employee; a database lock makes two simultaneous creations take turns.
 */
@Component
@RequiredArgsConstructor
public class EmployeeCodeGenerator {

    static final String PREFIX = "EMP";
    private static final long LOCK_KEY = 4_002_001L;      // any constant unique to this purpose
    private static final int MIN_DIGITS = 4;

    private final EmployeeRepository employeeRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public String next() {
        employeeRepository.lockForCodeGeneration(LOCK_KEY);
        return format(employeeRepository.maxGeneratedCodeNumber() + 1);
    }

    static String format(int number) {
        return PREFIX + String.format("%0" + MIN_DIGITS + "d", number);
    }
}
