package com.meetech.hrms.common.security;

/**
 * Loads a user's merged permissions. Implemented by the auth module (cached); declared here so
 * common code (filters, DataScopeService) does not depend on a business module.
 */
public interface UserPermissionsProvider {

    UserPermissions load(Long userId);
}
