package com.medivault.medivault_backend.service;

import com.medivault.medivault_backend.dto.request.MedicineRequest;
import com.medivault.medivault_backend.dto.response.MedicineResponse;
import com.medivault.medivault_backend.model.Medicine;
import com.medivault.medivault_backend.model.User;
import com.medivault.medivault_backend.ocr.OcrService;
import com.medivault.medivault_backend.repository.MedicineRepository;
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

    public MedicineService(MedicineRepository medicineRepository,
                           UserRepository userRepository,
                           ImageUploadService imageUploadService,
                           OcrService ocrService) {
        this.medicineRepository = medicineRepository;
        this.userRepository = userRepository;
        this.imageUploadService = imageUploadService;
        this.ocrService = ocrService;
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

    public List<MedicineResponse> getMedicinesByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        return medicineRepository.findByUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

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

        for (String line : lines) {
            String lower = line.toLowerCase().trim();

            // Extract medicine name from first meaningful line
// Look for lines with tablet/capsule/syrup keywords
            // Extract medicine name — find the longest clean alphabetic line
// that looks like a medicine name (not a label or instruction)
            if (!lower.contains("dosage") && !lower.contains("composition")
                    && !lower.contains("excipient") && !lower.contains("store")
                    && !lower.contains("directions") && !lower.contains("each")
                    && !lower.contains("contains") && lower.length() > 5) {

                // Check if line has mostly letters (medicine names are mostly alphabetic)
                String lettersOnly = line.replaceAll("[^a-zA-Z\\s]", "").trim();
                double letterRatio = lettersOnly.length() / (double) line.trim().length();

                if (letterRatio > 0.6 && lettersOnly.length() > 5) {
                    // Only update if this is a better name than what we have
                    if (medicine.getName() == null || medicine.getName().isBlank()
                            || lettersOnly.length() > medicine.getName().length()) {
                        medicine.setName(lettersOnly.trim());
                    }
                }
            }

            // Extract dosage
            if (line.matches(".*\\d+(\\s)?(mg|ml|mcg|g|iu|IU|Mg|MCG|ML).*")) {
                Matcher matcher = Pattern
                        .compile("\\d+(\\s)?(mg|ml|mcg|g|IU|iu|Mg|MCG|ML)",
                                Pattern.CASE_INSENSITIVE)
                        .matcher(line);
                if (matcher.find()) {
                    medicine.setDosage(matcher.group().trim());
                }
            }

            // Extract expiry date
            if (lower.contains("exp") || lower.contains("expiry")
                    || lower.contains("expiration") || lower.contains("use before")) {
                LocalDate date = parseExpiryDate(line);
                if (date != null) {
                    medicine.setExpiryDate(date);
                }
            }

            // Extract manufacturer
            if (lower.contains("mfg by") || lower.contains("manufactured by")
                    || lower.contains("marketed by") || lower.contains("manufactured in")) {
                String manufacturer = line
                        .replaceAll("(?i)mfg by[:\\s]*|manufactured by[:\\s]*|marketed by[:\\s]*|manufactured in[:\\s]*", "")
                        .trim();
                if (!manufacturer.isBlank()) {
                    medicine.setManufacturer(manufacturer);
                }
            }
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

    public void deleteMedicine(Long medicineId, String username) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NoSuchElementException("Medicine not found"));

        if (!medicine.getUser().getUsername().equals(username)) {
            throw new SecurityException("You are not allowed to delete this medicine");
        }

        medicineRepository.delete(medicine);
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
                medicine.getImageUrl()
        );
    }
}