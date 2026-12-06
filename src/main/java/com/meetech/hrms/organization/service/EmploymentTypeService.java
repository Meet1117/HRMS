package com.meetech.hrms.organization.service;


import com.meetech.hrms.organization.dto.EmploymentTypeRequest;
import com.meetech.hrms.organization.dto.MasterDataResponse;
import com.meetech.hrms.organization.entity.EmploymentType;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.EmploymentTypeRepository;

import org.springframework.stereotype.Service;

@Service
public class EmploymentTypeService extends AbstractMasterDataService<EmploymentType, EmploymentTypeRequest, MasterDataResponse> {

    private final OrganizationMapper mapper;

    public EmploymentTypeService(EmploymentTypeRepository repository, OrganizationMapper mapper) {
        super(repository);
        this.mapper = mapper;
    }

    @Override
    protected String resourceName() {
        return "Employment type";
    }

    @Override
    protected EmploymentType newEntity() {
        return new EmploymentType();
    }

    @Override
    protected void apply(EmploymentType entity, EmploymentTypeRequest request) {
        // code and name only
    }

    @Override
    protected MasterDataResponse toResponse(EmploymentType entity) {
        return mapper.toMasterDataResponse(entity);
    }
}
