package com.meetech.hrms.organization.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.meetech.hrms.common.exception.DuplicateResourceException;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.organization.dto.MasterDataRequest;
import com.meetech.hrms.organization.dto.MasterOptionResponse;
import com.meetech.hrms.organization.entity.MasterData;
import com.meetech.hrms.organization.repository.MasterDataRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

/**
 * List / get / create / update / activate / deactivate for a code + name master. Subclasses add
 * their own fields and checks in {@link #apply}. Masters are never deleted.
 *
 * @param <E> entity
 * @param <Q> create/update request
 * @param <R> response
 */
@Slf4j
@Transactional(readOnly = true)
public abstract class AbstractMasterDataService<E extends MasterData, Q extends MasterDataRequest, R> {

    private final MasterDataRepository<E> repository;

    protected AbstractMasterDataService(MasterDataRepository<E> repository) {
        this.repository = repository;
    }

    /** Shown in messages, e.g. "Branch". */
    protected abstract String resourceName();

    protected abstract E newEntity();

    /** Copies request fields onto the entity and checks them (throw ValidationException on bad input). */
    protected abstract void apply(E entity, Q request);

    protected abstract R toResponse(E entity);

    /** Associations to fetch together with the list (avoids N+1), e.g. "parent". */
    protected String[] listFetches() {
        return new String[0];
    }

    public Page<R> list(String search, Boolean active, Pageable pageable) {
        return repository.findAll(MasterDataSpecifications.matching(search, active, listFetches()), pageable)
                .map(this::toResponse);
    }

    /** Active masters by name, for drop-downs on other pages. */
    public List<MasterOptionResponse> options() {
        return repository.findAll(MasterDataSpecifications.matching(null, true, listFetches()), Sort.by("name"))
                .stream()
                .map(this::toOption)
                .toList();
    }

    /** Override to add extra option data (e.g. a shift's branch). */
    protected MasterOptionResponse toOption(E entity) {
        return new MasterOptionResponse(entity.getId(), entity.getCode(), entity.getName(), null);
    }

    public R get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public R create(Q request) {
        String code = MasterData.normalizeCode(request.code());
        if (repository.existsByCode(code)) {
            throw duplicate(code);
        }
        E entity = newEntity();
        entity.setCode(code);
        entity.setName(request.name().trim());
        apply(entity, request);
        E saved = repository.saveAndFlush(entity);
        log.info("{} created: id={}", resourceName(), saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public R update(Long id, Q request) {
        E entity = find(id);
        checkVersion(entity, request.version());
        String code = MasterData.normalizeCode(request.code());
        if (repository.existsByCodeAndIdNot(code, id)) {
            throw duplicate(code);
        }
        entity.setCode(code);
        entity.setName(request.name().trim());
        apply(entity, request);
        E saved = repository.saveAndFlush(entity);
        log.info("{} updated: id={}", resourceName(), id);
        return toResponse(saved);
    }

    @Transactional
    public R setActive(Long id, boolean active) {
        E entity = find(id);
        entity.setActive(active);
        E saved = repository.saveAndFlush(entity);
        log.info("{} {}: id={}", resourceName(), active ? "activated" : "deactivated", id);
        return toResponse(saved);
    }

    protected E find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(resourceName(), id));
    }

    protected static ValidationException fieldError(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }

    private void checkVersion(E entity, Long version) {
        if (version == null) {
            throw fieldError("version", "version is required when updating");
        }
        if (!Objects.equals(entity.getVersion(), version)) {
            throw new ObjectOptimisticLockingFailureException(entity.getClass(), entity.getId());
        }
    }

    private DuplicateResourceException duplicate(String code) {
        return new DuplicateResourceException(resourceName() + " code " + code + " is already used.");
    }
}
