package com.meetech.hrms.organization.service;

import java.util.HashSet;
import java.util.Set;

import com.meetech.hrms.organization.dto.DepartmentRequest;
import com.meetech.hrms.organization.dto.DepartmentResponse;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.mapper.OrganizationMapper;
import com.meetech.hrms.organization.repository.DepartmentRepository;

import org.springframework.stereotype.Service;

@Service
public class DepartmentService extends AbstractMasterDataService<Department, DepartmentRequest, DepartmentResponse> {

    private final OrganizationMapper mapper;

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository repository, OrganizationMapper mapper) {
        super(repository);
        this.mapper = mapper;
        this.departmentRepository = repository;
    }

    @Override
    protected String resourceName() {
        return "Department";
    }

    @Override
    protected Department newEntity() {
        return new Department();
    }

    @Override
    protected String[] listFetches() {
        return new String[] {"parent"};
    }

    /** Sets the parent and refuses loops (a department under itself or under one of its children). */
    @Override
    protected void apply(Department entity, DepartmentRequest request) {
        if (request.parentDepartmentId() == null) {
            entity.setParent(null);
            return;
        }
        Department parent = departmentRepository.findById(request.parentDepartmentId())
                .orElseThrow(() -> fieldError("parentDepartmentId", "Parent department not found"));
        if (wouldCreateCycle(entity, parent)) {
            throw fieldError("parentDepartmentId", "A department can't sit under itself or one of its sub-departments.");
        }
        if (!parent.isActive() && !parent.equals(entity.getParent())) {
            throw fieldError("parentDepartmentId", "Choose an active parent department.");
        }
        entity.setParent(parent);
    }

    @Override
    protected DepartmentResponse toResponse(Department entity) {
        return mapper.toDepartmentResponse(entity);
    }

    /** Walks up from the new parent; reaching the department itself means a loop. */
    static boolean wouldCreateCycle(Department department, Department newParent) {
        if (department.getId() == null) {
            return false;                                   // a new department has no children yet
        }
        Set<Long> visited = new HashSet<>();
        for (Department node = newParent; node != null; node = node.getParent()) {
            if (department.getId().equals(node.getId()) || !visited.add(node.getId())) {
                return true;
            }
        }
        return false;
    }
}
