package com.meetech.hrms.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import org.springframework.data.domain.Page;

/**
 * Standard success envelope: {@code { success, data, message }}, plus {@code page} for lists.
 *
 * @param <T> type of the payload
 */
public record ApiResponse<T>(
        boolean success,
        T data,
        @JsonInclude(JsonInclude.Include.NON_NULL) String message,
        @JsonInclude(JsonInclude.Include.NON_NULL) PageMeta page) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, null);
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    /** Paginated list: {@code data} holds the rows, {@code page} the paging info. */
    public static <T> ApiResponse<java.util.List<T>> page(Page<T> page) {
        return new ApiResponse<>(true, page.getContent(), null, PageMeta.from(page));
    }

    /** Paging info returned with every list. */
    public record PageMeta(int number, int size, long totalElements, int totalPages) {

        static PageMeta from(Page<?> page) {
            return new PageMeta(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }
}
