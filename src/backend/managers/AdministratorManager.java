package backend.managers;

import backend.handlers.AdministratorHandler;
import backend.model.People.Staff.Administrator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/** Business logic and persistence coordination for Administrator accounts. */
public class AdministratorManager {
    private final AdministratorHandler handler;
    private final List<Administrator> administrators;
    private static AdministratorManager instance;

    public AdministratorManager(AdministratorHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("AdministratorHandler cannot be null.");
        }
        this.handler = handler;
        this.administrators = handler.loadAdministrators();
    }

    public static AdministratorManager getInstance() {
        if (instance == null) {
            instance = new AdministratorManager(AdministratorHandler.getInstance());
        }
        return instance;
    }

    public void addAdministrator(Administrator admin) {
        if (admin == null) {
            throw new IllegalArgumentException("Administrator cannot be null.");
        }
        if (findById(admin.getId()) != null) {
            throw new IllegalArgumentException("Administrator ID already exists: " + admin.getId());
        }
        if (isDuplicate(admin.getUsername(), admin.getPhone(), admin.getEmail(), null)) {
            throw new IllegalArgumentException("Duplicate administrator (username, phone, or email already exists).");
        }
        handler.saveAdministrator(admin);
        administrators.add(admin);
    }

    public void updateAdministrator(Administrator updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Administrator cannot be null.");
        }
        Administrator existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Administrator not found: " + updated.getId());
        }
        if (isDuplicate(updated.getUsername(), updated.getPhone(), updated.getEmail(), updated.getId())) {
            throw new IllegalArgumentException("Another administrator already uses this username, phone, or email.");
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        String oldTitle = existing.getTitle();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            existing.setTitle(updated.getTitle());
            existing.setActive(updated.isActive());
            handler.saveAllAdministrators(administrators);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            existing.setTitle(oldTitle);
            existing.setActive(oldActive);
            throw e;
        }
    }

    public void setActive(String id, boolean active) {
        Administrator admin = findById(id);
        if (admin == null) {
            throw new IllegalArgumentException("Administrator not found: " + id);
        }
        if (!active && getActiveAdministrators().size() <= 1 && admin.isActive()) {
            throw new IllegalStateException("Cannot deactivate the last active administrator account.");
        }
        if (admin.isActive() == active) {
            return;
        }
        admin.setActive(active);
        try {
            handler.saveAllAdministrators(administrators);
        } catch (RuntimeException e) {
            admin.setActive(!active);
            throw e;
        }
    }

    public Administrator authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        for (Administrator admin : administrators) {
            if (admin.isActive()
                    && admin.getUsername().equalsIgnoreCase(username.trim())
                    && admin.getPassword().equals(password.trim())) {
                return admin;
            }
        }
        return null;
    }

    public Administrator findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Administrator a : administrators) {
            if (a.getId().equalsIgnoreCase(id.trim())) return a;
        }
        return null;
    }

    public Administrator findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) return null;
        for (Administrator a : administrators) {
            if (a.getUsername().equalsIgnoreCase(username.trim())) return a;
        }
        return null;
    }

    public List<Administrator> getActiveAdministrators() {
        List<Administrator> result = new ArrayList<>();
        for (Administrator a : administrators) {
            if (a.isActive()) result.add(a);
        }
        return result;
    }

    public List<Administrator> getAllAdministrators() {
        return new ArrayList<>(administrators);
    }

    public String generateNextId() {
        int max = 100;
        for (Administrator a : administrators) {
            if (a.getId().startsWith("ADM-")) {
                try {
                    max = Math.max(max, Integer.parseInt(a.getId().substring(4)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return "ADM-" + (max + 1);
    }

    private boolean isDuplicate(String username, String phone, String email, String ignoreId) {
        String normPhone = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");
        String normEmail = (email == null) ? "" : email.trim().toLowerCase();
        for (Administrator a : administrators) {
            if (ignoreId != null && a.getId().equalsIgnoreCase(ignoreId)) continue;
            if (a.getUsername().equalsIgnoreCase(username.trim())) return true;
            if (!normPhone.isEmpty() && a.getPhone().replaceAll("[^0-9]", "").equals(normPhone)) return true;
            if (!normEmail.isEmpty() && a.getEmail() != null && a.getEmail().trim().equalsIgnoreCase(normEmail)) return true;
        }
        return false;
    }
}
