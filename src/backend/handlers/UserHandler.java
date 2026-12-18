package backend.handlers;

import FrontEnd.util.ErrorBox;
import backend.model.People.Staff.User;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserHandler {
    private final FileOperator<User> fileOperator;
    private static UserHandler instance;

    private UserHandler(String filePath) {
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static UserHandler getInstance() {
        if (instance == null) {
            instance = new UserHandler("data/users.csv");
        }
        return instance;
    }

    public List<User> loadUsers() {
        List<String> lines = fileOperator.load();
        List<User> users = new ArrayList<>();

        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            if (line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }

            String[] parts = line.split(",", -1);
            if (parts.length != 8) {
                new ErrorBox("Corrupt info in row number:"+lineNumber);
                continue;
            }

            try {
                String id = parts[0].trim();
                String name = parts[1].trim();
                String phone = parts[2].trim();
                String email = parts[3].trim();
                String username = parts[4].trim();
                String password = parts[5].trim();
                Role role = Role.valueOf(parts[6].trim().toUpperCase());
                String activeStr = parts[7].trim().toLowerCase();

                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    new ErrorBox("users.csv line " + lineNumber
                            + ": skipped (invalid active boolean: " + parts[7] + ").");
                    continue;
                }
                boolean active = Boolean.parseBoolean(activeStr);

                if (!ValidationHelper.isValidStringPositiveInt(id)||seenIds.contains(id.toLowerCase())) {
                    new ErrorBox("users.csv line " + lineNumber + ": duplicate ID " + id + " or invalid id.");
                    continue;
                }
                if (!ValidationHelper.isValidUsername(username)||seenUsernames.contains(username.toLowerCase())) {
                    new ErrorBox("users.csv line " + lineNumber + ": duplicate username: " + username+ " or invalid username.");
                    continue;
                }
                if (!ValidationHelper.isValidPhone(phone)||seenPhones.contains(phone)) {
                    new ErrorBox("users.csv line " + lineNumber + ": duplicate phone number: " + phone+ " or invalid phone number." );
                    continue;
                }
                if (!ValidationHelper.isValidEmail(email)||(!email.isEmpty() && seenEmails.contains(email.toLowerCase()))) {
                    new ErrorBox("users.csv line " + lineNumber + ": duplicate email " + email+ " or invalid email.");
                    continue;
                }

                User user = new User(id, name, phone, email, username, password, role);
                user.setActive(active);
                users.add(user);

                seenIds.add(id.toLowerCase());
                seenUsernames.add(username.toLowerCase());
                seenPhones.add(phone);
                if (!email.isEmpty()) {
                    seenEmails.add(email.toLowerCase());
                }
            } catch (Exception e) {
                new ErrorBox("users.csv line " + lineNumber + ": " + e.getMessage());
            }
        }
        return users;
    }

    public void saveUser(User user) {
        if (user == null) {
            new ErrorBox("User cannot be null.");
            return;
        }
        fileOperator.save(user);
    }

    public void saveAllUsers(List<User> users) {
        if (users == null) {
            new ErrorBox("Users list cannot be null.");
            return;
        }
        fileOperator.saveAll(users);
    }
}