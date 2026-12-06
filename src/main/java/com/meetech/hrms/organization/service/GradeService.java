package com.meetech.hrms.organization.service;


import com.meetech.hrms.organization.dto.GradeRequest;
import com.meetech.hrms.organization.dto.GradeResponse;
import com.meetech.hrms.organization.entity.Grade;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.GradeRepository;

import org.springframework.stereotype.Service;

@Service
public class GradeService extends AbstractMasterDataService<Grade, GradeRequest, GradeResponse> {

    private final OrganizationMapper mapper;

    public GradeService(GradeRepository repository, OrganizationMapper mapper) {
        super(repository);
        this.mapper = mapper;
    }

    @Override
    protected String resourceName() {
        return "Grade";
    }

    @Override
    protected Grade newEntity() {
        return new Grade();
    }

    @Override
    protected void apply(Grade entity, GradeRequest request) {
        entity.setLevel(request.level());
    }

    @Override
    protected GradeResponse toResponse(Grade entity) {
        return mapper.toGradeResponse(entity);
    }
}
