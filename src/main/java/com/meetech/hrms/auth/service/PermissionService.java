package com.meetech.hrms.auth.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.meetech.hrms.auth.entity.Permission;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.repository.PermissionRepository;
import com.meetech.hrms.auth.repository.RolePermissionRepository;
import com.meetech.hrms.auth.repository.RolePermissionRepository.Grant;
import com.meetech.hrms.auth.repository.SetupRolePageRepository;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.common.config.CacheConfig;
import com.meetech.hrms.common.security.DataScope;
import com.meetech.hrms.common.security.UserPermissions;
import com.meetech.hrms.common.security.UserPermissionsProvider;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Builds a user's effective permission set (cached per user) from two layers:
 *
 * <ol>
 *   <li><b>Software roles</b> – merged: several roles grant the same permission → the widest data
 *       scope wins. SUPER_ADMIN → every permission in the catalogue (scoped ones with ALL), including
 *       codes added by later migrations.</li>
 *   <li><b>Setup role</b> (one per account) – the ceiling: only permissions whose page the Setup role
 *       allows are kept (Administrator allows every page), and {@code setup.access} is added when the
 *       Setup role grants Setup. Setup roles are higher priority: a blocked page stays blocked whatever
 *       the software roles say.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class PermissionService implements UserPermissionsProvider {

    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final SetupRoleRepository setupRoleRepository;
    private final SetupRolePageRepository setupRolePageRepository;
    private final CacheManager cacheManager;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.USER_PERMISSIONS, key = "#userId")
    public UserPermissions load(Long userId) {
        Set<String> roles = new HashSet<>(userRoleRepository.findRoleCodesByUserId(userId));
        UserPermissions software = roles.contains(Role.SUPER_ADMIN)
                ? everything(roles)
                : merge(roles, rolePermissionRepository.findGrantsByRoleCodes(roles));
        return applyCeiling(software, ceilingFor(userId));
    }

    /**
     * What the account's Setup role allows. An account without a (live) Setup role gets nothing –
     * fail closed.
     *
     * @param allPages       every page (Administrator) – then {@code allowed} is ignored
     * @param allowed        codes of the permissions whose page is allowed
     * @param setupAccess    may open Setup
     */
    record Ceiling(boolean allPages, Set<String> allowed, boolean setupAccess) {

        static final Ceiling NOTHING = new Ceiling(false, Set.of(), false);
    }

    private Ceiling ceilingFor(Long userId) {
        return userRepository.findById(userId)
                .flatMap(user -> setupRoleRepository.findById(user.getSetupRoleId()))
                .map(setupRole -> setupRole.allowsEveryPage()
                        ? new Ceiling(true, Set.of(), true)
                        : new Ceiling(false,
                                Set.copyOf(setupRolePageRepository.findAllowedPermissionCodes(setupRole.getId())),
                                setupRole.grantsSetupAccess()))
                .orElse(Ceiling.NOTHING);
    }

    /** Pure ceiling rule, kept static so it can be unit-tested without a database. */
    static UserPermissions applyCeiling(UserPermissions software, Ceiling ceiling) {
        Set<String> permissions = new HashSet<>();
        Map<String, DataScope> scopes = new HashMap<>();
        for (String code : software.permissions()) {
            if (ceiling.allPages() || ceiling.allowed().contains(code)) {
                permissions.add(code);
                software.scopeOf(code).ifPresent(scope -> scopes.put(code, scope));
            }
        }
        if (ceiling.setupAccess()) {
            permissions.add(SetupRole.SETUP_ACCESS);
        }
        return new UserPermissions(software.roles(), permissions, scopes);
    }

    /**
     * Clears every cached permission set once the current transaction commits (or right away if
     * there is none), so no request can re-cache data from before the change.
     */
    public void evictAllAfterCommit() {
        Cache cache = Objects.requireNonNull(cacheManager.getCache(CacheConfig.USER_PERMISSIONS));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cache.clear();
                }
            });
        } else {
            cache.clear();
        }
    }

    /** Pure merge rule, kept static so it can be unit-tested without a database. */
    static UserPermissions merge(Set<String> roles, List<Grant> grants) {
        Set<String> permissions = new HashSet<>();
        Map<String, DataScope> scopes = new HashMap<>();
        for (Grant grant : grants) {
            permissions.add(grant.code());
            if (grant.scope() != null) {
                scopes.merge(grant.code(), grant.scope(), DataScope::widest);
            }
        }
        return new UserPermissions(roles, permissions, scopes);
    }

    private UserPermissions everything(Set<String> roles) {
        Set<String> permissions = new HashSet<>();
        Map<String, DataScope> scopes = new HashMap<>();
        for (Permission permission : permissionRepository.findAll()) {
            permissions.add(permission.getCode());
            if (permission.isHasScope()) {
                scopes.put(permission.getCode(), DataScope.ALL);
            }
        }
        return new UserPermissions(roles, permissions, scopes);
    }
}
