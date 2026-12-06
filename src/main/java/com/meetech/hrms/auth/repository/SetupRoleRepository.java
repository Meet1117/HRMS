package com.meetech.hrms.auth.repository;

import java.util.Optional;

import com.meetech.hrms.auth.entity.SetupRole;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SetupRoleRepository extends JpaRepository<SetupRole, Long> {

    Optional<SetupRole> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
