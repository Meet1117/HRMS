package com.meetech.hrms.organization.mapper;

import com.meetech.hrms.organization.dto.BranchResponse;
import com.meetech.hrms.organization.dto.CompanyResponse;
import com.meetech.hrms.organization.dto.DepartmentResponse;
import com.meetech.hrms.organization.dto.GradeResponse;
import com.meetech.hrms.organization.dto.MasterDataResponse;
import com.meetech.hrms.organization.dto.ShiftResponse;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Company;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.entity.Grade;
import com.meetech.hrms.organization.entity.MasterData;
import com.meetech.hrms.organization.entity.Shift;
import com.meetech.hrms.organization.service.ShiftTimeResolver;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = ShiftTimeResolver.class)
public interface OrganizationMapper {

    MasterDataResponse toMasterDataResponse(MasterData master);

    GradeResponse toGradeResponse(Grade grade);

    @Mapping(target = "parentDepartmentId", source = "parent.id")
    @Mapping(target = "parentName", source = "parent.name")
    DepartmentResponse toDepartmentResponse(Department department);

    @Mapping(target = "stateName", expression = "java(branch.getState() == null ? null : branch.getState().label())")
    BranchResponse toBranchResponse(Branch branch);

    @Mapping(target = "branchId", source = "branch.id")
    @Mapping(target = "branchName", source = "branch.name")
    @Mapping(target = "durationMinutes",
            expression = "java(ShiftTimeResolver.durationMinutes(shift.getStartTime(), shift.getEndTime()))")
    ShiftResponse toShiftResponse(Shift shift);

    CompanyResponse toCompanyResponse(Company company);
}
