package com.meetech.hrms.auth.repository;

import java.util.Collection;
import java.util.List;

import com.meetech.hrms.auth.entity.AppPage;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppPageRepository extends JpaRepository<AppPage, Long> {

    List<AppPage> findAllByOrderBySortOrderAsc();

    List<AppPage> findByCodeIn(Collection<String> codes);
}
