package com.foliomind.documents.application;

import com.foliomind.documents.api.dto.TagDto;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.documents.persistence.DocumentTagEntity;
import com.foliomind.documents.persistence.DocumentTagRepository;
import com.foliomind.documents.persistence.TagEntity;
import com.foliomind.documents.persistence.TagRepository;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Document tagging (FR-005). Tags are owner-scoped and unique per owner by name (case-insensitive).
 * Adding a tag to a document the caller does not own is rejected.
 */
@Service
public class TagService {

    private final DocumentRepository documentRepository;
    private final TagRepository tagRepository;
    private final DocumentTagRepository documentTagRepository;

    public TagService(DocumentRepository documentRepository,
                      TagRepository tagRepository,
                      DocumentTagRepository documentTagRepository) {
        this.documentRepository = documentRepository;
        this.tagRepository = tagRepository;
        this.documentTagRepository = documentTagRepository;
    }

    @Transactional
    public List<TagDto> addTag(UUID owner, UUID documentId, String rawName) {
        requireOwned(owner, documentId);
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty() || name.length() > 64) {
            throw ApiException.validation("name", "tag name must be 1-64 characters");
        }

        TagEntity tag = tagRepository.findByOwnerUserIdAndNameIgnoreCase(owner, name)
                .orElseGet(() -> {
                    TagEntity t = new TagEntity();
                    t.setOwnerUserId(owner);
                    t.setName(name);
                    return tagRepository.save(t);
                });

        if (!documentTagRepository.existsByDocumentIdAndTagId(documentId, tag.getId())) {
            DocumentTagEntity link = new DocumentTagEntity();
            link.setDocumentId(documentId);
            link.setTagId(tag.getId());
            documentTagRepository.save(link);
        }
        return tagsForDocument(owner, documentId);
    }

    @Transactional
    public void removeTag(UUID owner, UUID documentId, UUID tagId) {
        requireOwned(owner, documentId);
        tagRepository.findByIdAndOwnerUserId(tagId, owner)
                .orElseThrow(() -> ApiException.notFound("tag"));
        documentTagRepository.deleteByDocumentIdAndTagId(documentId, tagId);
    }

    @Transactional(readOnly = true)
    public List<TagDto> tagsForDocument(UUID owner, UUID documentId) {
        requireOwned(owner, documentId);
        return documentTagRepository.findTagsForDocument(documentId, owner).stream()
                .map(t -> new TagDto(t.getId().toString(), t.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TagDto> listOwnerTags(UUID owner) {
        return tagRepository.findByOwnerUserId(owner).stream()
                .map(t -> new TagDto(t.getId().toString(), t.getName()))
                .toList();
    }

    /** Document ids owned by the user that carry the given tag name (for list filtering). */
    @Transactional(readOnly = true)
    public List<UUID> documentIdsForTag(UUID owner, String tagName) {
        return tagRepository.findByOwnerUserIdAndNameIgnoreCase(owner, tagName.trim())
                .map(tag -> documentTagRepository.findByTagId(tag.getId()).stream()
                        .map(DocumentTagEntity::getDocumentId).toList())
                .orElseGet(List::of);
    }

    private void requireOwned(UUID owner, UUID documentId) {
        documentRepository.findByIdAndOwnerUserId(documentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));
    }
}
