package backend.managers;

import backend.handlers.PharmacistHandler;
import backend.model.People.Staff.Pharmacist;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/** Business rules and persistence coordination for pharmacist accounts. */
public class PharmacistManager {
    private final PharmacistHandler handler;
    private final List<Pharmacist> pharmacists;
    private static PharmacistManager instance;

    public PharmacistManager(PharmacistHandler handler) {
        if (handler == null) throw new IllegalArgumentException("PharmacistHandler cannot be null.");
        this.handler = handler;
        this.pharmacists = handler.loadAll();
    }

    public static PharmacistManager getInstance() {
        if (instance == null) {
            instance = new PharmacistManager(PharmacistHandler.getInstance());
        }
        return instance;
    }

    public void addPharmacist(Pharmacist pharmacist) {
        if (pharmacist == null) throw new IllegalArgumentException("Pharmacist cannot be null.");
        if (findById(pharmacist.getId()) != null) {
            throw new IllegalArgumentException("Pharmacist ID already exists: " + pharmacist.getId());
        }
        if (isDuplicate(pharmacist.getUsername(), pharmacist.getPhone(), pharmacist.getEmail(), null)) {
            throw new IllegalArgumentException("Duplicate pharmacist (username, phone, or email already exists).");
        }
        pharmacists.add(pharmacist);
        try {
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacists.remove(pharmacist);
            throw e;
        }
    }

    public void updatePharmacist(Pharmacist updated) {
        if (updated == null) throw new IllegalArgumentException("Pharmacist cannot be null.");
        Pharmacist existing = requirePharmacist(updated.getId());
        if (isDuplicate(updated.getUsername(), updated.getPhone(), updated.getEmail(), updated.getId())) {
            throw new IllegalArgumentException("Another pharmacist already uses this username, phone, or email.");
        }
        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        String oldLicense = existing.getLicenseNumber();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            existing.setLicenseNumber(updated.getLicenseNumber());
            existing.setActive(updated.isActive());
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            existing.setLicenseNumber(oldLicense);
            existing.setActive(oldActive);
            throw e;
        }
    }

    public void updatePharmacist(String id, String name, String phone) {
        Pharmacist pharmacist = requirePharmacist(id);
        String oldName = pharmacist.getName();
        String oldPhone = pharmacist.getPhone();
        try {
            pharmacist.setName(name);
            pharmacist.setPhone(phone);
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacist.setName(oldName);
            pharmacist.setPhone(oldPhone);
            throw e;
        }
    }

    public void setActive(String id, boolean active) {
        Pharmacist pharmacist = requirePharmacist(id);
        boolean oldValue = pharmacist.isActive();
        try {
            pharmacist.setActive(active);
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacist.setActive(oldValue);
            throw e;
        }
    }

    public Pharmacist authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        for (Pharmacist p : pharmacists) {
            if (p.isActive()
                    && p.getUsername().equalsIgnoreCase(username.trim())
                    && p.getPassword().equals(password.trim())) {
                return p;
            }
        }
        return null;
    }

    public Pharmacist findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Pharmacist pharmacist : pharmacists) {
            if (pharmacist.getId().equalsIgnoreCase(id.trim())) return pharmacist;
        }
        return null;
    }

    public Pharmacist findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) return null;
        for (Pharmacist pharmacist : pharmacists) {
            if (pharmacist.getUsername().equalsIgnoreCase(username.trim())) return pharmacist;
        }
        return null;
    }

    public List<Pharmacist> getActivePharmacists() {
        List<Pharmacist> result = new ArrayList<>();
        for (Pharmacist p : pharmacists) {
            if (p.isActive()) result.add(p);
        }
        return result;
    }

    public List<Pharmacist> getAllPharmacists() {
        return new ArrayList<>(pharmacists);
    }

    public String generateNextId() {
        int max = 100;
        for (Pharmacist p : pharmacists) {
            if (p.getId().startsWith("PH-")) {
                try {
                    max = Math.max(max, Integer.parseInt(p.getId().substring(3)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return "PH-" + (max + 1);
    }

    private boolean isDuplicate(String username, String phone, String email, String ignoreId) {
        String normPhone = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");
        String normEmail = (email == null) ? "" : email.trim().toLowerCase();
        for (Pharmacist p : pharmacists) {
            if (ignoreId != null && p.getId().equalsIgnoreCase(ignoreId)) continue;
            if (p.getUsername().equalsIgnoreCase(username.trim())) return true;
            if (!normPhone.isEmpty() && p.getPhone().replaceAll("[^0-9]", "").equals(normPhone)) return true;
            if (!normEmail.isEmpty() && p.getEmail() != null && p.getEmail().trim().equalsIgnoreCase(normEmail)) return true;
        }
        return false;
    }

    private Pharmacist requirePharmacist(String id) {
        Pharmacist pharmacist = findById(id);
        if (pharmacist == null) throw new IllegalArgumentException("Pharmacist not found: " + id);
        return pharmacist;
    }
}
