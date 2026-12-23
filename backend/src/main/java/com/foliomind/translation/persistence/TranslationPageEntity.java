package com.foliomind.translation.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Per-page translation result with fidelity status and warnings (docs 25 §7). */
@Entity
@Table(name = "translation_page")
@Getter
@Setter
@NoArgsConstructor
public class TranslationPageEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "translation_job_id", nullable = false, updatable = false)
    private UUID translationJobId;

    @Column(name = "page_number", nullable = false)
    private int pageNumber;

    @Column(name = "fidelity_status")
    private String fidelityStatus;

    @Column(name = "warnings_json", columnDefinition = "text")
    private String warningsJson;

    @Column(name = "preview_object_key")
    private String previewObjectKey;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
    }
}
