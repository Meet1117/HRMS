package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.EmploymentTypeRequest;
import com.meetech.hrms.organization.dto.MasterDataResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.EmploymentTypeService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Employment types")
@RestController
@RequestMapping("/api/v1/employment-types")
@RequiredArgsConstructor
public class EmploymentTypeController extends AbstractMasterDataController<EmploymentTypeRequest, MasterDataResponse> {

    private final EmploymentTypeService service;

    @Override
    protected AbstractMasterDataService<?, EmploymentTypeRequest, MasterDataResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "employment_type";
    }
}
