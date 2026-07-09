package com.medivault.medivault_backend.repository;

import com.medivault.medivault_backend.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    // Basic fetch
    List<Medicine> findByUserId(Long userId);

    // Duplicate check
    boolean existsByNameAndUserId(String name, Long userId);

    // Search and filter
    List<Medicine> findByUserIdAndNameContainingIgnoreCase(Long userId, String name);
    List<Medicine> findByUserIdAndStatus(Long userId, String status);
    List<Medicine> findByUserIdAndNameContainingIgnoreCaseAndStatus(Long userId, String name, String status);

    // Dashboard counts
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, String status);
    long countByUserIdAndExpiryDateBetween(Long userId, LocalDate start, LocalDate end);

    // Expiry notifications
    List<Medicine> findByUserIdAndExpiryDateBetween(Long userId, LocalDate start, LocalDate end);
}