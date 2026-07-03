package com.medivault.medivault_backend.service;

import com.medivault.medivault_backend.dto.request.ReminderRequest;
import com.medivault.medivault_backend.dto.response.ReminderResponse;
import com.medivault.medivault_backend.model.Medicine;
import com.medivault.medivault_backend.model.Reminder;
import com.medivault.medivault_backend.repository.MedicineRepository;
import com.medivault.medivault_backend.repository.ReminderRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final MedicineRepository medicineRepository;

    public ReminderService(ReminderRepository reminderRepository,
                           MedicineRepository medicineRepository) {
        this.reminderRepository = reminderRepository;
        this.medicineRepository = medicineRepository;
    }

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

    public ReminderResponse toggleReminder(Long reminderId, String username) {
        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new NoSuchElementException("Reminder not found"));

        if (!reminder.getMedicine().getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to modify this reminder");
        }

        // Flip active status
        reminder.setActive(!reminder.isActive());

        Reminder updated = reminderRepository.save(reminder);
        return toResponse(updated);
    }

    public void deleteReminder(Long reminderId, String username) {
        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new NoSuchElementException("Reminder not found"));

        if (!reminder.getMedicine().getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to delete this reminder");
        }

        reminderRepository.delete(reminder);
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