package com.foliomind.documents.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Join between a document and a tag (owner enforced via the document + tag). */
@Entity
@Table(name = "document_tag")
@Getter
@Setter
@NoArgsConstructor
public class DocumentTagEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "document_id", nullable = false, updatable = false)
    private UUID documentId;

    @Column(name = "tag_id", nullable = false, updatable = false)
    private UUID tagId;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
    }
}
