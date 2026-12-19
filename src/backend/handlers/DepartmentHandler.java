package backend.handlers;

import backend.model.Department;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

public class DepartmentHandler {
    private static final String DEPT_ID_REGEX = "^DEPT-\\d{3,}$";
    private static final String DEPT_DESC_REGEX = "^[A-Za-z0-9 .'\\-/()&:]{3,200}$";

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
        String file = fileOperator.getFileName();
        List<Department> departments = new ArrayList<>();
        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return departments;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty()) continue;
            if (line.trim().toLowerCase().startsWith("id,")) continue;

            String[] parts = line.split(",", -1);
            if (parts.length != 4) {
                CsvLoadReporter.report(file, lineNo, "Expected 4 columns, found " + parts.length + ".", line);
                continue;
            }

            try {
                String id = parts[0].trim().toUpperCase();
                if (!id.matches(DEPT_ID_REGEX)) {
                    CsvLoadReporter.report(file, lineNo, "Invalid department ID '" + id + "' (expected DEPT-xxx).", line);
                    continue;
                }
                if (containsId(departments, id)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate department ID '" + id + "'.", line);
                    continue;
                }

                String name = parts[1].trim();
                if (!ValidationHelper.isValidName(name)) {
                    CsvLoadReporter.report(file, lineNo, "Invalid department name '" + name + "'.", line);
                    continue;
                }
                if (containsName(departments, name)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate department name '" + name + "'.", line);
                    continue;
                }

                String description = parts[2].trim();
                if (!ValidationHelper.isValidString(description) || !description.matches(DEPT_DESC_REGEX)) {
                    CsvLoadReporter.report(file, lineNo, "Invalid description '" + description + "'.", line);
                    continue;
                }

                String countText = parts[3].trim();
                if (!ValidationHelper.isValidStringNonNegativeInt(countText)) {
                    CsvLoadReporter.report(file, lineNo, "Invalid doctor count '" + countText + "' (expected non-negative integer).", line);
                    continue;
                }
                int doctorCount = Integer.parseInt(countText);

                Department department = new Department(id, name, description);
                department.setDoctorCount(doctorCount);
                departments.add(department);
            } catch (RuntimeException e) {
                CsvLoadReporter.report(file, lineNo, e.getMessage(), line);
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
            if (d.getId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    private boolean containsName(List<Department> departments, String name) {
        for (Department d : departments) {
            if (d.getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }
}
