package com.foliomind.shared.idempotency;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Idempotency for mutation endpoints (SDD §4, docs 11 §5). When a request carries an {@code
 * Idempotency-Key} header, the first response is cached (per owner+method+path+key) and replayed on
 * retry, preventing duplicate side effects (e.g. duplicate upload-completion or billing
 * verification). No-op when the header is absent, so it is fully opt-in.
 */
@Component
public class IdempotencyFilter extends OncePerRequestFilter {

  private static final Set<String> MUTATIONS = Set.of("POST", "PATCH", "DELETE", "PUT");
  private static final String HEADER = "Idempotency-Key";

  private final IdempotencyRecordRepository repository;

  public IdempotencyFilter(IdempotencyRecordRepository repository) {
    this.repository = repository;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String key = request.getHeader(HEADER);
    String path = request.getRequestURI();
    if (key == null
        || key.isBlank()
        || path == null
        || !path.startsWith("/api/")
        || !MUTATIONS.contains(request.getMethod().toUpperCase())) {
      filterChain.doFilter(request, response);
      return;
    }

    String owner = identity(request);
    String id = owner + "|" + request.getMethod() + "|" + path + "|" + key;

    var cached = repository.findById(id);
    if (cached.isPresent()) {
      IdempotencyRecord r = cached.get();
      response.setStatus(r.getStatus());
      if (r.getContentType() != null) response.setContentType(r.getContentType());
      if (r.getBody() != null) {
        response.getOutputStream().write(r.getBody().getBytes(StandardCharsets.UTF_8));
      }
      return;
    }

    ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(response);
    filterChain.doFilter(request, wrapper);

    IdempotencyRecord record = new IdempotencyRecord();
    record.setId(id);
    record.setOwner(owner);
    record.setMethod(request.getMethod());
    record.setPath(path);
    record.setStatus(wrapper.getStatus());
    record.setContentType(wrapper.getContentType());
    record.setBody(new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8));
    repository.save(record);

    wrapper.copyBodyToResponse();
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
