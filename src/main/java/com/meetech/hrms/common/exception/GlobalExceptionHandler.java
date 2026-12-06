package com.meetech.hrms.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.ConstraintViolationException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Converts every exception into the standard {@link ErrorResponse}. Stack traces and SQL errors
 * never reach the client; unexpected errors are logged with the trace id the client receives.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

    // ---------------------------------------------------------------- application exceptions

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException ex) {
        return build(ex.getHttpStatus(), ErrorResponse.of(ex.getErrorCode(), ex.getMessage(), ex.getFieldErrors()));
    }

    @ExceptionHandler(HrmsException.class)
    public ResponseEntity<ErrorResponse> handleHrms(HrmsException ex) {
        log.debug("Request rejected: errorCode={}, status={}", ex.getErrorCode(), ex.getHttpStatus().value());
        return build(ex.getHttpStatus(), ErrorResponse.of(ex.getErrorCode(), ex.getMessage()));
    }

    // ---------------------------------------------------------------- 400 – bad input

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return badRequest(ErrorCode.VALIDATION_FAILED, fieldErrors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> {
            String name = result.getMethodParameter().getParameterName();
            result.getResolvableErrors().forEach(error -> fieldErrors.putIfAbsent(name, error.getDefaultMessage()));
        });
        return badRequest(ErrorCode.VALIDATION_FAILED, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                fieldErrors.putIfAbsent(lastPathNode(violation.getPropertyPath().toString()), violation.getMessage()));
        return badRequest(ErrorCode.VALIDATION_FAILED, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return badRequest(ErrorCode.MALFORMED_REQUEST, Map.of());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class,
            PropertyReferenceException.class})
    public ResponseEntity<ErrorResponse> handleBadParameter(Exception ex) {
        return badRequest(ErrorCode.INVALID_PARAMETER, Map.of());
    }

    // ---------------------------------------------------------------- 401 / 403

    /** Thrown by {@code @PreAuthorize}. An anonymous caller gets 401, a logged-in one 403. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || trustResolver.isAnonymous(authentication)) {
            return handleAuthentication(null);
        }
        return build(HttpStatus.FORBIDDEN, ErrorResponse.of(ErrorCode.ACCESS_DENIED, ErrorCode.ACCESS_DENIED.defaultMessage()));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED,
                ErrorResponse.of(ErrorCode.UNAUTHENTICATED, ErrorCode.UNAUTHENTICATED.defaultMessage()));
    }

    // ---------------------------------------------------------------- 404 / 405 / 415

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex) {
        return simple(HttpStatus.NOT_FOUND, ErrorCode.ENDPOINT_NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return simple(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return simple(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE);
    }

    // ---------------------------------------------------------------- 409 – conflicts

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        log.info("Optimistic lock conflict: entity={}", ex.getPersistentClassName());
        return simple(HttpStatus.CONFLICT, ErrorCode.CONCURRENT_MODIFICATION);
    }

    /** DB constraint hit that the service did not check first. Details stay in the log only. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getClass().getSimpleName());
        return simple(HttpStatus.CONFLICT, ErrorCode.DATA_CONFLICT);
    }

    // ---------------------------------------------------------------- 500 – everything else

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        ErrorResponse body = ErrorResponse.of(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.defaultMessage());
        log.error("Unexpected error: traceId={}", body.traceId(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, body);
    }

    // ---------------------------------------------------------------- helpers

    private ResponseEntity<ErrorResponse> badRequest(ErrorCode code, Map<String, String> fieldErrors) {
        return build(HttpStatus.BAD_REQUEST, ErrorResponse.of(code, code.defaultMessage(), fieldErrors));
    }

    private ResponseEntity<ErrorResponse> simple(HttpStatus status, ErrorCode code) {
        return build(status, ErrorResponse.of(code, code.defaultMessage()));
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, ErrorResponse body) {
        return ResponseEntity.status(status).body(body);
    }

    /** "apply.request.toDate" → "toDate". */
    private static String lastPathNode(String path) {
        int dot = path.lastIndexOf('.');
        return dot >= 0 ? path.substring(dot + 1) : path;
    }
}
