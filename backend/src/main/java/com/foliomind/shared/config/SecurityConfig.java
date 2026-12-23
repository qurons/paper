package com.foliomind.shared.config;

import com.foliomind.shared.idempotency.IdempotencyFilter;
import com.foliomind.shared.ratelimit.RateLimitFilter;
import com.foliomind.shared.security.TokenRevocationFilter;
import com.foliomind.shared.web.CorrelationIdFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security OAuth2/OIDC resource server (docs 03, 13). Stateless; every /api/** route
 * requires a valid bearer token. Ownership is enforced in the service layer on top of
 * authentication. Revoked (logged-out) tokens are rejected by {@link TokenRevocationFilter}.
 */
@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain filterChain(
      HttpSecurity http,
      CorrelationIdFilter correlationIdFilter,
      TokenRevocationFilter tokenRevocationFilter,
      RateLimitFilter rateLimitFilter,
      IdempotencyFilter idempotencyFilter)
      throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info")
                    .permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                    .permitAll()
                    .requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .permitAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
        .addFilterBefore(correlationIdFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(tokenRevocationFilter, BearerTokenAuthenticationFilter.class)
        .addFilterAfter(rateLimitFilter, TokenRevocationFilter.class)
        .addFilterAfter(idempotencyFilter, RateLimitFilter.class);
    return http.build();
  }
}
