package com.meetech.hrms.auth.service;

import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.common.config.HrmsProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first Super Admin on startup – only while the users table is empty – from
 * HRMS_ADMIN_EMAIL and HRMS_ADMIN_INITIAL_PASSWORD. The admin must change the password at first
 * login. It gets the SUPER_ADMIN (+ EMPLOYEE) role. Later accounts are created with employees (Step 4).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_DISPLAY_NAME = "Super Admin";

    private final UserRepository userRepository;
    private final SetupRoleRepository setupRoleRepository;
    private final PasswordService passwordService;
    private final PasswordPolicy passwordPolicy;
    private final UserAccountService userAccountService;
    private final HrmsProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        HrmsProperties.Bootstrap bootstrap = properties.bootstrap();
        if (!bootstrap.isConfigured()) {
            log.warn("No user accounts exist yet. Set HRMS_ADMIN_EMAIL and HRMS_ADMIN_INITIAL_PASSWORD "
                    + "and restart to create the first admin.");
            return;
        }
        if (!passwordPolicy.violations(bootstrap.adminInitialPassword()).isEmpty()) {
            throw new IllegalStateException("HRMS_ADMIN_INITIAL_PASSWORD does not meet the password policy: "
                    + PasswordPolicy.RULES_MESSAGE);
        }
        User admin = new User(ADMIN_USERNAME, bootstrap.adminEmail(), ADMIN_DISPLAY_NAME,
                passwordService.hash(bootstrap.adminInitialPassword()));
        admin.setSetupRoleId(setupRoleRepository.findByCode(SetupRole.ADMINISTRATOR).orElseThrow().getId());
        admin = userRepository.save(admin);
        userAccountService.grantInitialRoles(admin, Role.SUPER_ADMIN);
        log.info("Created the first admin account: userId={}, username={}", admin.getId(), ADMIN_USERNAME);
    }
}
