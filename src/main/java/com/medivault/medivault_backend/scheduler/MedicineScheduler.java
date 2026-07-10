package com.medivault.medivault_backend.scheduler;

import com.medivault.medivault_backend.model.Medicine;
import com.medivault.medivault_backend.model.Reminder;
import com.medivault.medivault_backend.repository.MedicineRepository;
import com.medivault.medivault_backend.repository.ReminderRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Component
public class MedicineScheduler {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final MedicineRepository medicineRepository;
    private final ReminderRepository reminderRepository;

    public MedicineScheduler(MedicineRepository medicineRepository,
                             ReminderRepository reminderRepository) {
        this.medicineRepository = medicineRepository;
        this.reminderRepository = reminderRepository;
    }

    // Runs every day at midnight IST — marks expired medicines
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Kolkata")
    public void updateExpiredMedicines() {
        List<Medicine> medicines = medicineRepository.findAll();
        LocalDate today = LocalDate.now(IST);

        for (Medicine medicine : medicines) {
            if (medicine.getExpiryDate() != null
                    && medicine.getExpiryDate().isBefore(today)
                    && !"EXPIRED".equals(medicine.getStatus())) {
                medicine.setStatus("EXPIRED");
                medicineRepository.save(medicine);
                System.out.println("⚠️ Marked as EXPIRED: " + medicine.getName());
            }
        }
    }

    // Runs every day at 8 AM IST — logs medicines expiring within 30 days
    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Kolkata")
    public void checkExpiryReminders() {
        List<Medicine> medicines = medicineRepository.findAll();
        LocalDate today = LocalDate.now(IST);
        LocalDate thirtyDaysFromNow = today.plusDays(30);

        for (Medicine medicine : medicines) {
            if (medicine.getExpiryDate() != null
                    && medicine.getExpiryDate().isAfter(today)
                    && medicine.getExpiryDate().isBefore(thirtyDaysFromNow)) {
                System.out.println("⏰ Expiry reminder: " + medicine.getName()
                        + " expires on " + medicine.getExpiryDate()
                        + " (user: " + medicine.getUser().getUsername() + ")");
            }
        }
    }

    // Runs every minute — checks due reminders (IST)
    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kolkata")
    public void checkDueReminders() {
        List<Reminder> activeReminders = reminderRepository.findByActiveTrue();
        LocalTime now = LocalTime.now(IST).withSecond(0).withNano(0);

        for (Reminder reminder : activeReminders) {
            LocalTime reminderTime = reminder.getReminderTime().withSecond(0).withNano(0);
            if (reminderTime.equals(now)) {
                System.out.println("🔔 REMINDER: Take "
                        + reminder.getMedicine().getName()
                        + " (user: " + reminder.getMedicine().getUser().getUsername() + ")");
            }
        }
    }
}