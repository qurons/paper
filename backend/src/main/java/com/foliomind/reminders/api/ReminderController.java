package com.foliomind.reminders.api;

import com.foliomind.reminders.api.dto.CreateReminderRequest;
import com.foliomind.reminders.api.dto.ReminderDto;
import com.foliomind.reminders.application.ReminderService;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Reminder endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1/reminders")
public class ReminderController {

    private final ReminderService reminderService;
    private final CurrentUserProvider currentUser;

    public ReminderController(ReminderService reminderService, CurrentUserProvider currentUser) {
        this.reminderService = reminderService;
        this.currentUser = currentUser;
    }

    public record UpdateStatusRequest(@NotBlank String status) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReminderDto create(@Valid @RequestBody CreateReminderRequest request) {
        return reminderService.create(currentUser.requireUserId(), request);
    }

    @GetMapping
    public List<ReminderDto> list() {
        return reminderService.list(currentUser.requireUserId());
    }

    @PatchMapping("/{reminderId}")
    public ReminderDto update(@PathVariable UUID reminderId,
                              @Valid @RequestBody UpdateStatusRequest request) {
        return reminderService.updateStatus(currentUser.requireUserId(), reminderId, request.status());
    }

    @DeleteMapping("/{reminderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID reminderId) {
        reminderService.delete(currentUser.requireUserId(), reminderId);
    }
}
