package com.meetech.hrms.organization.controller;

import com.meetech.hrms.organization.dto.ShiftRequest;
import com.meetech.hrms.organization.dto.ShiftResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;
import com.meetech.hrms.organization.service.ShiftService;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Shifts")
@RestController
@RequestMapping("/api/v1/shifts")
@RequiredArgsConstructor
public class ShiftController extends AbstractMasterDataController<ShiftRequest, ShiftResponse> {

    private final ShiftService service;

    @Override
    protected AbstractMasterDataService<?, ShiftRequest, ShiftResponse> service() {
        return service;
    }

    @Override
    public String permissionModule() {
        return "shift";
    }

    /** The Weekly Offs form picks a shift. */
    @Override
    public String[] optionPermissions() {
        return withEmployeePages(viewPermission(), "weekly_off.view");
    }
}
