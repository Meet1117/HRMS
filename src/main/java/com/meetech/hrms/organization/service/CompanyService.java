package com.meetech.hrms.organization.service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.organization.dto.CompanyRequest;
import com.meetech.hrms.organization.dto.CompanyResponse;
import com.meetech.hrms.organization.entity.Company;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.CompanyRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The single company profile: created on first save, updated afterwards. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompanyService {

    /** Characters 3–12 of a GSTIN are the holder's PAN. */
    private static final int GSTIN_PAN_START = 2;
    private static final int GSTIN_PAN_END = 12;

    private final CompanyRepository companyRepository;
    private final OrganizationMapper mapper;

    /** Empty until HR saves the company profile for the first time. */
    public Optional<CompanyResponse> get() {
        return companyRepository.findFirstByOrderByIdAsc().map(mapper::toCompanyResponse);
    }

    @Transactional
    public CompanyResponse save(CompanyRequest request) {
        if (request.pan() != null && request.gstin() != null
                && !request.gstin().substring(GSTIN_PAN_START, GSTIN_PAN_END).equals(request.pan())) {
            String message = "GSTIN doesn't contain the company PAN (characters 3–12).";
            throw new ValidationException(message, Map.of("gstin", message));
        }
        Company company = companyRepository.findFirstByOrderByIdAsc().orElse(null);
        if (company == null) {
            company = new Company();
        } else if (!Objects.equals(company.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(Company.class, company.getId());
        }
        company.setName(request.name().trim());
        company.setLegalName(blankToNull(request.legalName()));
        company.setAddressLine1(blankToNull(request.addressLine1()));
        company.setAddressLine2(blankToNull(request.addressLine2()));
        company.setCity(blankToNull(request.city()));
        company.setState(request.state());
        company.setPincode(blankToNull(request.pincode()));
        company.setPan(blankToNull(request.pan()));
        company.setTan(blankToNull(request.tan()));
        company.setGstin(blankToNull(request.gstin()));
        company.setPfCode(blankToNull(request.pfCode()));
        company.setEsiCode(blankToNull(request.esiCode()));
        Company saved = companyRepository.saveAndFlush(company);
        log.info("Company profile saved: id={}", saved.getId());
        return mapper.toCompanyResponse(saved);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
