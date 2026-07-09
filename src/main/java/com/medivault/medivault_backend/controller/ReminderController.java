package com.medivault.medivault_backend.controller;

import com.medivault.medivault_backend.dto.request.ReminderRequest;
import com.medivault.medivault_backend.dto.response.ReminderResponse;
import com.medivault.medivault_backend.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    // Add a reminder to a specific medicine
    @PostMapping("/api/medicines/{medicineId}/reminders")
    public ResponseEntity<ReminderResponse> addReminder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long medicineId,
            @Valid @RequestBody ReminderRequest request) {
        ReminderResponse response = reminderService.addReminder(medicineId, request, userDetails.getUsername());
        return ResponseEntity.ok(response);
    }

    // Get all reminders for a specific medicine
    @GetMapping("/api/medicines/{medicineId}/reminders")
    public ResponseEntity<List<ReminderResponse>> getRemindersByMedicine(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long medicineId) {
        List<ReminderResponse> reminders = reminderService.getRemindersByMedicine(medicineId, userDetails.getUsername());
        return ResponseEntity.ok(reminders);
    }

    // Toggle reminder active/inactive
    @PutMapping("/api/reminders/{id}/toggle")
    public ResponseEntity<ReminderResponse> toggleReminder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        ReminderResponse response = reminderService.toggleReminder(id, userDetails.getUsername());
        return ResponseEntity.ok(response);
    }

    // Delete a reminder
    @DeleteMapping("/api/reminders/{id}")
    public ResponseEntity<Void> deleteReminder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        reminderService.deleteReminder(id, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }

    // Get reminders due right now (polled by the frontend for browser notifications)
    @GetMapping("/api/reminders/due")
    public ResponseEntity<List<ReminderResponse>> getDueReminders(
            @AuthenticationPrincipal UserDetails userDetails) {
        List<ReminderResponse> dueReminders = reminderService.getDueReminders(userDetails.getUsername());
        return ResponseEntity.ok(dueReminders);
    }
}