package backend.managers;

import backend.model.People.Patient;
import backend.handlers.PatientHandler;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PatientManager {
    private final PatientHandler handler;
    private final List<Patient> patients;
    private static PatientManager instance;

    private PatientManager(PatientHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("PatientHandler cannot be null.");
        }
        this.handler = handler;
        this.patients = handler.loadPatients();
    }
    public static PatientManager getInstance() {
        if (instance == null) {
            instance=new PatientManager(PatientHandler.getInstance());
        }
        return instance;
    }

    public void registerPatient(Patient newPatient) {
        if (newPatient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        if (findById(newPatient.getId()) != null) {
            throw new IllegalArgumentException("Patient ID already exists: " + newPatient.getId());
        }
        if (isDuplicate(newPatient.getPhone(), newPatient.getEmail(), null)) {
            throw new IllegalArgumentException("Duplicate patient contact detected (phone number or email already exists).");
        }
        handler.savePatient(newPatient);
        patients.add(newPatient);
    }

    public void updatePatient(Patient updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        Patient existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Patient not found: " + updated.getId());
        }
        if (isDuplicate(updated.getPhone(), updated.getEmail(), updated.getId())) {
            throw new IllegalArgumentException("Another patient already uses this phone number or email address.");
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldAddress = existing.getAddress();
        LocalDate oldDob = existing.getDateOfBirth();
        String oldEmergencyName = existing.getEmergencyContactName();
        String oldEmergencyPhone = existing.getEmergencyContactPhone();
        List<String> oldAllergies = new ArrayList<>(existing.getAllergies());
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setAddress(updated.getAddress());
            existing.setDateOfBirth(updated.getDateOfBirth());
            existing.setEmergencyContactName(updated.getEmergencyContactName());
            existing.setEmergencyContactPhone(updated.getEmergencyContactPhone());
            existing.setAllergies(updated.getAllergies());
            existing.setActive(updated.isActive());

            handler.saveAllPatients(patients);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setAddress(oldAddress);
            existing.setDateOfBirth(oldDob);
            existing.setEmergencyContactName(oldEmergencyName);
            existing.setEmergencyContactPhone(oldEmergencyPhone);
            existing.setAllergies(oldAllergies);
            existing.setActive(oldActive);
            throw e;
        }
    }

    public void deactivatePatient(String id) {
        setPatientActive(id, false);
    }

    public void reactivatePatient(String id) {
        setPatientActive(id, true);
    }

    private void setPatientActive(String id, boolean active) {
        Patient patient = findById(id);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + id);
        }
        if (patient.isActive() == active) {
            return;
        }
        patient.setActive(active);
        try {
            handler.saveAllPatients(patients);
        } catch (RuntimeException e) {
            patient.setActive(!active);
            throw e;
        }
    }

    public Patient findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (Patient p : patients) {
            if (p.getId().equalsIgnoreCase(id.trim())) {
                return p;
            }
        }
        return null;
    }

    public List<Patient> searchPatients(String query) {
        if (!ValidationHelper.isValidString(query)) {
            return getActivePatients();
        }
        String q = query.trim().toLowerCase();
        List<Patient> results = new ArrayList<>();
        for (Patient p : patients) {
            if (!p.isActive()) {
                continue;
            }
            if (p.getId().toLowerCase().contains(q)
                    || p.getName().toLowerCase().contains(q)
                    || p.getPhone().contains(q)) {
                results.add(p);
            }
        }
        return results;
    }

    public List<Patient> getActivePatients() {
        List<Patient> activeList = new ArrayList<>();
        for (Patient p : patients) {
            if (p.isActive()) {
                activeList.add(p);
            }
        }
        return activeList;
    }

    public List<Patient> getAllPatients() {
        return new ArrayList<>(patients);
    }

    public String generateNextId() {
        int max = 1000;
        for (Patient p : patients) {
            String id = p.getId();
            if (id.startsWith("P-")) {
                try {
                    int num = Integer.parseInt(id.substring(2));
                    if (num > max) {
                        max = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "P-" + (max + 1);
    }

    private boolean isDuplicate(String phone, String email, String ignoreId) {
        String normPhone = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");
        String normEmail = (email == null) ? "" : email.trim().toLowerCase();
        for (Patient p : patients) {
            if (ignoreId != null && p.getId().equalsIgnoreCase(ignoreId)) {
                continue;
            }
            boolean samePhone = !normPhone.isEmpty()
                    && p.getPhone().replaceAll("[^0-9]", "").equals(normPhone);
            boolean sameEmail = !normEmail.isEmpty()
                    && p.getEmail() != null
                    && !p.getEmail().trim().isEmpty()
                    && p.getEmail().trim().equalsIgnoreCase(normEmail);
            if (samePhone || sameEmail) {
                return true;
            }
        }
        return false;
    }
}