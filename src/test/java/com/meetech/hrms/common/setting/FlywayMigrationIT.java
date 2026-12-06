package com.meetech.hrms.common.setting;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import com.meetech.hrms.AbstractIntegrationTest;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class FlywayMigrationIT extends AbstractIntegrationTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private AppSettingRepository appSettingRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldApplyBaselineMigration_whenApplicationStarts() {
        MigrationInfo[] applied = flyway.info().applied();

        assertThat(applied).isNotEmpty();
        assertThat(Arrays.stream(applied).map(info -> info.getVersion().getVersion())).contains("001");
        assertThat(applied).allSatisfy(info -> assertThat(info.getState().isFailed()).isFalse());
    }

    @Test
    void shouldFillAuditColumns_whenSettingIsSaved() {
        AppSetting saved = appSettingRepository.saveAndFlush(
                new AppSetting("test.audit", "on", "Audit columns test"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getVersion()).isZero();
        assertThat(saved.isDeleted()).isFalse();
    }

    @Test
    void shouldHideRowFromQueriesButKeepIt_whenSoftDeleted() {
        AppSetting setting = appSettingRepository.saveAndFlush(new AppSetting("test.soft-delete", "x", null));

        setting.softDelete();
        appSettingRepository.saveAndFlush(setting);

        assertThat(appSettingRepository.findBySettingKey("test.soft-delete")).isEmpty();
        Integer rowsInTable = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM app_settings WHERE setting_key = ?", Integer.class, "test.soft-delete");
        assertThat(rowsInTable).isEqualTo(1);
    }
}
