package com.meetech.hrms.organization.service;


import com.meetech.hrms.organization.dto.MasterOptionResponse;
import com.meetech.hrms.organization.dto.ShiftRequest;
import com.meetech.hrms.organization.dto.ShiftResponse;
import com.meetech.hrms.organization.entity.Shift;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.BranchRepository;
import com.meetech.hrms.organization.repository.ShiftRepository;
import com.meetech.hrms.organization.entity.Branch;

import org.springframework.stereotype.Service;

@Service
public class ShiftService extends AbstractMasterDataService<Shift, ShiftRequest, ShiftResponse> {

    private final OrganizationMapper mapper;

    private final BranchRepository branchRepository;

    public ShiftService(ShiftRepository repository, OrganizationMapper mapper, BranchRepository branchRepository) {
        super(repository);
        this.mapper = mapper;
        this.branchRepository = branchRepository;
    }

    @Override
    protected String resourceName() {
        return "Shift";
    }

    @Override
    protected Shift newEntity() {
        return new Shift();
    }

    @Override
    protected String[] listFetches() {
        return new String[] {"branch"};
    }

    /** Weekly-off form needs each shift's branch to offer only the shifts usable in a branch. */
    @Override
    protected MasterOptionResponse toOption(Shift entity) {
        return new MasterOptionResponse(entity.getId(), entity.getCode(), entity.getName(),
                entity.getBranch() == null ? null : entity.getBranch().getId());
    }

    /**
     * Times and minutes must be consistent. These are sanity checks, not HR policy:
     * half day &lt; full day ≤ shift length, grace &lt; shift length. Night shifts are detected from
     * the times – nobody ticks a box that could contradict them.
     */
    @Override
    protected void apply(Shift entity, ShiftRequest request) {
        if (request.startTime().equals(request.endTime())) {
            throw fieldError("endTime", "End time must differ from start time.");
        }
        int duration = ShiftTimeResolver.durationMinutes(request.startTime(), request.endTime());
        if (request.fullDayMinutes() > duration) {
            throw fieldError("fullDayMinutes", "Full day can't be longer than the shift (" + duration + " min).");
        }
        if (request.halfDayMinutes() >= request.fullDayMinutes()) {
            throw fieldError("halfDayMinutes", "Half day must be shorter than full day.");
        }
        if (request.graceMinutes() >= duration) {
            throw fieldError("graceMinutes", "Grace must be shorter than the shift.");
        }
        entity.setBranch(branchFor(request.branchId(), entity));
        entity.setStartTime(request.startTime());
        entity.setEndTime(request.endTime());
        entity.setCrossesMidnight(ShiftTimeResolver.crossesMidnight(request.startTime(), request.endTime()));
        entity.setGraceMinutes(request.graceMinutes());
        entity.setFullDayMinutes(request.fullDayMinutes());
        entity.setHalfDayMinutes(request.halfDayMinutes());
    }

    @Override
    protected ShiftResponse toResponse(Shift entity) {
        return mapper.toShiftResponse(entity);
    }

    private Branch branchFor(Long branchId, Shift entity) {
        if (branchId == null) {
            return null;
        }
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> fieldError("branchId", "Branch not found"));
        boolean unchanged = entity.getBranch() != null && branchId.equals(entity.getBranch().getId());
        if (!branch.isActive() && !unchanged) {
            throw fieldError("branchId", "Choose an active branch.");
        }
        return branch;
    }
}
