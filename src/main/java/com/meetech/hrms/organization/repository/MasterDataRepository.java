package com.meetech.hrms.organization.repository;

import java.util.Optional;

import com.meetech.hrms.organization.entity.MasterData;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/** Shared queries of the code/name masters. Codes are stored upper-case. */
@NoRepositoryBean
public interface MasterDataRepository<E extends MasterData> extends JpaRepository<E, Long>, JpaSpecificationExecutor<E> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    Optional<E> findByCode(String code);
}
