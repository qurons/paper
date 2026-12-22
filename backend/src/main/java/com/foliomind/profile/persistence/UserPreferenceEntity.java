package com.foliomind.profile.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * User locale/timezone and preference JSON (docs 12). UI locale is kept separate from any
 * document translation target language (docs 29 §1).
 */
@Entity
@Table(name = "user_preference")
@Getter
@Setter
@NoArgsConstructor
public class UserPreferenceEntity {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "locale", nullable = false)
    private String locale;

    @Column(name = "timezone")
    private String timezone;

    @Column(name = "notification_preferences", columnDefinition = "text")
    private String notificationPreferences;

    @Column(name = "privacy_preferences", columnDefinition = "text")
    private String privacyPreferences;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
        if (locale == null || locale.isBlank()) {
            locale = "en";
        }
    }
}
