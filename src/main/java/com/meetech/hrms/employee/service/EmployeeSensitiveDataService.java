package com.meetech.hrms.employee.service;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.security.DataScopeService;
import com.meetech.hrms.common.security.SecurityUtils;
import com.meetech.hrms.common.security.crypto.FieldEncryptor;
import com.meetech.hrms.common.util.Masking;
import com.meetech.hrms.employee.dto.BankDetailsRequest;
import com.meetech.hrms.employee.dto.BankDetailsResponse;
import com.meetech.hrms.employee.dto.RevealResponse;
import com.meetech.hrms.employee.dto.StatutoryIdsRequest;
import com.meetech.hrms.employee.dto.StatutoryIdsResponse;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.entity.EmployeeBankDetails;
import com.meetech.hrms.employee.entity.EmployeeStatutoryIds;
import com.meetech.hrms.employee.repository.EmployeeBankDetailsRepository;
import com.meetech.hrms.employee.repository.EmployeeRepository;
import com.meetech.hrms.employee.repository.EmployeeStatutoryIdsRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bank details and statutory IDs (Coding Standards §11.3): stored encrypted, always returned masked.
 * The full value comes only from the reveal methods, which need {@code employee.bank.view} /
 * {@code employee.statutory.view} within the user's data scope and are logged (audit log in Step 5).
 * TODO(audit): write an audit_logs row for every reveal - Step 5
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeSensitiveDataService {

    public enum StatutoryField { PAN, AADHAAR, PASSPORT }

    private final EmployeeRepository employeeRepository;
    private final EmployeeBankDetailsRepository bankRepository;
    private final EmployeeStatutoryIdsRepository statutoryRepository;
    private final FieldEncryptor fieldEncryptor;
    private final DataScopeService dataScope;

    // ------------------------------------------------------------------ bank

    public BankDetailsResponse getBank(Long employeeId) {
        dataScope.checkAccess(EmployeeService.VIEW, employeeId);
        return bankRepository.findByEmployeeId(employeeId).map(EmployeeSensitiveDataService::toResponse).orElse(null);
    }

    @Transactional
    public BankDetailsResponse saveBank(Long employeeId, BankDetailsRequest request) {
        dataScope.checkAccess(EmployeeService.EDIT, employeeId);
        Employee employee = employee(employeeId);
        EmployeeBankDetails bank = bankRepository.findByEmployeeId(employeeId).orElse(null);
        if (bank == null) {
            bank = new EmployeeBankDetails();
            bank.setEmployee(employee);
        } else if (!Objects.equals(bank.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(EmployeeBankDetails.class, bank.getId());
        }
        bank.setBankName(request.bankName().trim());
        bank.setAccountHolderName(request.accountHolderName().trim());
        bank.setAccountNumber(request.accountNumber());
        bank.setIfsc(request.ifsc());
        bank.setBankBranch(request.bankBranch() == null || request.bankBranch().isBlank() ? null : request.bankBranch().trim());
        EmployeeBankDetails saved = bankRepository.saveAndFlush(bank);
        log.info("Bank details saved: employeeId={}, byUserId={}", employeeId, actorId());
        return toResponse(saved);
    }

    public RevealResponse revealBankAccount(Long employeeId) {
        dataScope.checkAccess("employee.bank.view", employeeId);
        EmployeeBankDetails bank = bankRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank details of employee", employeeId));
        log.info("Sensitive value revealed: field=bankAccount, employeeId={}, byUserId={}", employeeId, actorId());
        return new RevealResponse("accountNumber", bank.getAccountNumber());
    }

    // ------------------------------------------------------------------ statutory IDs

    public StatutoryIdsResponse getStatutory(Long employeeId) {
        dataScope.checkAccess(EmployeeService.VIEW, employeeId);
        return statutoryRepository.findByEmployeeId(employeeId).map(EmployeeSensitiveDataService::toResponse).orElse(null);
    }

    /** null field = keep the stored value; "" = remove it. */
    @Transactional
    public StatutoryIdsResponse saveStatutory(Long employeeId, StatutoryIdsRequest request) {
        dataScope.checkAccess(EmployeeService.EDIT, employeeId);
        Employee employee = employee(employeeId);
        EmployeeStatutoryIds ids = statutoryRepository.findByEmployeeId(employeeId).orElse(null);
        if (ids == null) {
            ids = new EmployeeStatutoryIds();
            ids.setEmployee(employee);
        } else if (!Objects.equals(ids.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(EmployeeStatutoryIds.class, ids.getId());
        }
        if (request.pan() != null) {
            String pan = emptyToNull(request.pan());
            String hash = pan == null ? null : fieldEncryptor.blindIndex(pan.toUpperCase(Locale.ROOT));
            if (hash != null && statutoryRepository.panUsedByOther(hash, employeeId)) {
                throw invalid("pan", "This PAN is already recorded for another employee.");
            }
            ids.setPan(pan);
            ids.setPanHash(hash);
        }
        if (request.aadhaar() != null) {
            String aadhaar = emptyToNull(request.aadhaar());
            String hash = aadhaar == null ? null : fieldEncryptor.blindIndex(aadhaar);
            if (hash != null && statutoryRepository.aadhaarUsedByOther(hash, employeeId)) {
                throw invalid("aadhaar", "This Aadhaar is already recorded for another employee.");
            }
            ids.setAadhaar(aadhaar);
            ids.setAadhaarHash(hash);
        }
        if (request.passport() != null) {
            ids.setPassport(emptyToNull(request.passport()));
        }
        ids.setPassportExpiry(request.passportExpiry());
        if (request.uan() != null) {
            String uan = emptyToNull(request.uan());
            if (uan != null && statutoryRepository.uanUsedByOther(uan, employeeId)) {
                throw invalid("uan", "This UAN is already recorded for another employee.");
            }
            ids.setUan(uan);
        }
        if (request.esicNumber() != null) {
            ids.setEsicNumber(emptyToNull(request.esicNumber()));
        }
        EmployeeStatutoryIds saved = statutoryRepository.saveAndFlush(ids);
        log.info("Statutory IDs saved: employeeId={}, byUserId={}", employeeId, actorId());
        return toResponse(saved);
    }

    public RevealResponse revealStatutory(Long employeeId, StatutoryField field) {
        dataScope.checkAccess("employee.statutory.view", employeeId);
        EmployeeStatutoryIds ids = statutoryRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Statutory IDs of employee", employeeId));
        String value = switch (field) {
            case PAN -> ids.getPan();
            case AADHAAR -> ids.getAadhaar();
            case PASSPORT -> ids.getPassport();
        };
        if (value == null) {
            throw new ResourceNotFoundException(field.name(), employeeId);
        }
        log.info("Sensitive value revealed: field={}, employeeId={}, byUserId={}", field, employeeId, actorId());
        return new RevealResponse(field.name().toLowerCase(Locale.ROOT), value);
    }

    // ------------------------------------------------------------------ helpers

    private static BankDetailsResponse toResponse(EmployeeBankDetails bank) {
        return new BankDetailsResponse(bank.getBankName(), bank.getAccountHolderName(),
                Masking.bankAccount(bank.getAccountNumber()), bank.getIfsc(), bank.getBankBranch(), bank.getVersion());
    }

    private static StatutoryIdsResponse toResponse(EmployeeStatutoryIds ids) {
        return new StatutoryIdsResponse(Masking.pan(ids.getPan()), Masking.aadhaar(ids.getAadhaar()),
                Masking.keepLast(ids.getPassport(), 3), ids.getPassportExpiry(), ids.getUan(), ids.getEsicNumber(),
                ids.getVersion());
    }

    private Employee employee(Long id) {
        return employeeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    private static Long actorId() {
        return SecurityUtils.currentUser().map(CurrentUser::id).orElse(null);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }
}
