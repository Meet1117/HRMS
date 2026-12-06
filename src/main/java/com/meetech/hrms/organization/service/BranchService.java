package com.meetech.hrms.organization.service;

import java.time.DateTimeException;
import java.time.ZoneId;

import com.meetech.hrms.organization.dto.BranchRequest;
import com.meetech.hrms.organization.dto.BranchResponse;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.BranchRepository;

import org.springframework.stereotype.Service;

@Service
public class BranchService extends AbstractMasterDataService<Branch, BranchRequest, BranchResponse> {

    private final OrganizationMapper mapper;

    public BranchService(BranchRepository repository, OrganizationMapper mapper) {
        super(repository);
        this.mapper = mapper;
    }

    @Override
    protected String resourceName() {
        return "Branch";
    }

    @Override
    protected Branch newEntity() {
        return new Branch();
    }

    @Override
    protected void apply(Branch entity, BranchRequest request) {
        entity.setAddressLine1(trimToNull(request.addressLine1()));
        entity.setAddressLine2(trimToNull(request.addressLine2()));
        entity.setCity(trimToNull(request.city()));
        entity.setState(request.state());
        entity.setPincode(trimToNull(request.pincode()));
        entity.setTimezone(validZone(request.timezone()));
    }

    @Override
    protected BranchResponse toResponse(Branch entity) {
        return mapper.toBranchResponse(entity);
    }

    private static String validZone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return "Asia/Kolkata";
        }
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (DateTimeException ex) {
            throw fieldError("timezone", "Unknown time zone: " + timezone);
        }
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
