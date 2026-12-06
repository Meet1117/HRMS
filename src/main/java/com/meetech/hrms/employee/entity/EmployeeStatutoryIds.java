package com.meetech.hrms.employee.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;
import com.meetech.hrms.common.security.crypto.EncryptedStringConverter;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import org.hibernate.annotations.SQLRestriction;

/**
 * PAN, Aadhaar and passport are encrypted at rest and masked in responses; the *Hash fields are keyed
 * HMACs used only to detect duplicates. UAN and ESIC numbers are not secret identifiers.
 */
@Getter
@Setter
@Entity
@Table(name = "employee_statutory_ids")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class EmployeeStatutoryIds extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "pan_enc", columnDefinition = "TEXT")
    private String pan;

    @Column(name = "pan_hash", length = 64)
    private String panHash;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "aadhaar_enc", columnDefinition = "TEXT")
    private String aadhaar;

    @Column(name = "aadhaar_hash", length = 64)
    private String aadhaarHash;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "passport_enc", columnDefinition = "TEXT")
    private String passport;

    @Column(name = "passport_expiry")
    private LocalDate passportExpiry;

    @Column(name = "uan", length = 12)
    private String uan;

    @Column(name = "esic_number", length = 17)
    private String esicNumber;
}
