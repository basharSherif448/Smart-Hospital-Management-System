package backend.handlers;

import backend.model.Department;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

public class DepartmentHandler {
    private final FileOperator<Department> fileOperator;
    private static DepartmentHandler instance;

    private DepartmentHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static DepartmentHandler getInstance() {
        if (instance == null) {
            instance = new DepartmentHandler("data/departments.csv");
        }
        return instance;
    }
    public List<Department> loadDepartments() {
        List<String> lines = fileOperator.load();
        List<Department> departments = new ArrayList<>();

        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            if (line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }

            String[] parts = line.split(",", -1);
            if (parts.length != 4) {
                continue;
            }

            try {
                String id = parts[0].trim();
                if (containsId(departments, id)) {
                    continue;
                }

                String name = parts[1].trim();
                String description = parts[2].trim();
                int doctorCount = Integer.parseInt(parts[3].trim());

                Department department = new Department(id, name, description);
                department.setDoctorCount(doctorCount);

                departments.add(department);
            } catch (Exception e) {
                // Skip malformed CSV row
            }
        }
        return departments;
    }

    public void saveDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Cannot save a null department.");
        }
        fileOperator.save(department);
    }

    public void saveAllDepartments(List<Department> departments) {
        if (departments == null) {
            throw new IllegalArgumentException("Department list cannot be null.");
        }
        fileOperator.saveAll(departments);
    }

    private boolean containsId(List<Department> departments, String id) {
        for (Department d : departments) {
            if (d.getId().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }
}