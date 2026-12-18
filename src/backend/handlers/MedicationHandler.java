package backend.handlers;

import backend.model.Medication;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MedicationHandler {
    private final FileOperator<Medication> fileOperator;

    public MedicationHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public List<Medication> loadMedications() {
        List<String> lines = fileOperator.load();
        List<Medication> medications = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            if (line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }

            String[] parts = line.split(",", -1);
            if (parts.length != 6) {
                continue;
            }

            try {
                String id = parts[0].trim();
                if (seenIds.contains(id.toLowerCase())) {
                    continue;
                }
                Medication medication = new Medication(
                        id,
                        parts[1].trim(),
                        parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),
                        Double.parseDouble(parts[5].trim())
                );
                medications.add(medication);
                seenIds.add(id.toLowerCase());
            } catch (Exception e) {
            System.err.println("Skipping bad medication row: " + line + " (" + e.getMessage() + ")");
            }
        }
        return medications;
    }

    public void saveMedication(Medication medication) {
        if (medication == null) {
            throw new IllegalArgumentException("Cannot save a null medication.");
        }
        fileOperator.save(medication);
    }

    public void saveAllMedications(List<Medication> medications) {
        if (medications == null) {
            throw new IllegalArgumentException("Medication list cannot be null.");
        }
        fileOperator.saveAll(medications);
    }
}
