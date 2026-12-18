package backend.managers;

import FrontEnd.util.ErrorBox;
import backend.handlers.UserHandler;
import backend.model.People.Staff.User;
import backend.model.enums.Role;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;


public class UserManager {
    private final UserHandler handler;
    private final List<User> users;
    private static UserManager instance;

    private UserManager(UserHandler handler) {
        this.handler = handler;
        if (handler == null) {
            new ErrorBox("UserHandler cannot be null.");
            this.users = new ArrayList<>();
            return;
        }
        this.users = handler.loadUsers();
    }

    public static UserManager getInstance() {
        if (instance == null) {
            instance = new UserManager(UserHandler.getInstance());
        }
        return instance;
    }

    public void addUser(User newUser) {
        if (newUser == null) {
            new ErrorBox("User cannot be null.");
            return;
        }
        if (!validateUserFields(newUser)) {
            return;
        }
        if (findById(newUser.getId()) != null) {
            new ErrorBox("User ID already exists: " + newUser.getId());
            return;
        }
        if (isDuplicate(newUser.getUsername(), newUser.getPhone(), newUser.getEmail(), null)) {
            new ErrorBox("Duplicate user detected (username, phone, or email already exists).");
            return;
        }

        try {
            handler.saveUser(newUser);
            users.add(newUser);
        } catch (RuntimeException e) {
            new ErrorBox("Failed to save user: " + e.getMessage());
        }
    }

    public void updateUser(User updated) {
        if (updated == null) {
            new ErrorBox("User cannot be null.");
            return;
        }
        if (!validateUserFields(updated)) {
            return;
        }

        User existing = findById(updated.getId());
        if (existing == null) {
            new ErrorBox("User does not exist: " + updated.getId());
            return;
        }

        if (isDuplicate(updated.getUsername(), updated.getPhone(), updated.getEmail(), updated.getId())) {
            new ErrorBox("Another account already uses this username, phone, or email.");
            return;
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        Role oldRole = existing.getRole();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            existing.setRole(updated.getRole());
            existing.setActive(updated.isActive());

            handler.saveAllUsers(users);
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            existing.setRole(oldRole);
            existing.setActive(oldActive);
            new ErrorBox(e.getMessage());
        }
    }

    public void deactivateUser(String id) {
        setUserActive(id, false);
    }

    public void reactivateUser(String id) {
        setUserActive(id, true);
    }

    private void setUserActive(String id, boolean active) {
        if (!ValidationHelper.isValidStringPositiveInt(id)) {
            new ErrorBox("Invalid user ID: " + id);
            return;
        }
        User user = findById(id);
        if (user == null) {
            new ErrorBox("User not found: " + id);
            return;
        }
        if (user.isActive() == active) {
            return;
        }

        user.setActive(active);
        try {
            handler.saveAllUsers(users);
        } catch (RuntimeException e) {
            user.setActive(!active);
            new ErrorBox(e.getMessage());
        }
    }

    public User authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        String u = username.trim();
        String p = password.trim();

        for (User user : users) {
            if (user.isActive()
                    && user.getUsername().equalsIgnoreCase(u)
                    && user.getPassword().equals(p)) {
                return user;
            }
        }
        return null;
    }

    public User authenticate(String username, String password, Role selectedRole) {
        if (selectedRole == null) {
            return null;
        }
        User user = authenticate(username, password);
        if (user != null && user.getRole() == selectedRole) {
            return user;
        }
        return null;
    }

    public boolean checkAccount(String username, String password) {
        return authenticate(username, password) != null;
    }

    public User findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (User u : users) {
            if (u.getId().equalsIgnoreCase(id.trim())) {
                return u;
            }
        }
        return null;
    }


    public User findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) {
            return null;
        }
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) {
                return u;
            }
        }
        return null;
    }

    public List<User> getUsersByRole(Role role) {
        List<User> result = new ArrayList<>();
        if (role == null) {
            return result;
        }
        for (User u : users) {
            if (u.isActive() && u.getRole() == role) {
                result.add(u);
            }
        }
        return result;
    }

    public List<User> getActiveUsers() {
        List<User> result = new ArrayList<>();
        for (User u : users) {
            if (u.isActive()) {
                result.add(u);
            }
        }
        return result;
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(users);
    }

    public String generateNextId() {
        int max = 100;
        for (User u : users) {
            if (ValidationHelper.isValidStringPositiveInt(u.getId())) {
                int num = Integer.parseInt(u.getId().trim());
                if (num > max) {
                    max = num;
                }
            }
        }
        return String.valueOf(max + 1);
    }

    private boolean validateUserFields(User user) {
        if(user==null) {
            return false;
        }
        if (!ValidationHelper.isValidStringPositiveInt(user.getId())) {
            new ErrorBox("Invalid user ID (must be a positive integer): " + user.getId());
            return false;
        }
        if (!ValidationHelper.isValidName(user.getName())) {
            new ErrorBox("Name cannot be empty.");
            return false;
        }
        if (!ValidationHelper.isValidPhone(user.getPhone())) {
            new ErrorBox("Invalid phone number: " + user.getPhone());
            return false;
        }
        if (!ValidationHelper.isValidEmail(user.getEmail())) {
            new ErrorBox("Invalid email address: " + user.getEmail());
            return false;
        }
        if (!ValidationHelper.isValidUsername(user.getUsername())) {
            new ErrorBox("Invalid username: " + user.getUsername());
            return false;
        }
        if (!ValidationHelper.isValidString(user.getPassword())) {
            new ErrorBox("Password cannot be empty.");
            return false;
        }
        if (user.getRole() == null) {
            new ErrorBox("Role cannot be null.");
            return false;
        }
        return true;
    }

    private boolean isDuplicate(String username, String phone, String email, String id) {
        String normalizedUser = (username == null) ? "" : username.trim();
        String normalizedPhone = (phone == null) ? "" : phone.trim();
        String normalizedEmail = (email == null) ? "" : email.trim();
        if(id==null) {
            new ErrorBox("ID cannot be null.");
            return false;
        }

        for (User u : users) {
            if (u.getId().equalsIgnoreCase(id)) {
                continue;
            }
            if (isTheSame(u, normalizedUser, normalizedPhone, normalizedEmail)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTheSame(User existing, String username, String phone, String email) {
        boolean sameUser = existing.getUsername().equalsIgnoreCase(username);
        boolean samePhone = existing.getPhone().equals(phone);
        boolean sameEmail = !email.isEmpty() && existing.getEmail().equalsIgnoreCase(email);
        return sameUser || samePhone || sameEmail;
    }
}