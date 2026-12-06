package com.meetech.hrms.employee.dto;

/** A full sensitive value, returned only to permitted users and logged. */
public record RevealResponse(String field, String value) {

    @Override
    public String toString() {
        return "RevealResponse[field=" + field + ", value=***]";
    }
}
