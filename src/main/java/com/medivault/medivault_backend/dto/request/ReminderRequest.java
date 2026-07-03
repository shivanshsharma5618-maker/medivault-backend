package com.medivault.medivault_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

public class ReminderRequest {

    @NotNull(message = "Reminder time is required")
    private LocalTime reminderTime;

    @NotBlank(message = "Frequency is required")
    private String frequency;

    public LocalTime getReminderTime() { return reminderTime; }
    public void setReminderTime(LocalTime reminderTime) { this.reminderTime = reminderTime; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
}
