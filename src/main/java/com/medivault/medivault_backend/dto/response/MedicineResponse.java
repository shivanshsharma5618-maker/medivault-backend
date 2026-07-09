package com.medivault.medivault_backend.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class MedicineResponse {
    private Long id;
    private String name;
    private String dosage;
    private String manufacturer;
    private LocalDate expiryDate;
    private String status;
    private LocalDateTime createdAt;
    private String imageUrl;
    private String aiExplanation;

    public MedicineResponse() {}

    public MedicineResponse(Long id, String name, String dosage,
                            String manufacturer, LocalDate expiryDate,
                            String status, LocalDateTime createdAt,
                            String imageUrl, String aiExplanation) {
        this.id = id;
        this.name = name;
        this.dosage = dosage;
        this.manufacturer = manufacturer;
        this.expiryDate = expiryDate;
        this.status = status;
        this.createdAt = createdAt;
        this.imageUrl = imageUrl;
        this.aiExplanation = aiExplanation;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDosage() { return dosage; }
    public String getManufacturer() { return manufacturer; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getImageUrl() { return imageUrl; }
    public String getAiExplanation() { return aiExplanation; }
}