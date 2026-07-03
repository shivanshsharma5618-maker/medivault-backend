package com.medivault.medivault_backend.service;

import com.medivault.medivault_backend.dto.response.DashboardResponse;
import com.medivault.medivault_backend.model.User;
import com.medivault.medivault_backend.repository.MedicineRepository;
import com.medivault.medivault_backend.repository.ReminderRepository;
import com.medivault.medivault_backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.NoSuchElementException;

@Service
public class DashboardService {

    private final MedicineRepository medicineRepository;
    private final ReminderRepository reminderRepository;
    private final UserRepository userRepository;

    public DashboardService(MedicineRepository medicineRepository,
                            ReminderRepository reminderRepository,
                            UserRepository userRepository) {
        this.medicineRepository = medicineRepository;
        this.reminderRepository = reminderRepository;
        this.userRepository = userRepository;
    }

    public DashboardResponse getDashboard(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        Long userId = user.getId();
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysFromNow = today.plusDays(30);

        long totalMedicines = medicineRepository.countByUserId(userId);
        long activeMedicines = medicineRepository.countByUserIdAndStatus(userId, "ACTIVE");
        long expiredMedicines = medicineRepository.countByUserIdAndStatus(userId, "EXPIRED");
        long expiringWithin30Days = medicineRepository
                .countByUserIdAndExpiryDateBetween(userId, today, thirtyDaysFromNow);
        long totalReminders = reminderRepository.countByMedicine_UserId(userId);
        long activeReminders = reminderRepository.countByMedicine_UserIdAndActiveTrue(userId);

        return new DashboardResponse(
                totalMedicines,
                activeMedicines,
                expiredMedicines,
                expiringWithin30Days,
                totalReminders,
                activeReminders
        );
    }
}
