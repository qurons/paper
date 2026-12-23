package com.foliomind.intelligence.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Usage record for an AI/translation call (docs 12). Stores provider/model/prompt version and
 * token/cost estimates for quota + unit-economics, but never the sensitive prompt/context content.
 * {@code units} is 1 for a single AI call and the page count for a translation job.
 */
@Entity
@Table(name = "ai_interaction")
@Getter
@Setter
@NoArgsConstructor
public class AiInteractionEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false, updatable = false)
    private UUID ownerUserId;

    @Column(name = "interaction_type", nullable = false)
    private String interactionType;

    @Column(name = "model_provider")
    private String modelProvider;

    @Column(name = "model_name")
    private String modelName;

    @Column(name = "prompt_version")
    private String promptVersion;

    @Column(name = "input_token_count")
    private Integer inputTokenCount;

    @Column(name = "output_token_count")
    private Integer outputTokenCount;

    @Column(name = "cost_estimate")
    private BigDecimal costEstimate;

    @Column(name = "units")
    private Integer units;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = "SUCCESS";
        if (units == null) units = 1;
    }
}
