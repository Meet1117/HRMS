package com.meetech.hrms.auth.repository;

import com.meetech.hrms.auth.entity.SignInLog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SignInLogRepository extends JpaRepository<SignInLog, Long>, JpaSpecificationExecutor<SignInLog> {
}
