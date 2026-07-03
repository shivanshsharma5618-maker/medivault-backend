package com.medivault.medivault_backend.controller;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

import com.medivault.medivault_backend.dto.request.MedicineRequest;
import com.medivault.medivault_backend.dto.response.MedicineResponse;
import com.medivault.medivault_backend.service.MedicineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {

    private final MedicineService medicineService;

    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @PostMapping
    public ResponseEntity<MedicineResponse> addMedicine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody MedicineRequest request) {
        MedicineResponse response = medicineService.addMedicine(request, userDetails.getUsername());
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<MedicineResponse>> getMyMedicines(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {
        List<MedicineResponse> medicines = medicineService.searchMedicines(
                userDetails.getUsername(), search, status);
        return ResponseEntity.ok(medicines);
    }

    @PutMapping("/{id}")
    public ResponseEntity<MedicineResponse> updateMedicine(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody MedicineRequest request) {
        MedicineResponse response = medicineService.updateMedicine(id, request, userDetails.getUsername());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMedicine(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        medicineService.deleteMedicine(id, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/upload-image")
    public ResponseEntity<MedicineResponse> uploadImage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws IOException {
        MedicineResponse response = medicineService.uploadMedicineImage(id, file, userDetails.getUsername());
        return ResponseEntity.ok(response);
    }

}