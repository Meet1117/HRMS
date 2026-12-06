package com.meetech.hrms.auth.mapper;

import java.util.List;

import com.meetech.hrms.auth.dto.AppPageResponse;
import com.meetech.hrms.auth.dto.PermissionResponse;
import com.meetech.hrms.auth.dto.RoleDetailResponse;
import com.meetech.hrms.auth.dto.RoleOptionResponse;
import com.meetech.hrms.auth.dto.RolePermissionResponse;
import com.meetech.hrms.auth.dto.RoleSummaryResponse;
import com.meetech.hrms.auth.dto.SetupRoleDetailResponse;
import com.meetech.hrms.auth.dto.SetupRoleOptionResponse;
import com.meetech.hrms.auth.dto.SetupRoleSummaryResponse;
import com.meetech.hrms.auth.dto.SignInLogResponse;
import com.meetech.hrms.auth.dto.UserAccountResponse;
import com.meetech.hrms.auth.dto.UserAccountStatus;
import com.meetech.hrms.auth.entity.AppPage;
import com.meetech.hrms.auth.entity.Permission;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.RolePermission;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.SignInLog;
import com.meetech.hrms.auth.entity.User;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AccessMapper {

    PermissionResponse toPermissionResponse(Permission permission);

    @Mapping(target = "code", source = "permission.code")
    @Mapping(target = "scope", source = "dataScope")
    RolePermissionResponse toRolePermissionResponse(RolePermission rolePermission);

    @Mapping(target = "allPermissions", expression = "java(role.hasAllPermissions())")
    RoleSummaryResponse toRoleSummary(Role role, long permissionCount);

    @Mapping(target = "allPermissions", expression = "java(role.hasAllPermissions())")
    RoleDetailResponse toRoleDetail(Role role, List<RolePermissionResponse> permissions);

    @Mapping(target = "id", source = "user.id")
    @Mapping(target = "version", source = "user.version")
    @Mapping(target = "active", source = "user.active")
    @Mapping(target = "setupRoleId", source = "setupRole.id")
    @Mapping(target = "setupRoleName", source = "setupRole.name")
    @Mapping(target = "setupAccess", expression = "java(setupRole != null && setupRole.grantsSetupAccess())")
    @Mapping(target = "locked", expression = "java(status == com.meetech.hrms.auth.dto.UserAccountStatus.LOCKED)")
    @Mapping(target = "employeeId", source = "user.employeeId")
    UserAccountResponse toUserAccount(User user, SetupRole setupRole, UserAccountStatus status, List<String> roles,
                                      String employeeLabel);

    RoleOptionResponse toRoleOption(Role role);

    @Mapping(target = "setupAccess", expression = "java(setupRole.grantsSetupAccess())")
    SetupRoleOptionResponse toSetupRoleOption(SetupRole setupRole);

    AppPageResponse toAppPage(AppPage page);

    @Mapping(target = "occurredAt", source = "createdAt")
    SignInLogResponse toSignInLog(SignInLog log);

    @Mapping(target = "setupAccess", expression = "java(setupRole.grantsSetupAccess())")
    @Mapping(target = "allPages", expression = "java(setupRole.allowsEveryPage())")
    SetupRoleSummaryResponse toSetupRoleSummary(SetupRole setupRole, long pageCount, long userCount);

    @Mapping(target = "setupAccess", expression = "java(setupRole.grantsSetupAccess())")
    @Mapping(target = "allPages", expression = "java(setupRole.allowsEveryPage())")
    SetupRoleDetailResponse toSetupRoleDetail(SetupRole setupRole, List<String> pages, long userCount);
}
