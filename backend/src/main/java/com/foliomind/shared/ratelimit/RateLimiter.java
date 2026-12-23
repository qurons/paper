package com.foliomind.shared.ratelimit;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Component;

/** Simple in-memory fixed-window rate limiter keyed by an opaque string. */
@Component
public class RateLimiter {

  private record Window(int count, long windowStartMillis) {}

  private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

  /**
   * @return true if the request is allowed, false if the limit for {@code key} is exceeded.
   */
  public boolean tryAcquire(String key, int limit, long windowMillis) {
    long now = System.currentTimeMillis();
    AtomicBoolean allowed = new AtomicBoolean(false);
    windows.compute(
        key,
        (k, current) -> {
          if (current == null || now - current.windowStartMillis() > windowMillis) {
            allowed.set(true);
            return new Window(1, now);
          }
          if (current.count() < limit) {
            allowed.set(true);
            return new Window(current.count() + 1, current.windowStartMillis());
          }
          allowed.set(false);
          return current;
        });
    return allowed.get();
  }

  public void reset() {
    windows.clear();
  }
}
