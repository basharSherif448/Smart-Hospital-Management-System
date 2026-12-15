package backend.handler;

import backend.model.Department;
import backend.model.Doctor;
import backend.repository.FileOperator;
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

    public DoctorHandler(String filePath, DepartmentManager departmentManager) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        if (departmentManager == null) {
            throw new IllegalArgumentException("DepartmentManager cannot be null.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
        this.departmentManager = departmentManager;
    }

    public List<Doctor> loadDoctors() {
        List<String> lines = fileOperator.load();
        List<Doctor> doctors = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            if (line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }

            String[] parts = line.split(",", -1);
            if (parts.length != 16) {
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
                String username = parts[4].trim();
                String password = parts[5].trim();
                // parts[6] is Role.DOCTOR
                String activeStr = parts[7].trim().toLowerCase();
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    continue;
                }
                boolean active = Boolean.parseBoolean(activeStr);

                String departmentId = parts[8].trim();
                Department department = departmentManager.findById(departmentId);
                if (department == null) {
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
                        id, name, phone, email, username, password, active,
                        department, specialty, workingDays, startTime, endTime,
                        slotDurationMinutes, consultationFee
                );
                doctors.add(doctor);
                seenIds.add(id.toLowerCase());
            } catch (Exception e) {
                // Skip malformed CSV row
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