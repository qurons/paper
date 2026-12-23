package com.foliomind.shared.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-user/IP/operation rate limits (docs 03 §7, 07 §6). In-memory fixed-window; move to Redis only
 * when horizontal scaling makes per-node limits insufficient.
 */
@ConfigurationProperties(prefix = "foliomind.rate-limit")
public record RateLimitProperties(boolean enabled, int generalPerMinute, int aiPerMinute) {
  public RateLimitProperties {
    if (generalPerMinute <= 0) generalPerMinute = 1000;
    if (aiPerMinute <= 0) aiPerMinute = 200;
  }
}
