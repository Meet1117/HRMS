package com.meetech.hrms.employee.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.employee.dto.AddressDto;
import com.meetech.hrms.employee.entity.Address;

import org.junit.jupiter.api.Test;

/** Small rules of the employee master and its Excel import. */
class EmployeeMasterRulesTest {

    @Test
    void shouldCleanTags_trimmingAndDroppingDuplicatesIgnoringCase() {
        assertThat(EmployeeService.joinTags(List.of(" Java", "java ", "SQL", "", "C,C++"), 100, "skills"))
                .isEqualTo("Java, SQL, C C++");
        assertThat(EmployeeService.joinTags(List.of(), 100, "skills")).isNull();
        assertThatThrownBy(() -> EmployeeService.joinTags(List.of("x".repeat(30), "y".repeat(30)), 40, "skills"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldCheckIndianAddresses_andAcceptAnythingAbroad() {
        Address india = EmployeeService.toAddress(new AddressDto("A", null, null, "Pune", "maharashtra", " ", "411001"), "a");
        assertThat(india.getState()).isEqualTo("MAHARASHTRA");
        assertThat(india.getCountry()).isEqualTo("India");
        assertThatThrownBy(() -> EmployeeService.toAddress(new AddressDto(null, null, null, null, "Bombay", "India", null), "a"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> EmployeeService.toAddress(new AddressDto(null, null, null, null, null, "india", "12345"), "a"))
                .isInstanceOf(ValidationException.class);
        Address abroad = EmployeeService.toAddress(new AddressDto(null, null, null, "London", "Greater London", "UK", "SW1A 1AA"), "a");
        assertThat(abroad.getState()).isEqualTo("Greater London");
        assertThat(EmployeeService.toAddress(null, "a").getCountry()).isEqualTo("India");
    }

    @Test
    void shouldMatchTemplateHeadings_ignoringCaseSpacesAndStars() {
        assertThat(ImportColumn.fromHeading("First name *")).contains(ImportColumn.FIRST_NAME);
        assertThat(ImportColumn.fromHeading("  first   NAME")).contains(ImportColumn.FIRST_NAME);
        assertThat(ImportColumn.fromHeading("User account (username)")).contains(ImportColumn.USERNAME);
        assertThat(ImportColumn.fromHeading("Salary")).isEmpty();
        assertThat(ImportColumn.FIRST_NAME.templateHeading()).isEqualTo("First name *");
        assertThat(ImportColumn.MIDDLE_NAME.templateHeading()).isEqualTo("Middle name");
    }

    @Test
    void shouldReportValidationErrorsAgainstTheRightColumn() {
        assertThat(EmployeeImportService.columnOf("personal.mobile")).isEqualTo(ImportColumn.MOBILE);
        assertThat(EmployeeImportService.columnOf("background.skills[2].<list element>")).isEqualTo(ImportColumn.SKILLS);
        assertThat(EmployeeImportService.columnOf("address.current.postalCode")).isEqualTo(ImportColumn.POSTAL_CODE);
        assertThat(EmployeeImportService.columnOf("unknown")).isNull();
    }
}
