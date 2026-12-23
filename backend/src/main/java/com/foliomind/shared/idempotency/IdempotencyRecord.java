package com.foliomind.shared.idempotency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cached response for an idempotent mutation, keyed by owner + method + path + Idempotency-Key. */
@Entity
@Table(name = "idempotency_record")
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRecord {

  @Id
  @Column(name = "id", nullable = false, updatable = false, length = 512)
  private String id;

  @Column(name = "owner", nullable = false)
  private String owner;

  @Column(name = "method", nullable = false)
  private String method;

  @Column(name = "path", nullable = false)
  private String path;

  @Column(name = "status", nullable = false)
  private int status;

  @Column(name = "content_type")
  private String contentType;

  @Column(name = "body", columnDefinition = "text")
  private String body;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }
}
