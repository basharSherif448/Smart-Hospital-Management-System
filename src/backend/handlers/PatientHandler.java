package backend.handlers;

import backend.model.People.Patient;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PatientHandler {
    private final FileOperator<Patient> fileOperator;
    private static PatientHandler instance;

    public PatientHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static PatientHandler getInstance() {
        if (instance == null) {
            instance=new PatientHandler("data/patients.csv");
        }
        return instance;
    }

    public List<Patient> loadPatients() {
        List<String> lines = fileOperator.load();
        List<Patient> patients = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            if (line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }

            String[] parts = line.split(",", -1);
            if (parts.length != 10) {
                continue;
            }

            try {
                String id = parts[0].trim();
                if (seenIds.contains(id.toLowerCase())) {
                    continue;
                }

                String name = parts[1].trim();
                String phone = parts[2].trim();
                String email = parts[3].trim();
                String address = parts[4].trim();
                LocalDate dob = LocalDate.parse(parts[5].trim());
                String emergencyName = parts[6].trim();
                String emergencyPhone = parts[7].trim();

                List<String> allergies = new ArrayList<>();
                String rawAllergies = parts[8].trim();
                if (!rawAllergies.equalsIgnoreCase("NONE") && !rawAllergies.isEmpty()) {
                    for (String item : rawAllergies.split("\\|")) {
                        if (!item.trim().isEmpty()) {
                            allergies.add(item.trim());
                        }
                    }
                }

                String activeStr = parts[9].trim().toLowerCase();
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    continue;
                }
                boolean active = Boolean.parseBoolean(activeStr);

                Patient patient = new Patient(
                        id, name, phone, email, address, dob,
                        emergencyName, emergencyPhone, allergies, active
                );
                patients.add(patient);
                seenIds.add(id.toLowerCase());
            } catch (Exception e) {
                // Skip malformed CSV row without crashing load
            }
        }
        return patients;
    }

    public void savePatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Cannot save a null patient.");
        }
        fileOperator.save(patient);
    }

    public void saveAllPatients(List<Patient> patients) {
        if (patients == null) {
            throw new IllegalArgumentException("Patient list cannot be null.");
        }
        fileOperator.saveAll(patients);
    }
}