package com.foliomind.intelligence.api;

import com.foliomind.intelligence.application.AssistantService;
import com.foliomind.intelligence.api.dto.AskRequest;
import com.foliomind.intelligence.api.dto.AskResponse;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Assistant endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {

    private final AssistantService assistantService;
    private final CurrentUserProvider currentUser;

    public AssistantController(AssistantService assistantService, CurrentUserProvider currentUser) {
        this.assistantService = assistantService;
        this.currentUser = currentUser;
    }

    @PostMapping("/answers")
    public AskResponse answer(@Valid @RequestBody AskRequest request) {
        return assistantService.ask(currentUser.requireUserId(), request.documentIds(), request.question());
    }
}
