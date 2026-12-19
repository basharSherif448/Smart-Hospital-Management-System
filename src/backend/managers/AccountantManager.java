package backend.managers;

import backend.handlers.AccountantHandler;
import backend.model.People.Staff.Accountant;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/** Business logic and persistence coordination for Accountant accounts. */
public class AccountantManager {
    private final AccountantHandler handler;
    private final List<Accountant> accountants;
    private static AccountantManager instance;

    public AccountantManager(AccountantHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("AccountantHandler cannot be null.");
        }
        this.handler = handler;
        this.accountants = handler.loadAccountants();
    }

    public static AccountantManager getInstance() {
        if (instance == null) {
            instance = new AccountantManager(AccountantHandler.getInstance());
        }
        return instance;
    }

    public void addAccountant(Accountant accountant) {
        if (accountant == null) {
            throw new IllegalArgumentException("Accountant cannot be null.");
        }
        if (findById(accountant.getId()) != null) {
            throw new IllegalArgumentException("Accountant ID already exists: " + accountant.getId());
        }
        if (isDuplicate(accountant.getUsername(), accountant.getPhone(), accountant.getEmail(), null)) {
            throw new IllegalArgumentException("Duplicate accountant (username, phone, or email already exists).");
        }
        handler.saveAccountant(accountant);
        accountants.add(accountant);
    }

    public void updateAccountant(Accountant updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Accountant cannot be null.");
        }
        Accountant existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Accountant not found: " + updated.getId());
        }
        if (isDuplicate(updated.getUsername(), updated.getPhone(), updated.getEmail(), updated.getId())) {
            throw new IllegalArgumentException("Another accountant already uses this username, phone, or email.");
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        String oldDesk = existing.getDesk();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            existing.setDesk(updated.getDesk());
            existing.setActive(updated.isActive());
            handler.saveAllAccountants(accountants);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            existing.setDesk(oldDesk);
            existing.setActive(oldActive);
            throw e;
        }
    }

    public void setActive(String id, boolean active) {
        Accountant a = findById(id);
        if (a == null) {
            throw new IllegalArgumentException("Accountant not found: " + id);
        }
        if (a.isActive() == active) return;
        a.setActive(active);
        try {
            handler.saveAllAccountants(accountants);
        } catch (RuntimeException e) {
            a.setActive(!active);
            throw e;
        }
    }

    public Accountant authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        for (Accountant a : accountants) {
            if (a.isActive()
                    && a.getUsername().equalsIgnoreCase(username.trim())
                    && a.getPassword().equals(password.trim())) {
                return a;
            }
        }
        return null;
    }

    public Accountant findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Accountant a : accountants) {
            if (a.getId().equalsIgnoreCase(id.trim())) return a;
        }
        return null;
    }

    public Accountant findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) return null;
        for (Accountant a : accountants) {
            if (a.getUsername().equalsIgnoreCase(username.trim())) return a;
        }
        return null;
    }

    public List<Accountant> getAllAccountants() {
        return new ArrayList<>(accountants);
    }

    public String generateNextId() {
        int max = 100;
        for (Accountant a : accountants) {
            if (a.getId().startsWith("ACC-")) {
                try {
                    max = Math.max(max, Integer.parseInt(a.getId().substring(4)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return "ACC-" + (max + 1);
    }

    private boolean isDuplicate(String username, String phone, String email, String ignoreId) {
        String normPhone = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");
        String normEmail = (email == null) ? "" : email.trim().toLowerCase();
        for (Accountant a : accountants) {
            if (ignoreId != null && a.getId().equalsIgnoreCase(ignoreId)) continue;
            if (a.getUsername().equalsIgnoreCase(username.trim())) return true;
            if (!normPhone.isEmpty() && a.getPhone().replaceAll("[^0-9]", "").equals(normPhone)) return true;
            if (!normEmail.isEmpty() && a.getEmail() != null && a.getEmail().trim().equalsIgnoreCase(normEmail)) return true;
        }
        return false;
    }
}
