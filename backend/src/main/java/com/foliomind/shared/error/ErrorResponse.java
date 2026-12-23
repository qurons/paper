package com.foliomind.shared.error;

import java.util.Map;

/**
 * Stable error envelope returned by every failing endpoint (API spec §1):
 *
 * <pre>{ "code": "...", "message": "...", "correlationId": "...", "details": {...} }</pre>
 */
public record ErrorResponse(
    String code, String message, String correlationId, Map<String, Object> details) {}
