package backend.model;

import backend.util.ValidationHelper;

public class Department {
    private String id;
    private String name;
    private String description;
    private int doctorCount;

    public Department(String id, String name, String description) {
        setId(id);
        setName(name);
        setDescription(description);
        this.doctorCount = 0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (!ValidationHelper.isValidString(id)) {
            throw new IllegalArgumentException("Department ID cannot be empty.");
        }
        this.id = id.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (!ValidationHelper.isValidString(name)) {
            throw new IllegalArgumentException("Department name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : description.trim().replace(",", ";");
    }

    public int getDoctorCount() {
        return doctorCount;
    }

    public void setDoctorCount(int doctorCount) {
        if (doctorCount < 0) {
            throw new IllegalArgumentException("Doctor count cannot be negative.");
        }
        this.doctorCount = doctorCount;
    }

    @Override
    public String toString() {
        return id + "," + name + "," + description + "," + doctorCount;
    }
}