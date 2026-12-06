package com.meetech.hrms.auth.repository;

import java.util.List;

import com.meetech.hrms.auth.entity.Permission;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderBySortOrderAsc();
}
