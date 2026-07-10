package com.medivault.medivault_backend.service;

import org.springframework.transaction.annotation.Transactional;
import com.medivault.medivault_backend.dto.request.MedicineRequest;
import com.medivault.medivault_backend.dto.response.MedicineResponse;
import com.medivault.medivault_backend.model.Medicine;
import com.medivault.medivault_backend.model.User;
import com.medivault.medivault_backend.ocr.OcrService;
import com.medivault.medivault_backend.repository.MedicineRepository;
import com.medivault.medivault_backend.repository.ReminderRepository;
import com.medivault.medivault_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class MedicineService {


    private final MedicineRepository medicineRepository;
    private final UserRepository userRepository;
    private final ImageUploadService imageUploadService;
    private final OcrService ocrService;
    private final ReminderRepository reminderRepository;

    private final AiService aiService;

    public MedicineService(MedicineRepository medicineRepository,
                           UserRepository userRepository,
                           ImageUploadService imageUploadService,
                           OcrService ocrService,
                           ReminderRepository reminderRepository,
                           AiService aiService) {
        this.medicineRepository = medicineRepository;
        this.userRepository = userRepository;
        this.imageUploadService = imageUploadService;
        this.ocrService = ocrService;
        this.reminderRepository = reminderRepository;
        this.aiService = aiService;
    }

    public MedicineResponse addMedicine(MedicineRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        if (medicineRepository.existsByNameAndUserId(request.getName(), user.getId())) {
            throw new IllegalArgumentException("Medicine already exists in your cabinet");
        }

        Medicine medicine = new Medicine();
        medicine.setName(request.getName());
        medicine.setDosage(request.getDosage());
        medicine.setManufacturer(request.getManufacturer());
        medicine.setExpiryDate(request.getExpiryDate());
        medicine.setUser(user);

        Medicine saved = medicineRepository.save(medicine);
        return toResponse(saved);
    }

    @Transactional
    public MedicineResponse generateExplanation(Long medicineId, String username) throws Exception {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to modify this medicine");
        }

        String explanation = aiService.explainMedicine(medicine.getName(), medicine.getDosage());
        medicine.setAiExplanation(explanation);

        Medicine updated = medicineRepository.save(medicine);
        return toResponse(updated);
    }

    public List<MedicineResponse> getMedicinesByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        return medicineRepository.findByUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public MedicineResponse updateMedicine(Long medicineId, MedicineRequest request, String username) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to edit this medicine");
        }

        medicine.setName(request.getName());
        medicine.setDosage(request.getDosage());
        medicine.setManufacturer(request.getManufacturer());
        medicine.setExpiryDate(request.getExpiryDate());

        Medicine updated = medicineRepository.save(medicine);
        return toResponse(updated);
    }

    @Transactional
    public MedicineResponse uploadMedicineImage(Long medicineId, MultipartFile file, String username) throws IOException {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to modify this medicine");
        }

        String imageUrl = imageUploadService.uploadImage(file);
        medicine.setImageUrl(imageUrl);

        String extractedText = ocrService.extractTextFromImage(file);


        if (extractedText != null && !extractedText.isBlank()) {
            parseMedicineFields(medicine, extractedText);
        }

        Medicine updated = medicineRepository.save(medicine);
        return toResponse(updated);
    }


    private void parseMedicineFields(Medicine medicine, String text) {
        String[] lines = text.split("\\n");

        String bestName = null;
        int bestNameScore = 0;

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            String lower = trimmed.toLowerCase();

            // ── Dosage: look for number + unit ──────────────────────────────
            if (medicine.getDosage() == null || medicine.getDosage().isBlank()) {
                Matcher dosageMatcher = Pattern
                        .compile("(\\d+\\s?(mg|ml|mcg|g|iu))", Pattern.CASE_INSENSITIVE)
                        .matcher(trimmed);
                if (dosageMatcher.find()) {
                    medicine.setDosage(dosageMatcher.group().trim());
                }
            }

            // ── Expiry date ──────────────────────────────────────────────────
            if (medicine.getExpiryDate() == null &&
                    (lower.contains("exp") || lower.contains("use before"))) {
                LocalDate date = parseExpiryDate(trimmed);
                if (date != null) medicine.setExpiryDate(date);
            }

            // ── Manufacturer ─────────────────────────────────────────────────
            if (medicine.getManufacturer() == null || medicine.getManufacturer().isBlank()) {
                if (lower.contains("mfg by") || lower.contains("manufactured by")
                        || lower.contains("marketed by") || lower.contains("pharmaceuticals")
                        || lower.contains("pharma") || lower.contains("ltd")
                        || lower.contains("pvt")) {
                    String cleaned = trimmed
                            .replaceAll("(?i)mfg\\.?\\s*by[:\\s]*|manufactured by[:\\s]*|marketed by[:\\s]*", "")
                            .replaceAll("[^a-zA-Z0-9\\s.&,-]", " ")
                            .replaceAll("\\s+", " ")
                            .trim();
                    if (cleaned.length() > 3) {
                        medicine.setManufacturer(cleaned);
                    }
                }
            }

            // ── Medicine name: score each line ───────────────────────────────
            // Skip lines that are clearly not a medicine name
            if (lower.contains("each") || lower.contains("contains") || lower.contains("dosage")
                    || lower.contains("store") || lower.contains("keep") || lower.contains("swallow")
                    || lower.contains("colour") || lower.contains("excipient") || lower.contains("eq.")
                    || lower.contains("temperature") || lower.contains("tablet")
                    || lower.contains("directed") || lower.contains("coated")
                    || lower.contains("regd") || lower.contains("licence") || lower.contains("lic.")
                    || lower.contains("manufactured") || lower.contains("pharma")) {
                continue;
            }

            // Clean the line — strip non-alphabetic noise from OCR
            String cleaned = trimmed.replaceAll("[^a-zA-Z0-9\\s\\-]", " ")
                    .replaceAll("\\s+", " ").trim();
            if (cleaned.length() < 3) continue;

            // Score: prefer lines that look like a medicine name
            int score = 0;
            double letterRatio = cleaned.replaceAll("[^a-zA-Z]", "").length() / (double) cleaned.length();
            if (letterRatio > 0.7) score += 2;
            if (cleaned.length() >= 4 && cleaned.length() <= 40) score += 2;
            // Bonus if it looks like a brand name (starts with capital)
            if (Character.isUpperCase(cleaned.charAt(0))) score += 1;
            // Bonus for known medicine name patterns (ends in -ole, -ine, -am, -cin, etc.)
            if (cleaned.toLowerCase().matches(".*(ole|ine|azole|mycin|cillin|pril|sartan|statin|pam|zepam).*"))
                score += 2;

            if (score > bestNameScore) {
                bestNameScore = score;
                bestName = cleaned;
            }
        }

        // Only set name if we found something better than what's there
        if (bestName != null &&
                (medicine.getName() == null || medicine.getName().startsWith("scan_"))) {
            medicine.setName(bestName);
        }
    }

    private LocalDate parseExpiryDate(String line) {
        String cleaned = line.replaceAll("(?i)exp(iry)?[:\\s]*|expiration[:\\s]*|use before[:\\s]*", "").trim();

        String[] patterns = {
                "MM/yyyy", "MM-yyyy", "MMM yyyy", "MM/yy",
                "yyyy-MM-dd", "dd/MM/yyyy", "MM.yyyy", "MMyyyy"
        };

        for (String pattern : patterns) {
            try {
                if (pattern.length() <= 7 || pattern.equals("MMyyyy")) {
                    YearMonth ym = YearMonth.parse(cleaned, DateTimeFormatter.ofPattern(pattern));
                    return ym.atEndOfMonth();
                }
                return LocalDate.parse(cleaned, DateTimeFormatter.ofPattern(pattern));
            } catch (Exception ignored) {}
        }
        return null;
    }

    @Transactional
    public void deleteMedicine(Long medicineId, String username) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to delete this medicine");
        }

        // Remove any reminders tied to this medicine first, otherwise the DB
        // rejects the delete with a foreign key constraint violation.
        reminderRepository.deleteAll(reminderRepository.findByMedicineId(medicineId));

        medicineRepository.delete(medicine);
    }

    // Medicines that are already expired, or expiring within the next 7 days —
    // used to drive browser notifications on the frontend.
    public List<MedicineResponse> getExpiryAlerts(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        LocalDate sevenDaysFromNow = today.plusDays(7);

        List<Medicine> expired = medicineRepository.findByUserIdAndStatus(user.getId(), "EXPIRED");
        List<Medicine> expiringSoon = medicineRepository
                .findByUserIdAndExpiryDateBetween(user.getId(), today, sevenDaysFromNow);

        return java.util.stream.Stream.concat(expired.stream(), expiringSoon.stream())
                .distinct()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<MedicineResponse> searchMedicines(String username, String search, String status) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        Long userId = user.getId();
        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatus = status != null && !status.isBlank();

        List<Medicine> medicines;

        if (hasSearch && hasStatus) {
            medicines = medicineRepository.findByUserIdAndNameContainingIgnoreCaseAndStatus(userId, search, status);
        } else if (hasSearch) {
            medicines = medicineRepository.findByUserIdAndNameContainingIgnoreCase(userId, search);
        } else if (hasStatus) {
            medicines = medicineRepository.findByUserIdAndStatus(userId, status);
        } else {
            medicines = medicineRepository.findByUserId(userId);
        }

        return medicines.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private MedicineResponse toResponse(Medicine medicine) {
        return new MedicineResponse(
                medicine.getId(),
                medicine.getName(),
                medicine.getDosage(),
                medicine.getManufacturer(),
                medicine.getExpiryDate(),
                medicine.getStatus(),
                medicine.getCreatedAt(),
                medicine.getImageUrl(),
                medicine.getAiExplanation()
        );
    }
}