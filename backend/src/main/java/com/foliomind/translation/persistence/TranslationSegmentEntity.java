package com.foliomind.translation.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** Segment-level source/target pair with confidence and review status (docs 25 §7). */
@Entity
@Table(name = "translation_segment")
@Getter
@Setter
@NoArgsConstructor
public class TranslationSegmentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "translation_page_id", nullable = false, updatable = false)
    private UUID translationPageId;

    @Column(name = "source_segment_id")
    private String sourceSegmentId;

    @Column(name = "source_text_ref", columnDefinition = "text")
    private String sourceTextRef;

    @Column(name = "translated_text_ref", columnDefinition = "text")
    private String translatedTextRef;

    @Column(name = "confidence")
    private BigDecimal confidence;

    @Column(name = "review_status")
    private String reviewStatus;

    @Column(name = "bbox_json", columnDefinition = "text")
    private String bboxJson;

    @Column(name = "style_json", columnDefinition = "text")
    private String styleJson;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (reviewStatus == null) reviewStatus = "AUTO";
    }
}
