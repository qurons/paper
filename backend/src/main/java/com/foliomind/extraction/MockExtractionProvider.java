package com.foliomind.extraction;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Deterministic heuristic extractor (ADR-005). Extracts dates, amounts, parties, document type and
 * identifiers with a confidence score and a page/evidence reference. Replaceable by an LLM-based
 * adapter behind the same port once benchmarked. Never fabricates values absent from the text.
 */
@Component
public class MockExtractionProvider implements ExtractionProviderPort {

  private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
  private static final Pattern SLASH_DATE = Pattern.compile("\\d{1,2}/\\d{1,2}/\\d{4}");
  private static final Pattern AMOUNT =
      Pattern.compile(
          "([$€£]\\s?\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?)|(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?\\s?(?:USD|EUR|GBP|UZS))");
  private static final String NAME = "[A-Z][A-Za-z&'-]+(?:\\s+[A-Z][A-Za-z&'-]+){0,2}";
  private static final Pattern BETWEEN_PARTIES =
      Pattern.compile("\\b[Bb]etween\\s+(" + NAME + ")\\s+and\\s+(" + NAME + ")");
  private static final Pattern PARTY_LABEL =
      Pattern.compile("\\b[Pp]art(y|ies)\\s*:\\s*(" + NAME + ")");
  private static final Pattern IDENTIFIER = Pattern.compile("\\b[A-Z]{2,4}-\\d{3,}\\b");

  private static final Map<String, String> DOC_TYPES = new LinkedHashMap<>();

  static {
    DOC_TYPES.put("invoice", "INVOICE");
    DOC_TYPES.put("warranty", "WARRANTY");
    DOC_TYPES.put("receipt", "RECEIPT");
    DOC_TYPES.put("contract", "CONTRACT");
    DOC_TYPES.put("agreement", "CONTRACT");
    DOC_TYPES.put("passport", "IDENTITY");
  }

  @Override
  public List<ExtractedCandidate> extract(String pageText, int pageNumber) {
    List<ExtractedCandidate> out = new ArrayList<>();
    if (pageText == null || pageText.isBlank()) {
      return out;
    }

    Matcher iso = ISO_DATE.matcher(pageText);
    while (iso.find()) {
      String raw = iso.group();
      out.add(
          new ExtractedCandidate(
              EntityType.DATE,
              normalizeIso(raw),
              raw,
              0.95,
              pageNumber,
              context(pageText, iso.start(), iso.end())));
    }
    Matcher slash = SLASH_DATE.matcher(pageText);
    while (slash.find()) {
      String raw = slash.group();
      out.add(
          new ExtractedCandidate(
              EntityType.DATE,
              normalizeSlash(raw),
              raw,
              0.80,
              pageNumber,
              context(pageText, slash.start(), slash.end())));
    }
    Matcher amount = AMOUNT.matcher(pageText);
    while (amount.find()) {
      String raw = amount.group() != null ? amount.group().trim() : amount.group();
      out.add(
          new ExtractedCandidate(
              EntityType.AMOUNT,
              normalizeAmount(raw),
              raw,
              0.85,
              pageNumber,
              context(pageText, amount.start(), amount.end())));
    }
    Matcher between = BETWEEN_PARTIES.matcher(pageText);
    while (between.find()) {
      addParty(out, between.group(1), pageNumber, pageText, between.start(1), between.end(1));
      addParty(out, between.group(2), pageNumber, pageText, between.start(2), between.end(2));
    }
    Matcher pl = PARTY_LABEL.matcher(pageText);
    while (pl.find()) {
      addParty(out, pl.group(2), pageNumber, pageText, pl.start(2), pl.end(2));
    }
    Matcher id = IDENTIFIER.matcher(pageText);
    while (id.find()) {
      String raw = id.group();
      out.add(
          new ExtractedCandidate(
              EntityType.IDENTIFIER,
              raw,
              raw,
              0.75,
              pageNumber,
              context(pageText, id.start(), id.end())));
    }

    String lower = pageText.toLowerCase(Locale.ROOT);
    for (Map.Entry<String, String> e : DOC_TYPES.entrySet()) {
      int idx = lower.indexOf(e.getKey());
      if (idx >= 0) {
        out.add(
            new ExtractedCandidate(
                EntityType.DOCUMENT_TYPE,
                e.getValue(),
                e.getKey(),
                0.80,
                pageNumber,
                context(pageText, idx, idx + e.getKey().length())));
        break;
      }
    }
    return out;
  }

  private void addParty(
      List<ExtractedCandidate> out, String name, int page, String text, int start, int end) {
    String trimmed = name.trim().replaceAll("[.,;:\\s]+$", "").trim();
    if (trimmed.length() < 2) return;
    out.add(
        new ExtractedCandidate(
            EntityType.PARTY, trimmed, trimmed, 0.70, page, context(text, start, end)));
  }

  private String normalizeIso(String raw) {
    try {
      return LocalDate.parse(raw).toString();
    } catch (Exception e) {
      return raw;
    }
  }

  private String normalizeSlash(String raw) {
    try {
      String[] p = raw.split("/");
      if (p.length == 3) {
        int day = Integer.parseInt(p[0]);
        int month = Integer.parseInt(p[1]);
        int year = Integer.parseInt(p[2]);
        return LocalDate.of(year, month, day).format(DateTimeFormatter.ISO_LOCAL_DATE);
      }
    } catch (Exception ignored) {
      // fall through
    }
    return raw;
  }

  private String normalizeAmount(String raw) {
    return raw.replaceAll("[^0-9.]", "");
  }

  private String context(String text, int start, int end) {
    int from = Math.max(0, start - 40);
    int to = Math.min(text.length(), end + 40);
    return text.substring(from, to).trim();
  }
}
