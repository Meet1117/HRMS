package com.meetech.hrms.auth.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.meetech.hrms.auth.entity.Role;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {

    List<Role> findAllByOrderBySortOrderAsc();

    Optional<Role> findByCode(String code);

    List<Role> findByCodeIn(Collection<String> codes);
}
