package com.meetech.hrms.employee.mapper;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import com.meetech.hrms.employee.dto.AddressDetails;
import com.meetech.hrms.employee.dto.AddressDto;
import com.meetech.hrms.employee.dto.Background;
import com.meetech.hrms.employee.dto.EmergencyContact;
import com.meetech.hrms.employee.dto.EmployeeListItem;
import com.meetech.hrms.employee.dto.EmployeeOption;
import com.meetech.hrms.employee.dto.EmployeeResponse;
import com.meetech.hrms.employee.dto.JobHistoryResponse;
import com.meetech.hrms.employee.entity.Address;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.entity.EmployeeJobHistory;
import com.meetech.hrms.organization.entity.MasterData;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface EmployeeMapper {

    /**
     * The full record. Written out (not generated) because most parts are nested sections.
     *
     * @param withHrRemarks include the internal HR notes (only for users who may edit employees)
     */
    default EmployeeResponse toResponse(Employee e, EmployeeResponse.AssignedUser assignedUser, boolean withHrRemarks) {
        Short probation = e.getProbationMonths();
        Short notice = e.getNoticePeriodDays();
        LocalDate probationEnd = probation == null || e.getJoiningDate() == null
                ? null : e.getJoiningDate().plusMonths(probation);
        return new EmployeeResponse(e.getId(), e.getEmployeeCode(), e.getFirstName(), e.getMiddleName(),
                e.getLastName(), e.fullName(), e.getPseudoName(), e.getGender(), e.getDateOfBirth(),
                e.getBloodGroup(), e.getMaritalStatus(),
                e.getPersonalEmail(), e.getOfficialEmail(), e.getMobile(), e.getAlternatePhone(),
                e.getJoiningDate(), e.getConfirmationDate(), e.getStatus(), e.getExitDate(), e.getExitReason(),
                toRef(e.getBranch()), toRef(e.getDepartment()), toRef(e.getDesignation()), toRef(e.getGrade()),
                toRef(e.getShift()), toRef(e.getEmploymentType()), toManagerRef(e.getReportingManager()),
                new AddressDetails(toAddress(e.getCurrentAddress()), e.isPermanentSameAsCurrent(),
                        toAddress(e.effectivePermanentAddress())),
                new EmployeeResponse.Terms(e.getWorkMode(), probation == null ? null : probation.intValue(),
                        notice == null ? null : notice.intValue(), toManagerRef(e.getHrManager()), probationEnd),
                new EmergencyContact(e.getEmergencyContactName(), e.getEmergencyContactRelation(),
                        e.getEmergencyContactPhone()),
                new Background(e.getQualification(), e.getExperienceYears(), e.getPersonalBio(), tags(e.getSkills()),
                        tags(e.getLanguagesSpoken()), e.getLicenseNumber(), e.getLicenseIssueDate(),
                        e.getLicenseExpiryDate()),
                withHrRemarks ? e.getHrRemarks() : null,
                assignedUser, e.getVersion());
    }

    default AddressDto toAddress(Address address) {
        return address == null ? null : new AddressDto(address.getLine1(), address.getLine2(), address.getLine3(),
                address.getCity(), address.getState(), address.getCountry(), address.getPostalCode());
    }

    /** "Java, SQL" → ["Java", "SQL"]. */
    static List<String> tags(String joined) {
        return joined == null || joined.isBlank() ? List.of()
                : Arrays.stream(joined.split(",")).map(String::trim).filter(tag -> !tag.isEmpty()).toList();
    }

    EmployeeResponse.Ref toRef(MasterData master);

    default EmployeeResponse.Ref toManagerRef(Employee manager) {
        return manager == null ? null
                : new EmployeeResponse.Ref(manager.getId(), manager.getEmployeeCode(), manager.fullName());
    }

    @Mapping(target = "fullName", expression = "java(employee.fullName())")
    @Mapping(target = "designationName", source = "employee.designation.name")
    @Mapping(target = "departmentName", source = "employee.department.name")
    @Mapping(target = "branchName", source = "employee.branch.name")
    @Mapping(target = "employmentTypeName", source = "employee.employmentType.name")
    @Mapping(target = "reportingManagerName",
            expression = "java(employee.getReportingManager() == null ? null : employee.getReportingManager().fullName())")
    EmployeeListItem toListItem(Employee employee, String accountStatus);

    @Mapping(target = "code", source = "employeeCode")
    @Mapping(target = "name", expression = "java(employee.fullName())")
    @Mapping(target = "designation", source = "designation.name")
    EmployeeOption toOption(Employee employee);

    @Mapping(target = "branchName", source = "branch.name")
    @Mapping(target = "departmentName", source = "department.name")
    @Mapping(target = "designationName", source = "designation.name")
    @Mapping(target = "gradeName", source = "grade.name")
    @Mapping(target = "shiftName", source = "shift.name")
    @Mapping(target = "employmentTypeName", source = "employmentType.name")
    @Mapping(target = "reportingManagerName",
            expression = "java(history.getReportingManager() == null ? null : history.getReportingManager().fullName())")
    @Mapping(target = "recordedAt", source = "createdAt")
    JobHistoryResponse toJobHistory(EmployeeJobHistory history);
}
