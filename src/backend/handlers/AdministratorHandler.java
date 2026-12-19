package backend.handlers;

import backend.model.People.Staff.Administrator;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence handler for Administrator accounts (data/administrators.csv). */
public class AdministratorHandler {
    private final FileOperator<Administrator> fileOperator;
    private static AdministratorHandler instance;

    public AdministratorHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Administrator file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static AdministratorHandler getInstance() {
        if (instance == null) {
            instance = new AdministratorHandler("data/administrators.csv");
        }
        return instance;
    }

    public List<Administrator> loadAdministrators() {
        String file = fileOperator.getFileName();
        List<Administrator> admins = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return admins;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length != 9) {
                CsvLoadReporter.report(file, lineNo, "Expected 9 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                String name = p[1].trim();
                String phone = p[2].trim();
                String email = p[3].trim();
                String username = p[4].trim();
                String password = p[5].trim();
                String roleStr = p[6].trim().toUpperCase();
                String activeStr = p[7].trim().toLowerCase();
                String title = p[8].trim();

                if (!roleStr.equals(Role.ADMIN.name())) {
                    CsvLoadReporter.report(file, lineNo, "Invalid role '" + p[6].trim() + "' (expected ADMIN).", line);
                    continue;
                }
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    CsvLoadReporter.report(file, lineNo, "Invalid active flag '" + p[7].trim() + "' (expected true/false).", line);
                    continue;
                }
                String normPhone = phone.replaceAll("[^0-9]", "");
                String normEmail = email.toLowerCase();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate administrator ID '" + id + "'.", line);
                    continue;
                }
                if (seenUsernames.contains(username.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate username '" + username + "'.", line);
                    continue;
                }
                if (!normPhone.isEmpty() && seenPhones.contains(normPhone)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate phone number '" + phone + "'.", line);
                    continue;
                }
                if (!normEmail.isEmpty() && seenEmails.contains(normEmail)) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate email address '" + email + "'.", line);
                    continue;
                }

                Administrator admin = new Administrator(id, name, phone, email, username, password, title);
                admin.setActive(Boolean.parseBoolean(activeStr));
                admins.add(admin);

                seenIds.add(id.toLowerCase());
                seenUsernames.add(username.toLowerCase());
                if (!normPhone.isEmpty()) seenPhones.add(normPhone);
                if (!normEmail.isEmpty()) seenEmails.add(normEmail);
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return admins;
    }

    public void saveAdministrator(Administrator admin) {
        if (admin == null) {
            throw new IllegalArgumentException("Administrator cannot be null.");
        }
        fileOperator.save(admin);
    }

    public void saveAllAdministrators(List<Administrator> admins) {
        if (admins == null) {
            throw new IllegalArgumentException("Administrators list cannot be null.");
        }
        fileOperator.saveAll(admins);
    }
}
