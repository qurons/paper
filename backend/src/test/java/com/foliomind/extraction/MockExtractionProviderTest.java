package com.foliomind.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MockExtractionProviderTest {

  private final ExtractionProviderPort provider = new MockExtractionProvider();

  @Test
  void extractsDatesAmountsPartiesTypeAndIdentifier() {
    String text =
        "Invoice INV-2045 between Acme Corp and Jane Doe. Total $1,200.00. Valid 2026-05-01.";
    List<ExtractionProviderPort.ExtractedCandidate> results = provider.extract(text, 3);

    assertThat(results)
        .allSatisfy(
            c -> {
              assertThat(c.pageNumber()).isEqualTo(3);
              assertThat(c.evidenceText()).isNotBlank();
              assertThat(c.confidence()).isGreaterThan(0.0);
            });

    assertThat(results)
        .anyMatch(
            c -> c.entityType() == EntityType.DATE && "2026-05-01".equals(c.normalizedValue()));
    assertThat(results)
        .anyMatch(
            c -> c.entityType() == EntityType.AMOUNT && "1200.00".equals(c.normalizedValue()));
    assertThat(results)
        .anyMatch(
            c -> c.entityType() == EntityType.PARTY && "Acme Corp".equals(c.normalizedValue()));
    assertThat(results)
        .anyMatch(
            c -> c.entityType() == EntityType.PARTY && "Jane Doe".equals(c.normalizedValue()));
    assertThat(results)
        .anyMatch(
            c ->
                c.entityType() == EntityType.DOCUMENT_TYPE
                    && "INVOICE".equals(c.normalizedValue()));
    assertThat(results)
        .anyMatch(
            c -> c.entityType() == EntityType.IDENTIFIER && "INV-2045".equals(c.normalizedValue()));
  }

  @Test
  void emptyOrBlankTextYieldsNothing() {
    assertThat(provider.extract(null, 1)).isEmpty();
    assertThat(provider.extract("   ", 1)).isEmpty();
  }
}
