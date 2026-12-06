package com.meetech.hrms.organization.dto;

/** What every master create/update request carries. {@code version} is required on update. */
public interface MasterDataRequest {

    String code();

    String name();

    Long version();
}
