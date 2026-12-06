package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.GradeRequest;
import com.meetech.hrms.organization.dto.GradeResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.GradeService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Grades")
@RestController
@RequestMapping("/api/v1/grades")
@RequiredArgsConstructor
public class GradeController extends AbstractMasterDataController<GradeRequest, GradeResponse> {

    private final GradeService service;

    @Override
    protected AbstractMasterDataService<?, GradeRequest, GradeResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "grade";
    }
}
