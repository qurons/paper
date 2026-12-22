package com.foliomind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * FolioMind backend entry point.
 *
 * <p>Modular monolith (ADR-002): one deployable with strict package/module boundaries.
 * Each module owns its domain, application services, persistence adapters and public
 * internal interfaces. Cross-module repository access is avoided.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
@EnableScheduling
public class FolioMindApplication {

    public static void main(String[] args) {
        SpringApplication.run(FolioMindApplication.class, args);
    }
}
