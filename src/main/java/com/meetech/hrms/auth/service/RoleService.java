package com.meetech.hrms.auth.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import com.meetech.hrms.auth.dto.PermissionResponse;
import com.meetech.hrms.auth.dto.RoleDetailResponse;
import com.meetech.hrms.auth.dto.RoleOptionResponse;
import com.meetech.hrms.auth.dto.RoleSummaryResponse;
import com.meetech.hrms.auth.dto.UpdateRolePermissionsRequest;
import com.meetech.hrms.auth.entity.Permission;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.RolePermission;
import com.meetech.hrms.auth.mapper.AccessMapper;
import com.meetech.hrms.auth.repository.PermissionRepository;
import com.meetech.hrms.auth.repository.RolePermissionRepository;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.DataScope;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads roles and changes which permissions each role grants (Roles & Permissions screen). */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleService {

    private static final String FIELD = "permissions";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionService permissionService;
    private final AccessMapper accessMapper;
    private final EntityManager entityManager;

    public List<RoleSummaryResponse> listRoles() {
        Map<Long, Long> counts = rolePermissionRepository.countPerRole().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        long catalogueSize = permissionRepository.count();
        return roleRepository.findAllByOrderBySortOrderAsc().stream()
                .map(role -> accessMapper.toRoleSummary(role,
                        role.hasAllPermissions() ? catalogueSize : counts.getOrDefault(role.getId(), 0L)))
                .toList();
    }

    /** Software roles for the Setup → Users form (code, name, description). */
    public List<RoleOptionResponse> listRoleOptions() {
        return roleRepository.findAllByOrderBySortOrderAsc().stream().map(accessMapper::toRoleOption).toList();
    }

    public RoleDetailResponse getRole(Long roleId) {
        Role role = findRole(roleId);
        return accessMapper.toRoleDetail(role, rolePermissionRepository.findByRoleIdWithPermission(roleId).stream()
                .sorted(Comparator.comparingInt(rp -> rp.getPermission().getSortOrder()))
                .map(accessMapper::toRolePermissionResponse)
                .toList());
    }

    public List<PermissionResponse> listPermissions() {
        return permissionRepository.findAllByOrderBySortOrderAsc().stream()
                .map(accessMapper::toPermissionResponse)
                .toList();
    }

    /**
     * Replaces the role's permissions with the given list. Takes effect for every signed-in user
     * with this role on their next request.
     */
    @Transactional
    public RoleDetailResponse updatePermissions(Long roleId, UpdateRolePermissionsRequest request, Long actorUserId) {
        Role role = findRole(roleId);
        if (role.hasAllPermissions()) {
            throw new BusinessException(ErrorCode.SYSTEM_ROLE_LOCKED, null);
        }
        if (!Objects.equals(role.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(Role.class, roleId);
        }
        Map<String, Permission> catalogue = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));
        Map<String, DataScope> wanted = validate(request.permissions(), catalogue);

        Map<String, RolePermission> current = new HashMap<>();
        rolePermissionRepository.findByRoleIdWithPermission(roleId)
                .forEach(rp -> current.put(rp.getPermission().getCode(), rp));

        int granted = 0;
        int revoked = 0;
        int rescoped = 0;
        for (Map.Entry<String, RolePermission> entry : current.entrySet()) {
            if (!wanted.containsKey(entry.getKey())) {
                entry.getValue().softDelete();
                revoked++;
            } else if (wanted.get(entry.getKey()) != entry.getValue().getDataScope()) {
                entry.getValue().setDataScope(wanted.get(entry.getKey()));
                rescoped++;
            }
        }
        rolePermissionRepository.flush();   // soft-deletes first, so re-grants don't hit the unique index
        for (Map.Entry<String, DataScope> entry : wanted.entrySet()) {
            if (!current.containsKey(entry.getKey())) {
                rolePermissionRepository.save(new RolePermission(role, catalogue.get(entry.getKey()), entry.getValue()));
                granted++;
            }
        }
        // Bump the role's version even though only its permission rows changed
        entityManager.lock(role, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        permissionService.evictAllAfterCommit();
        log.info("Role permissions updated: roleId={}, actorUserId={}, granted={}, revoked={}, rescoped={}",
                roleId, actorUserId, granted, revoked, rescoped);
        entityManager.flush();
        return getRole(roleId);
    }

    private static Map<String, DataScope> validate(List<UpdateRolePermissionsRequest.Entry> entries,
                                                   Map<String, Permission> catalogue) {
        Map<String, DataScope> wanted = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (UpdateRolePermissionsRequest.Entry entry : entries) {
            Permission permission = catalogue.get(entry.code());
            if (permission == null) {
                throw invalid("Unknown permission: " + entry.code());
            }
            if (!seen.add(entry.code())) {
                throw invalid("Permission listed twice: " + entry.code());
            }
            if (permission.isHasScope() && entry.scope() == null) {
                throw invalid("Choose a data scope for " + entry.code());
            }
            if (!permission.isHasScope() && entry.scope() != null) {
                throw invalid(entry.code() + " has no data scope");
            }
            wanted.put(entry.code(), entry.scope());
        }
        return wanted;
    }

    private Role findRole(Long roleId) {
        return roleRepository.findById(roleId).orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
    }

    private static ValidationException invalid(String message) {
        return new ValidationException(message, Map.of(FIELD, message));
    }
}
