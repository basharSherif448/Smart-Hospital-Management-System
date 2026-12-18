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
        LocalDate today = LocalDate.now();
        if (dateOfBirth == null || dateOfBirth.isAfter(today) || dateOfBirth.isBefore(today.minusYears(130))) {
            throw new IllegalArgumentException("Date of birth must be a realistic date (not in the future and age <= 130).");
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
        if (!ValidationHelper.isValidName(emergencyContactName)) {
            throw new IllegalArgumentException("Emergency contact name must be a valid name (2-50 letters/spaces).");
        }
        this.emergencyContactName = emergencyContactName.trim();
    }

    public String getEmergencyContactPhone() {
        return emergencyContactPhone;
    }

    public void setEmergencyContactPhone(String emergencyContactPhone) {
        if (!ValidationHelper.isValidPhone(emergencyContactPhone)) {
            throw new IllegalArgumentException("Invalid emergency contact phone.");
        }
        String cleaned = emergencyContactPhone.trim();
        if (getPhone() != null && normalizeDigits(cleaned).equals(normalizeDigits(getPhone()))) {
            throw new IllegalArgumentException("Emergency contact phone cannot be the same as the patient's own phone.");
        }
        this.emergencyContactPhone = cleaned;
    }

    @Override
    public void setPhone(String phone) {
        super.setPhone(phone);
        if (emergencyContactPhone != null && normalizeDigits(emergencyContactPhone).equals(normalizeDigits(phone))) {
            throw new IllegalArgumentException("Patient phone cannot match the emergency contact phone.");
        }
    }

    private static String normalizeDigits(String s) {
        return s.replaceAll("[^0-9]", "");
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