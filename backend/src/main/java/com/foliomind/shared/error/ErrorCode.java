package com.foliomind.shared.error;

/**
 * Stable machine-readable error codes (SDD §6). Never expose internal stack traces or
 * provider secrets to clients; the handler maps these to a safe envelope.
 */
public enum ErrorCode {
    VALIDATION_ERROR,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    UNSUPPORTED_FILE,
    FILE_TOO_LARGE,
    INVALID_STATE_TRANSITION,
    CONSENT_REQUIRED,
    QUOTA_EXCEEDED,
    INSUFFICIENT_EVIDENCE,
    PROVIDER_ERROR,
    INTERNAL_ERROR
}
