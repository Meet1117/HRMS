package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.DepartmentRequest;
import com.meetech.hrms.organization.dto.DepartmentResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.DepartmentService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Departments")
@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
public class DepartmentController extends AbstractMasterDataController<DepartmentRequest, DepartmentResponse> {

    private final DepartmentService service;

    @Override
    protected AbstractMasterDataService<?, DepartmentRequest, DepartmentResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "department";
    }
}
