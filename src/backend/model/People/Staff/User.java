package backend.model.People.Staff;

import backend.model.People.Person;
import backend.model.enums.Role;
import backend.util.ValidationHelper;

public class User extends Person {
    private String username;
    private String password;
    private Role role;
    private boolean active;

    public User(String id, String name, String phone, String email,
                String username, String password, Role role) {
        super(id, name, phone, email);
        setUsername(username);
        setPassword(password);
        setRole(role);
        setActive();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (!ValidationHelper.isValidUsername(username)) {
            throw new IllegalArgumentException("Username must be 3-20 characters (letters, digits, or underscore only).");
        }
        this.username = username.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (!ValidationHelper.isValidPassword(password)) {
            throw new IllegalArgumentException("Password must be 4-64 characters with no spaces or commas.");
        }
        this.password = password.trim();
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null.");
        }
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
    public void setActive(){
        this.active = true;
    }

    @Override
    public String toString() {
        return super.toString() + "," + username + "," + password + "," + role + "," + active;
    }
}