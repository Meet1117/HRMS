package com.meetech.hrms.organization.service;


import com.meetech.hrms.organization.dto.DesignationRequest;
import com.meetech.hrms.organization.dto.MasterDataResponse;
import com.meetech.hrms.organization.entity.Designation;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.DesignationRepository;

import org.springframework.stereotype.Service;

@Service
public class DesignationService extends AbstractMasterDataService<Designation, DesignationRequest, MasterDataResponse> {

    private final OrganizationMapper mapper;

    public DesignationService(DesignationRepository repository, OrganizationMapper mapper) {
        super(repository);
        this.mapper = mapper;
    }

    @Override
    protected String resourceName() {
        return "Designation";
    }

    @Override
    protected Designation newEntity() {
        return new Designation();
    }

    @Override
    protected void apply(Designation entity, DesignationRequest request) {
        // code and name only
    }

    @Override
    protected MasterDataResponse toResponse(Designation entity) {
        return mapper.toMasterDataResponse(entity);
    }
}
