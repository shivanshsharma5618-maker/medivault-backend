package com.medivault.medivault_backend.repository;

import com.medivault.medivault_backend.model.Reminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    // All reminders for a specific medicine
    List<Reminder> findByMedicineId(Long medicineId);

    // Only active reminders for a specific medicine
    List<Reminder> findByMedicineIdAndActiveTrue(Long medicineId);

    // All active reminders across all medicines (used by scheduler)
    List<Reminder> findByActiveTrue();
    long countByMedicine_UserId(Long userId);
    long countByMedicine_UserIdAndActiveTrue(Long userId);
}