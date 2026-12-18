package backend.model.People.Staff;

import backend.model.enums.Role;
import backend.util.ValidationHelper;

/** Represents a pharmacist who can sign in and is authorized to manage inventory and dispense prescriptions. */
public class Pharmacist extends User {
    private String licenseNumber;

    public Pharmacist(String id, String name, String phone, String email,
                      String username, String password, String licenseNumber) {
        super(id, name, phone, email, username, password, Role.PHARMACIST);
        setLicenseNumber(licenseNumber);
    }

    public Pharmacist(String id, String name, String phone, String email,
                      String username, String password) {
        this(id, name, phone, email, username, password, "LIC-" + id);
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = ValidationHelper.isValidString(licenseNumber)
                ? licenseNumber.trim().replace(",", ";")
                : "LIC-" + getId();
    }

    @Override
    public String toString() {
        return super.toString() + "," + licenseNumber;
    }
}
