package com.meetech.hrms.organization.entity;

import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.Getter;
import lombok.Setter;

/**
 * Common shape of the simple masters: an upper-case code, a name and an active flag.
 * Masters are never deleted – deactivating hides them from new selections but keeps history.
 */
@Getter
@MappedSuperclass
public abstract class MasterData extends BaseEntity {

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public void setCode(String code) {
        this.code = normalizeCode(code);
    }

    public static String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
