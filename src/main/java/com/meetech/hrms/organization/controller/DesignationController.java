package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.DesignationRequest;
import com.meetech.hrms.organization.dto.MasterDataResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.DesignationService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Designations")
@RestController
@RequestMapping("/api/v1/designations")
@RequiredArgsConstructor
public class DesignationController extends AbstractMasterDataController<DesignationRequest, MasterDataResponse> {

    private final DesignationService service;

    @Override
    protected AbstractMasterDataService<?, DesignationRequest, MasterDataResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "designation";
    }
}
