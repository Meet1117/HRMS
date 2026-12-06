package com.meetech.hrms.employee.entity;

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

/** Salary account. The account number is encrypted at rest and masked in every response. */
@Getter
@Setter
@Entity
@Table(name = "employee_bank_details")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class EmployeeBankDetails extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "bank_name", nullable = false, length = 100)
    private String bankName;

    @Column(name = "account_holder_name", nullable = false, length = 150)
    private String accountHolderName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "account_number_enc", nullable = false, columnDefinition = "TEXT")
    private String accountNumber;

    @Column(name = "ifsc", nullable = false, length = 11)
    private String ifsc;

    @Column(name = "bank_branch", length = 100)
    private String bankBranch;
}
