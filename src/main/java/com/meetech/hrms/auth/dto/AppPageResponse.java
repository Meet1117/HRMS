package com.meetech.hrms.auth.dto;

/** A page of the software menu that a Setup role can allow (grouped like the sidebar). */
public record AppPageResponse(String code, String name, String menuGroup) {
}
