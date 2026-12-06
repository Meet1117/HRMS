package com.meetech.hrms.organization.repository;

import java.util.Optional;

import com.meetech.hrms.organization.entity.Company;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    /** The single company row, if HR has entered it. */
    Optional<Company> findFirstByOrderByIdAsc();
}
