package com.foliomind.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI provider selection + credentials (ADR-005: providers are replaceable). When {@code
 * foliomind.ai.provider=google} the real Google adapters (Gemini/Vision/Translation) are used;
 * otherwise the deterministic mock adapters run (default, so tests/CI need no keys).
 */
@ConfigurationProperties(prefix = "foliomind.ai")
public record AiProviderProperties(
    String provider,
    String apiKey,
    String geminiModel,
    String visionEndpoint,
    String translateEndpoint,
    String geminiEndpoint) {

  public AiProviderProperties {
    if (provider == null || provider.isBlank()) provider = "mock";
    if (geminiModel == null || geminiModel.isBlank()) geminiModel = "gemini-1.5-flash";
    if (geminiEndpoint == null || geminiEndpoint.isBlank())
      geminiEndpoint = "https://generativelanguage.googleapis.com";
    if (visionEndpoint == null || visionEndpoint.isBlank())
      visionEndpoint = "https://vision.googleapis.com";
    if (translateEndpoint == null || translateEndpoint.isBlank())
      translateEndpoint = "https://translation.googleapis.com";
  }

  public boolean google() {
    return "google".equalsIgnoreCase(provider);
  }
}
