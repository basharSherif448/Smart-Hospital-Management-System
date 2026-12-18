package backend.model;

import backend.util.ValidationHelper;

/** Represents a pharmacist who is authorized to dispense prescriptions. */
public class Pharmacist {
    private final String id;
    private String name;
    private String phone;
    private boolean active;

    public Pharmacist(String id, String name, String phone, boolean active) {
        if (!ValidationHelper.isValidString(id)) {
            throw new IllegalArgumentException("Pharmacist ID cannot be empty.");
        }
        this.id = id.trim();
        setName(name);
        setPhone(phone);
        this.active = active;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }

    public void setName(String name) {
        if (!ValidationHelper.isValidString(name)) {
            throw new IllegalArgumentException("Pharmacist name cannot be empty.");
        }
        this.name = name.trim().replace(',', ' ');
    }

    public void setPhone(String phone) {
        if (!ValidationHelper.isValidString(phone)) {
            throw new IllegalArgumentException("Pharmacist phone cannot be empty.");
        }
        this.phone = phone.trim().replace(',', ' ');
    }

    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return id + "," + name + "," + phone + "," + active;
    }
}
