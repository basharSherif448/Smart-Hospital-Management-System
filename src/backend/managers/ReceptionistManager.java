package backend.managers;

import backend.handlers.ReceptionistHandler;
import backend.model.People.Staff.Receptionist;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/** Business logic and persistence coordination for Receptionist accounts. */
public class ReceptionistManager {
    private final ReceptionistHandler handler;
    private final List<Receptionist> receptionists;
    private static ReceptionistManager instance;

    public ReceptionistManager(ReceptionistHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("ReceptionistHandler cannot be null.");
        }
        this.handler = handler;
        this.receptionists = handler.loadReceptionists();
    }

    public static ReceptionistManager getInstance() {
        if (instance == null) {
            instance = new ReceptionistManager(ReceptionistHandler.getInstance());
        }
        return instance;
    }

    public void addReceptionist(Receptionist receptionist) {
        if (receptionist == null) {
            throw new IllegalArgumentException("Receptionist cannot be null.");
        }
        if (findById(receptionist.getId()) != null) {
            throw new IllegalArgumentException("Receptionist ID already exists: " + receptionist.getId());
        }
        if (isDuplicate(receptionist.getUsername(), receptionist.getPhone(), receptionist.getEmail(), null)) {
            throw new IllegalArgumentException("Duplicate receptionist (username, phone, or email already exists).");
        }
        handler.saveReceptionist(receptionist);
        receptionists.add(receptionist);
    }

    public void updateReceptionist(Receptionist updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Receptionist cannot be null.");
        }
        Receptionist existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Receptionist not found: " + updated.getId());
        }
        if (isDuplicate(updated.getUsername(), updated.getPhone(), updated.getEmail(), updated.getId())) {
            throw new IllegalArgumentException("Another receptionist already uses this username, phone, or email.");
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        String oldShift = existing.getShift();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            existing.setShift(updated.getShift());
            existing.setActive(updated.isActive());
            handler.saveAllReceptionists(receptionists);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            existing.setShift(oldShift);
            existing.setActive(oldActive);
            throw e;
        }
    }

    public void setActive(String id, boolean active) {
        Receptionist r = findById(id);
        if (r == null) {
            throw new IllegalArgumentException("Receptionist not found: " + id);
        }
        if (r.isActive() == active) return;
        r.setActive(active);
        try {
            handler.saveAllReceptionists(receptionists);
        } catch (RuntimeException e) {
            r.setActive(!active);
            throw e;
        }
    }

    public Receptionist authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        for (Receptionist r : receptionists) {
            if (r.isActive()
                    && r.getUsername().equalsIgnoreCase(username.trim())
                    && r.getPassword().equals(password.trim())) {
                return r;
            }
        }
        return null;
    }

    public Receptionist findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Receptionist r : receptionists) {
            if (r.getId().equalsIgnoreCase(id.trim())) return r;
        }
        return null;
    }

    public Receptionist findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) return null;
        for (Receptionist r : receptionists) {
            if (r.getUsername().equalsIgnoreCase(username.trim())) return r;
        }
        return null;
    }

    public List<Receptionist> getAllReceptionists() {
        return new ArrayList<>(receptionists);
    }

    public String generateNextId() {
        int max = 100;
        for (Receptionist r : receptionists) {
            if (r.getId().startsWith("REC-")) {
                try {
                    max = Math.max(max, Integer.parseInt(r.getId().substring(4)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return "REC-" + (max + 1);
    }

    private boolean isDuplicate(String username, String phone, String email, String ignoreId) {
        String normPhone = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");
        String normEmail = (email == null) ? "" : email.trim().toLowerCase();
        for (Receptionist r : receptionists) {
            if (ignoreId != null && r.getId().equalsIgnoreCase(ignoreId)) continue;
            if (r.getUsername().equalsIgnoreCase(username.trim())) return true;
            if (!normPhone.isEmpty() && r.getPhone().replaceAll("[^0-9]", "").equals(normPhone)) return true;
            if (!normEmail.isEmpty() && r.getEmail() != null && r.getEmail().trim().equalsIgnoreCase(normEmail)) return true;
        }
        return false;
    }
}
