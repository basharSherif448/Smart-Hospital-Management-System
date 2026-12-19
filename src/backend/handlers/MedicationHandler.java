package backend.handlers;

import backend.model.Medication;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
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
        String file = fileOperator.getFileName();
        List<Medication> medications = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenNames = new HashSet<>();

        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return medications;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty()) continue;
            if (line.trim().toLowerCase().startsWith("id,")) continue;

            String[] parts = line.split(",", -1);
            if (parts.length != 6 && parts.length != 7) {
                CsvLoadReporter.report(file, lineNo, "Expected 6 or 7 columns, found " + parts.length + ".", line);
                continue;
            }

            try {
                String id = parts[0].trim();
                String name = parts[1].trim();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate medication ID '" + id + "'.", line);
                    continue;
                }
                if (seenNames.contains(name.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate medication name '" + name + "'.", line);
                    continue;
                }
                List<String> allergens = new ArrayList<>();
                if (parts.length == 7) {
                    String raw = parts[6].trim();
                    if (!raw.isEmpty() && !raw.equalsIgnoreCase("NONE")) {
                        for (String tag : raw.split("\\|")) {
                            if (!tag.trim().isEmpty()) allergens.add(tag.trim());
                        }
                    }
                }
                Medication medication = new Medication(
                        id, name, parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),
                        Double.parseDouble(parts[5].trim()),
                        allergens
                );
                medications.add(medication);
                seenIds.add(id.toLowerCase());
                seenNames.add(name.toLowerCase());
            } catch (RuntimeException e) {
                CsvLoadReporter.report(file, lineNo, e.getMessage(), line);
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
