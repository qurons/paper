package com.foliomind.translation.application;

import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import com.foliomind.translation.TranslationProviderPort;
import com.foliomind.translation.api.dto.CreateTranslationRequest;
import com.foliomind.translation.api.dto.SegmentDto;
import com.foliomind.translation.api.dto.TranslationJobDto;
import com.foliomind.translation.api.dto.TranslationPageDto;
import com.foliomind.translation.domain.TranslationMode;
import com.foliomind.translation.domain.TranslationStatus;
import com.foliomind.translation.persistence.DerivedDocumentEntity;
import com.foliomind.translation.persistence.DerivedDocumentRepository;
import com.foliomind.translation.persistence.TranslationJobEntity;
import com.foliomind.translation.persistence.TranslationJobRepository;
import com.foliomind.translation.persistence.TranslationPageEntity;
import com.foliomind.translation.persistence.TranslationPageRepository;
import com.foliomind.translation.persistence.TranslationSegmentEntity;
import com.foliomind.translation.persistence.TranslationSegmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Document translation pipeline (docs 25 §4, SDD §6). Source document is immutable; output is a
 * derived artifact with lineage. Runs the deterministic stage sequence and surfaces page-level
 * warnings + review states. Requires TRANSLATION consent before sending text to a provider.
 *
 * <p>The foundation executes the pipeline inline for a single request; production moves it behind
 * the async worker + job idempotency (tracked in TASKS.md).
 */
@Service
public class TranslationService {

    private static final BigDecimal REVIEW_THRESHOLD = new BigDecimal("0.5000");
    private static final Duration DOWNLOAD_TTL = Duration.ofMinutes(5);

    private final DocumentRepository documentRepository;
    private final DocumentPageRepository sourcePageRepository;
    private final TranslationJobRepository jobRepository;
    private final TranslationPageRepository pageRepository;
    private final TranslationSegmentRepository segmentRepository;
    private final DerivedDocumentRepository derivedRepository;
    private final TranslationProviderPort provider;
    private final ConsentService consentService;
    private final ObjectStoragePort storage;
    private final com.foliomind.intelligence.application.MeteringService meteringService;

    public TranslationService(DocumentRepository documentRepository,
                              DocumentPageRepository sourcePageRepository,
                              TranslationJobRepository jobRepository,
                              TranslationPageRepository pageRepository,
                              TranslationSegmentRepository segmentRepository,
                              DerivedDocumentRepository derivedRepository,
                              TranslationProviderPort provider,
                              ConsentService consentService,
                              ObjectStoragePort storage,
                              com.foliomind.intelligence.application.MeteringService meteringService) {
        this.documentRepository = documentRepository;
        this.sourcePageRepository = sourcePageRepository;
        this.jobRepository = jobRepository;
        this.pageRepository = pageRepository;
        this.segmentRepository = segmentRepository;
        this.derivedRepository = derivedRepository;
        this.provider = provider;
        this.consentService = consentService;
        this.storage = storage;
        this.meteringService = meteringService;
    }

    @Transactional
    public TranslationJobDto createJob(UUID owner, UUID sourceDocumentId, CreateTranslationRequest req) {
        consentService.requireActive(owner, ConsentService.TRANSLATION);

        DocumentEntity doc = documentRepository.findByIdAndOwnerUserId(sourceDocumentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));
        if (!doc.getStatus().isProcessable()) {
            throw new ApiException(ErrorCode.INVALID_STATE_TRANSITION, 409,
                    "document must be READY to translate (current: " + doc.getStatus() + ")");
        }
        TranslationMode mode = parseMode(req.mode());

        List<DocumentPageEntity> sourcePages =
                sourcePageRepository.findByDocumentIdOrderByPageNumberAsc(sourceDocumentId);
        int pageCount = Math.max(1, sourcePages.size());
        meteringService.enforceTranslation(owner, pageCount);

