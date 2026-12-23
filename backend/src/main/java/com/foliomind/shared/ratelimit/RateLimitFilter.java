package com.foliomind.shared.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foliomind.shared.error.ErrorCode;
import com.foliomind.shared.error.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Enforces per-user/IP/operation rate limits (docs 03 §7, 07 §6). Runs after authentication so the
 * principal is available; falls back to client IP for unauthenticated calls. Expensive
 * AI/translation operations use a stricter bucket. Returns a stable 429 error envelope when
 * exceeded.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

  private static final Set<String> AI_MARKERS =
      Set.of("/assistant/", "/summaries", "/extract", "/translations");
  private static final long WINDOW_MILLIS = 60_000L;

  private final RateLimiter rateLimiter;
  private final RateLimitProperties properties;
  private final ObjectMapper objectMapper;

  public RateLimitFilter(
      RateLimiter rateLimiter, RateLimitProperties properties, ObjectMapper objectMapper) {
    this.rateLimiter = rateLimiter;
    this.properties = properties;
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String path = request.getRequestURI();
    if (!properties.enabled() || path == null || !path.startsWith("/api/")) {
      filterChain.doFilter(request, response);
      return;
    }

    boolean ai = AI_MARKERS.stream().anyMatch(path::contains);
    String key = identity(request) + "|" + (ai ? "ai" : "general");
    int limit = ai ? properties.aiPerMinute() : properties.generalPerMinute();

    if (!rateLimiter.tryAcquire(key, limit, WINDOW_MILLIS)) {
      response.setStatus(429);
      response.setContentType("application/json");
      ErrorResponse body =
          new ErrorResponse(
              ErrorCode.RATE_LIMITED.name(),
              "Rate limit exceeded. Please slow down.",
              MDC.get("correlationId"),
              Map.of("limit", limit, "window", "minute"));
      response.getWriter().write(objectMapper.writeValueAsString(body));
      return;
    }
    filterChain.doFilter(request, response);
  }

  private String identity(HttpServletRequest request) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
      if (auth.getPrincipal() instanceof Jwt jwt) {
        return "u:" + jwt.getSubject();
      }
      return "u:" + auth.getName();
    }
    return "ip:" + request.getRemoteAddr();
  }
}
