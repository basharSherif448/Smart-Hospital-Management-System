package backend.handlers;

import backend.managers.DepartmentManager;
import backend.model.Department;
import backend.model.People.Staff.Doctor;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DoctorHandler {
    private final FileOperator<Doctor> fileOperator;
    private final DepartmentManager departmentManager;
    private static DoctorHandler instance;

    private DoctorHandler(String filePath, DepartmentManager departmentManager) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        if (departmentManager == null) {
            throw new IllegalArgumentException("DepartmentManager cannot be null.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
        this.departmentManager = departmentManager;
    }

    public static DoctorHandler getInstance() {
        if (instance == null) {
            instance = new DoctorHandler("data/doctors.csv", DepartmentManager.getInstance());
        }
        return instance;
    }

    public List<Doctor> loadDoctors() {
        String file = fileOperator.getFileName();
        List<Doctor> doctors = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return doctors;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty()) continue;
            if (line.trim().toLowerCase().startsWith("id,")) continue;

            String[] parts = line.split(",", -1);
            if (parts.length != 16) {
                CsvLoadReporter.report(file, lineNo, "Expected 16 columns, found " + parts.length + ".", line);
                continue;
            }

            try {
                String id = parts[0].trim();
                String name = parts[1].trim();
                String phone = parts[2].trim();
                String email = parts[3].trim();
                String username = parts[4].trim();
                String password = parts[5].trim();
                String roleStr = parts[6].trim().toUpperCase();
                String activeStr = parts[7].trim().toLowerCase();

                if (!roleStr.equals(Role.DOCTOR.name())) {
                    CsvLoadReporter.report(file, lineNo, "Invalid role '" + parts[6].trim() + "' (expected DOCTOR).", line);
                    continue;
                }
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    CsvLoadReporter.report(file, lineNo, "Invalid active flag '" + parts[7].trim() + "' (expected true/false).", line);
                    continue;
                }
                boolean active = Boolean.parseBoolean(activeStr);

                String normPhone = phone.replaceAll("[^0-9]", "");
                String normEmail = email.toLowerCase();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate doctor ID '" + id + "'.", line);
                    continue;
                }
                if (seenUsernames.contains(username.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate username '" + username + "'.", line);
                    continue;
                }
                if (!normPhone.isEmpty() && seenPhones.contains(normPhone)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate phone number '" + phone + "'.", line);
                    continue;
                }
                if (!normEmail.isEmpty() && seenEmails.contains(normEmail)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate email address '" + email + "'.", line);
                    continue;
                }

                String departmentId = parts[8].trim();
                Department department = departmentManager.findById(departmentId);
                if (department == null) {
                    CsvLoadReporter.report(file, lineNo, "Referenced department ID '" + departmentId + "' not found in departments.csv.", line);
                    continue;
                }

                String specialty = parts[10].trim();

                List<DayOfWeek> workingDays = new ArrayList<>();
                String rawDays = parts[11].trim();
                if (!rawDays.equalsIgnoreCase("NONE") && !rawDays.isEmpty()) {
                    for (String dayStr : rawDays.split("\\|")) {
                        if (!dayStr.trim().isEmpty()) {
                            workingDays.add(DayOfWeek.valueOf(dayStr.trim().toUpperCase()));
                        }
                    }
                }

                LocalTime startTime = LocalTime.parse(parts[12].trim());
                LocalTime endTime = LocalTime.parse(parts[13].trim());
                int slotDurationMinutes = Integer.parseInt(parts[14].trim());
                double consultationFee = Double.parseDouble(parts[15].trim());

                Doctor doctor = new Doctor(
                        id, name, phone, email, username, password,
                        department, specialty, workingDays, startTime, endTime,
                        slotDurationMinutes, consultationFee
                );
                doctor.setActive(active);
                doctors.add(doctor);

                seenIds.add(id.toLowerCase());
                seenUsernames.add(username.toLowerCase());
                if (!normPhone.isEmpty()) seenPhones.add(normPhone);
                if (!normEmail.isEmpty()) seenEmails.add(normEmail);
            } catch (RuntimeException e) {
                CsvLoadReporter.report(file, lineNo, e.getMessage(), line);
            }
        }
        return doctors;
    }

    public void saveDoctor(Doctor doctor) {
        if (doctor == null) {
            throw new IllegalArgumentException("Cannot save a null doctor.");
        }
        fileOperator.save(doctor);
    }

    public void saveAllDoctors(List<Doctor> doctors) {
        if (doctors == null) {
            throw new IllegalArgumentException("Doctor list cannot be null.");
        }
        fileOperator.saveAll(doctors);
    }
}
