package com.foliomind.intelligence.api;

import com.foliomind.intelligence.application.MeteringService;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Usage transparency endpoint (FR-014): current-period usage vs. tier limits. */
@RestController
@RequestMapping("/api/v1/me")
public class UsageController {

    private final MeteringService meteringService;
    private final CurrentUserProvider currentUser;

    public UsageController(MeteringService meteringService, CurrentUserProvider currentUser) {
        this.meteringService = meteringService;
        this.currentUser = currentUser;
    }

    @GetMapping("/usage")
    public Map<String, Object> usage() {
        return meteringService.usageSnapshot(currentUser.requireUserId());
    }
}
