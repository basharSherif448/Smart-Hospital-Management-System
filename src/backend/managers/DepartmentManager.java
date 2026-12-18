package backend.managers;

import backend.handlers.DepartmentHandler;
import backend.model.Department;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

public class DepartmentManager {
    private final DepartmentHandler handler;
    private final List<Department> departments;
    private static DepartmentManager instance;

    private DepartmentManager() {
        this.handler = DepartmentHandler.getInstance();
        this.departments = handler.loadDepartments();
        handler.saveAllDepartments(departments);
    }

    public static DepartmentManager getInstance() {
        if (instance == null) {
            instance = new DepartmentManager();
        }
        return instance;
    }

    public void addDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Department cannot be null.");
        }
        if (findById(department.getId()) != null) {
            throw new IllegalArgumentException("Department ID already exists: " + department.getId());
        }
        if (findByName(department.getName()) != null) {
            throw new IllegalArgumentException("Department name already exists: " + department.getName());
        }
        handler.saveDepartment(department);
        departments.add(department);
    }

    public void updateDepartment(String id, String newName, String newDescription) {
        Department existing = findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Department not found: " + id);
        }
        Department nameMatch = findByName(newName);
        if (nameMatch != null && !nameMatch.getId().equalsIgnoreCase(existing.getId())) {
            throw new IllegalArgumentException("Another department already uses the name: " + newName);
        }

        String oldName = existing.getName();
        String oldDescription = existing.getDescription();

        try {
            existing.setName(newName);
            existing.setDescription(newDescription);
            handler.saveAllDepartments(departments);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setDescription(oldDescription);
            throw e;
        }
    }

    public void deleteDepartment(String id) {
        Department existing = findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Department not found: " + id);
        }
        if (existing.getDoctorCount() > 0) {
            throw new IllegalStateException("Cannot delete department with assigned doctors (" + existing.getDoctorCount() + ").");
        }
        List<Department> updated = new ArrayList<>(departments);
        updated.remove(existing);
        handler.saveAllDepartments(updated);
        departments.remove(existing);
    }

    public void syncDoctorCounts(List<Department> updatedDepartments) {
        handler.saveAllDepartments(updatedDepartments);
    }

    public Department findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (Department d : departments) {
            if (d.getId().equalsIgnoreCase(id.trim())) {
                return d;
            }
        }
        return null;
    }

    public Department findByName(String name) {
        if (!ValidationHelper.isValidString(name)) {
            return null;
        }
        for (Department d : departments) {
            if (d.getName().equalsIgnoreCase(name.trim())) {
                return d;
            }
        }
        return null;
    }

    public List<Department> getAllDepartments() {
        return new ArrayList<>(departments);
    }

    public String generateNextId() {
        int max = 100;
        for (Department d : departments) {
            String id = d.getId();
            if (id.startsWith("DEPT-")) {
                try {
                    int num = Integer.parseInt(id.substring(5));
                    if (num > max) {
                        max = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "DEPT-" + (max + 1);
    }
}