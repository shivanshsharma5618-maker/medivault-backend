package com.medivault.medivault_backend.service;

import com.medivault.medivault_backend.dto.request.ReminderRequest;
import com.medivault.medivault_backend.dto.response.ReminderResponse;
import com.medivault.medivault_backend.model.Medicine;
import com.medivault.medivault_backend.model.Reminder;
import com.medivault.medivault_backend.model.User;
import com.medivault.medivault_backend.repository.MedicineRepository;
import com.medivault.medivault_backend.repository.ReminderRepository;
import com.medivault.medivault_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final MedicineRepository medicineRepository;
    private final UserRepository userRepository;

    public ReminderService(ReminderRepository reminderRepository,
                           MedicineRepository medicineRepository,
                           UserRepository userRepository) {
        this.reminderRepository = reminderRepository;
        this.medicineRepository = medicineRepository;
        this.userRepository = userRepository;
    }
    @Transactional
    public ReminderResponse addReminder(Long medicineId, ReminderRequest request, String username) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to add reminders to this medicine");
        }

        Reminder reminder = new Reminder();
        reminder.setMedicine(medicine);
        reminder.setReminderTime(request.getReminderTime());
        reminder.setFrequency(request.getFrequency());

        Reminder saved = reminderRepository.save(reminder);
        return toResponse(saved);
    }
    @Transactional
    public List<ReminderResponse> getRemindersByMedicine(Long medicineId, String username) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to view reminders for this medicine");
        }

        return reminderRepository.findByMedicineId(medicineId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
    @Transactional
    public ReminderResponse toggleReminder(Long reminderId, String username) {
        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new NoSuchElementException("Reminder not found"));

        if (!reminder.getMedicine().getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to modify this reminder");
        }

        reminder.setActive(!reminder.isActive());

        Reminder updated = reminderRepository.save(reminder);
        return toResponse(updated);
    }
    @Transactional
    public void deleteReminder(Long reminderId, String username) {
        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new NoSuchElementException("Reminder not found"));

        if (!reminder.getMedicine().getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to delete this reminder");
        }

        reminderRepository.delete(reminder);
    }

    @Transactional
    public List<ReminderResponse> getDueReminders(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        LocalTime now = LocalTime.now(java.time.ZoneId.of("Asia/Kolkata")).withSecond(0).withNano(0);

        return reminderRepository.findByActiveTrue()
                .stream()
                .filter(r -> r.getMedicine().getUser().getId().equals(user.getId()))
                .filter(r -> r.getReminderTime().withSecond(0).withNano(0).equals(now))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private ReminderResponse toResponse(Reminder reminder) {
        return new ReminderResponse(
                reminder.getId(),
                reminder.getMedicine().getId(),
                reminder.getMedicine().getName(),
                reminder.getReminderTime(),
                reminder.getFrequency(),
                reminder.isActive(),
                reminder.getCreatedAt()
        );
    }
}