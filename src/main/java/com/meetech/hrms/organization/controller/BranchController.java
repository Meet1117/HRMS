package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.BranchRequest;
import com.meetech.hrms.organization.dto.BranchResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.BranchService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Branches")
@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
public class BranchController extends AbstractMasterDataController<BranchRequest, BranchResponse> {

    private final BranchService service;

    @Override
    protected AbstractMasterDataService<?, BranchRequest, BranchResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "branch";
    }

    /** The Shifts and Weekly Offs forms pick a branch. */
    @Override
    public String[] optionPermissions() {
        return withEmployeePages(viewPermission(), "shift.view", "weekly_off.view");
    }
}
