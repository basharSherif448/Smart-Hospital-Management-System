package backend.model.People;

import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

public class Patient extends Person {
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private List<String> allergies;
    private boolean active;

    public Patient(String id, String name, String phone, String email,
                   String address, LocalDate dateOfBirth,
                   String emergencyContactName, String emergencyContactPhone,
                   List<String> allergies, boolean active) {
        super(id, name, phone, email);
        setAddress(address);
        setDateOfBirth(dateOfBirth);
        setEmergencyContactName(emergencyContactName);
        setEmergencyContactPhone(emergencyContactPhone);
        setAllergies(allergies);
        setActive(active);
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        if (!ValidationHelper.isValidString(address)) {
            throw new IllegalArgumentException("Address cannot be empty.");
        }
        this.address = address.trim().replace(",", ";");
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Invalid date of birth.");
        }
        this.dateOfBirth = dateOfBirth;
    }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public String getEmergencyContactName() {
        return emergencyContactName;
    }

    public void setEmergencyContactName(String emergencyContactName) {
        if (!ValidationHelper.isValidString(emergencyContactName)) {
            throw new IllegalArgumentException("Emergency contact name cannot be empty.");
        }
        this.emergencyContactName = emergencyContactName.trim().replace(",", " ");
    }

    public String getEmergencyContactPhone() {
        return emergencyContactPhone;
    }

    public void setEmergencyContactPhone(String emergencyContactPhone) {
        if (!ValidationHelper.isValidPhone(emergencyContactPhone)) {
            throw new IllegalArgumentException("Invalid emergency contact phone.");
        }
        this.emergencyContactPhone = emergencyContactPhone.trim();
    }

    public List<String> getAllergies() {
        return allergies;
    }

    public void setAllergies(List<String> allergies) {
        this.allergies = (allergies == null) ? new ArrayList<>() : new ArrayList<>(allergies);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        String allergyStr = allergies.isEmpty() ? "NONE" : String.join("|", allergies);
        return super.toString() + "," + address + "," + dateOfBirth + "," +
               emergencyContactName + "," + emergencyContactPhone + "," + allergyStr + "," + active;
    }
}