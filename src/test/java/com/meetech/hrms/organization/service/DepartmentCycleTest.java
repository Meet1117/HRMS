package com.meetech.hrms.organization.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.meetech.hrms.organization.entity.Department;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DepartmentCycleTest {

    @Test
    void shouldDetectCycle_whenMovingParentUnderItsOwnChild() {
        Department engineering = department(1L, null);
        Department backend = department(2L, engineering);
        Department apis = department(3L, backend);

        assertThat(DepartmentService.wouldCreateCycle(engineering, apis)).isTrue();
        assertThat(DepartmentService.wouldCreateCycle(engineering, engineering)).isTrue();
    }

    @Test
    void shouldAllowMove_underAnUnrelatedDepartment() {
        Department engineering = department(1L, null);
        Department sales = department(4L, null);

        assertThat(DepartmentService.wouldCreateCycle(sales, engineering)).isFalse();
    }

    @Test
    void shouldNeverSeeCycle_forNewDepartment() {
        Department engineering = department(1L, null);

        assertThat(DepartmentService.wouldCreateCycle(new Department(), engineering)).isFalse();
    }

    private static Department department(Long id, Department parent) {
        Department department = new Department();
        ReflectionTestUtils.setField(department, "id", id);
        department.setParent(parent);
        return department;
    }
}