        TranslationJobEntity job = new TranslationJobEntity();
        job.setOwnerId(owner);
        job.setSourceDocumentId(sourceDocumentId);
        job.setSourceVersionId(doc.getObjectVersion());
        job.setSourceLanguage(req.sourceLanguage() != null ? req.sourceLanguage() : docLanguage(doc));
        job.setTargetLanguage(req.targetLanguage());
        job.setMode(mode);
        job.setOptionsJson(req.optionsJson());
        job.setStatus(TranslationStatus.QUEUED);
        job.setIdempotencyKey("tr-" + sourceDocumentId + "-" + req.targetLanguage());
        jobRepository.save(job);

        runPipeline(job, sourcePages);
        meteringService.record(owner, com.foliomind.intelligence.domain.InteractionType.TRANSLATION,
                "mock", "mock-translate", "translate-v1", 0, 0, pageCount);
        return toJobDto(job);
    }

    private void runPipeline(TranslationJobEntity job, List<DocumentPageEntity> sourcePages) {
        advance(job, TranslationStatus.EXTRACTING, 15);

        advance(job, TranslationStatus.TRANSLATING, 45);
        Set<String> allWarnings = new LinkedHashSet<>();
        boolean needsReview = false;

        for (DocumentPageEntity sp : sourcePages) {
            TranslationPageEntity tp = new TranslationPageEntity();
            tp.setTranslationJobId(job.getId());
            tp.setPageNumber(sp.getPageNumber());

            TranslationProviderPort.TranslationResult result = provider.translate(
                    new TranslationProviderPort.TranslationRequest(
                            sp.getExtractedText(), job.getSourceLanguage(), job.getTargetLanguage(),
                            job.getMode().name(), List.of(), List.of()));

            BigDecimal confidence = result.confidence() == null ? null : BigDecimal.valueOf(result.confidence());
            List<String> pageWarnings = new ArrayList<>(result.warnings());
            boolean pageNeedsReview = confidence == null || confidence.compareTo(REVIEW_THRESHOLD) < 0;
            if (pageNeedsReview) {
                pageWarnings.add("low_ocr_confidence");
                needsReview = true;
            }
            allWarnings.addAll(pageWarnings);
            tp.setFidelityStatus(pageNeedsReview ? "NEEDS_REVIEW" : "OK");
            tp.setWarningsJson(toJsonArray(pageWarnings));
            tp.setPreviewObjectKey("translations/" + job.getId() + "/page-" + sp.getPageNumber() + ".png");
            pageRepository.save(tp);

            TranslationSegmentEntity seg = new TranslationSegmentEntity();
            seg.setTranslationPageId(tp.getId());
            seg.setSourceSegmentId("p" + sp.getPageNumber() + "-s0");
            seg.setSourceTextRef(sp.getExtractedText());
            seg.setTranslatedTextRef(result.translatedText());
            seg.setConfidence(confidence);
            seg.setReviewStatus(pageNeedsReview ? "PENDING" : "AUTO");
            segmentRepository.save(seg);
        }

        advance(job, TranslationStatus.RECONSTRUCTING, 75);
        advance(job, TranslationStatus.VALIDATING, 90);

        DerivedDocumentEntity derived = new DerivedDocumentEntity();
        derived.setSourceDocumentId(job.getSourceDocumentId());
        derived.setTranslationJobId(job.getId());
        derived.setObjectKey("translations/" + job.getId() + "/output.pdf");
        derived.setFormat("pdf");
        derivedRepository.save(derived);

        job.setStatus(needsReview ? TranslationStatus.REVIEW_REQUIRED : TranslationStatus.COMPLETED);
        job.setProgress(100);
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
    }

    @Transactional
    public TranslationJobDto correctSegment(UUID owner, UUID jobId, UUID segmentId, String newText) {
        requireJob(owner, jobId);
        List<TranslationSegmentEntity> found = segmentRepository.findInJob(jobId, segmentId);
        if (found.isEmpty()) {
            throw ApiException.notFound("segment");
        }
        TranslationSegmentEntity seg = found.get(0);
        seg.setTranslatedTextRef(newText);
        seg.setReviewStatus("CORRECTED");
        segmentRepository.save(seg);
        return toJobDto(requireJob(owner, jobId));
    }

    @Transactional
    public TranslationJobDto finalizeJob(UUID owner, UUID jobId) {
        TranslationJobEntity job = requireJob(owner, jobId);
        if (job.getStatus() == TranslationStatus.COMPLETED) {
            return toJobDto(job);
        }
        if (job.getStatus() != TranslationStatus.REVIEW_REQUIRED) {
            throw new ApiException(ErrorCode.INVALID_STATE_TRANSITION, 409,
                    "cannot finalize from " + job.getStatus());
        }
        boolean unresolved = pageRepository.findByTranslationJobIdOrderByPageNumberAsc(jobId).stream()
                .flatMap(p -> segmentRepository.findByTranslationPageId(p.getId()).stream())
                .anyMatch(s -> "PENDING".equals(s.getReviewStatus()));
        if (unresolved) {
            throw new ApiException(ErrorCode.CONFLICT, 409, "segments still need review");
        }
        job.setStatus(TranslationStatus.COMPLETED);
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
        return toJobDto(job);
    }

    @Transactional(readOnly = true)
    public TranslationJobDto get(UUID owner, UUID jobId) {
        return toJobDto(requireJob(owner, jobId));
    }

    @Transactional(readOnly = true)
    public List<TranslationPageDto> pages(UUID owner, UUID jobId) {
        requireJob(owner, jobId);
        return pageRepository.findByTranslationJobIdOrderByPageNumberAsc(jobId).stream()
                .map(p -> new TranslationPageDto(
                        p.getPageNumber(),
                        p.getFidelityStatus(),
                        fromJsonArray(p.getWarningsJson()),
                        segmentRepository.findByTranslationPageId(p.getId()).stream()
                                .map(s -> new SegmentDto(s.getId().toString(), s.getSourceTextRef(),
                                        s.getTranslatedTextRef(), s.getConfidence(), s.getReviewStatus()))
                                .toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ObjectStoragePort.PresignedUrl download(UUID owner, UUID jobId) {
        requireJob(owner, jobId);
        List<DerivedDocumentEntity> derived = derivedRepository.findByTranslationJobId(jobId);
        if (derived.isEmpty()) {
            throw ApiException.notFound("derived document");
        }
        return storage.generateDownloadUrl(derived.get(0).getObjectKey(), DOWNLOAD_TTL);
    }

    private TranslationJobEntity requireJob(UUID owner, UUID jobId) {
        return jobRepository.findByIdAndOwnerId(jobId, owner)
                .orElseThrow(() -> ApiException.notFound("translation job"));
    }

    private void advance(TranslationJobEntity job, TranslationStatus status, int progress) {
        job.setStatus(status);
        job.setProgress(progress);
        jobRepository.save(job);
    }

    private TranslationMode parseMode(String mode) {
        try {
            return TranslationMode.valueOf(mode);
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("mode", "must be one of LAYOUT_PRESERVING/BILINGUAL/TEXT_FIRST/SELECTED_TEXT");
        }
    }

    private String docLanguage(DocumentEntity doc) {
        return "en";
    }

    private TranslationJobDto toJobDto(TranslationJobEntity job) {
        List<String> warnings = pageRepository.findByTranslationJobIdOrderByPageNumberAsc(job.getId()).stream()
                .flatMap(p -> fromJsonArray(p.getWarningsJson()).stream())
                .distinct()
                .toList();
        return new TranslationJobDto(
                job.getId().toString(),
                job.getSourceDocumentId().toString(),
                job.getSourceLanguage(),
                job.getTargetLanguage(),
                job.getMode().name(),
                job.getStatus().name(),
                job.getProgress(),
                warnings);
    }

    private String toJsonArray(List<String> values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append('"').append(values.get(i).replace("\"", "")).append('"');
        }
        return sb.append("]").toString();
    }

    private List<String> fromJsonArray(String json) {
        if (json == null || json.isBlank() || json.equals("[]")) return List.of();
        String inner = json.replaceAll("^\\[|\\]$", "");
        if (inner.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        for (String part : inner.split(",")) {
            out.add(part.trim().replaceAll("^\"|\"$", ""));
        }
        return out;
    }
}
