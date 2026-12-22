package com.foliomind.shared.error;

import java.util.Map;

/**
 * Application exception carrying a stable {@link ErrorCode} and an optional safe detail map.
 * Thrown by domain/application layers and translated by {@link GlobalExceptionHandler}.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final int httpStatus;
    private final Map<String, Object> details;

    public ApiException(ErrorCode code, int httpStatus, String message) {
        this(code, httpStatus, message, Map.of());
    }

    public ApiException(ErrorCode code, int httpStatus, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
        this.details = details == null ? Map.of() : details;
    }

    public ErrorCode getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public Map<String, Object> getDetails() {
        return details;
    }

    public static ApiException notFound(String what) {
        return new ApiException(ErrorCode.NOT_FOUND, 404, what + " not found");
    }

    public static ApiException forbidden(String reason) {
        return new ApiException(ErrorCode.FORBIDDEN, 403, reason);
    }

    public static ApiException conflict(String message) {
        return new ApiException(ErrorCode.CONFLICT, 409, message);
    }

    public static ApiException validation(String field, String message) {
        return new ApiException(ErrorCode.VALIDATION_ERROR, 400, message, Map.of("field", field));
    }
}
