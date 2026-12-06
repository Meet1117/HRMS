package com.meetech.hrms.employee.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmployeeCodeGeneratorTest {

    @Test
    void shouldPadToFourDigits_andGrowBeyond() {
        assertThat(EmployeeCodeGenerator.format(1)).isEqualTo("EMP0001");
        assertThat(EmployeeCodeGenerator.format(213)).isEqualTo("EMP0213");
        assertThat(EmployeeCodeGenerator.format(10000)).isEqualTo("EMP10000");
    }
}
