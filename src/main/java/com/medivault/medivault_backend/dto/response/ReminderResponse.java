package com.medivault.medivault_backend.dto.response;

import java.time.LocalDateTime;
import java.time.LocalTime;

public class ReminderResponse {

    private Long id;
    private Long medicineId;
    private String medicineName;
    private LocalTime reminderTime;
    private String frequency;
    private boolean active;
    private LocalDateTime createdAt;

    public ReminderResponse(Long id, Long medicineId, String medicineName,
                            LocalTime reminderTime, String frequency,
                            boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.reminderTime = reminderTime;
        this.frequency = frequency;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getMedicineId() { return medicineId; }
    public String getMedicineName() { return medicineName; }
    public LocalTime getReminderTime() { return reminderTime; }
    public String getFrequency() { return frequency; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
