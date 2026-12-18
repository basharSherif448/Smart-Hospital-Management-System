package backend.handlers;

import backend.managers.DepartmentManager;
import backend.model.Department;
import backend.model.People.Staff.Doctor;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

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
            instance=new DoctorHandler("data/doctors.csv",DepartmentManager.getInstance());
        }
        return instance;
    }

    public List<Doctor> loadDoctors() {
        List<String> lines = fileOperator.load();
        List<Doctor> doctors = new ArrayList<>();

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
                if (containsId(doctors, id)) {
                    continue;
                }

                String name = parts[1].trim();
                String phone = parts[2].trim();
                String email = parts[3].trim();
                String username = parts[4].trim();
                String password = parts[5].trim();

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
                        id, name, phone, email, username, password,
                        department, specialty, workingDays, startTime, endTime,
                        slotDurationMinutes, consultationFee
                );
                doctor.setActive(active);
                doctors.add(doctor);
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

    private boolean containsId(List<Doctor> doctors, String id) {
        for (Doctor d : doctors) {
            if (d.getId().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }
}