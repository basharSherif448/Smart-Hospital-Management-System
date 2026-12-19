package backend.handlers;

import backend.model.People.Staff.Accountant;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence handler for Accountant accounts (data/accountants.csv). */
public class AccountantHandler {
    private final FileOperator<Accountant> fileOperator;
    private static AccountantHandler instance;

    public AccountantHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Accountant file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static AccountantHandler getInstance() {
        if (instance == null) {
            instance = new AccountantHandler("data/accountants.csv");
        }
        return instance;
    }

    public List<Accountant> loadAccountants() {
        String file = fileOperator.getFileName();
        List<Accountant> list = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return list;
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
                String phone = p[2].trim();
                String email = p[3].trim();
                String username = p[4].trim();
                String roleStr = p[6].trim().toUpperCase();
                String activeStr = p[7].trim().toLowerCase();

                if (!roleStr.equals(Role.ACCOUNTANT.name())) {
                    CsvLoadReporter.report(file, lineNo, "Invalid role '" + p[6].trim() + "' (expected ACCOUNTANT).", line);
                    continue;
                }
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    CsvLoadReporter.report(file, lineNo, "Invalid active flag '" + p[7].trim() + "' (expected true/false).", line);
                    continue;
                }
                String normPhone = phone.replaceAll("[^0-9]", "");
                String normEmail = email.toLowerCase();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate accountant ID '" + id + "'.", line);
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

                Accountant a = new Accountant(id, p[1].trim(), phone, email,
                        username, p[5].trim(), p[8].trim());
                a.setActive(Boolean.parseBoolean(activeStr));
                list.add(a);

                seenIds.add(id.toLowerCase());
                seenUsernames.add(username.toLowerCase());
                if (!normPhone.isEmpty()) seenPhones.add(normPhone);
                if (!normEmail.isEmpty()) seenEmails.add(normEmail);
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return list;
    }

    public void saveAccountant(Accountant accountant) {
        if (accountant == null) {
            throw new IllegalArgumentException("Accountant cannot be null.");
        }
        fileOperator.save(accountant);
    }

    public void saveAllAccountants(List<Accountant> list) {
        if (list == null) {
            throw new IllegalArgumentException("Accountants list cannot be null.");
        }
        fileOperator.saveAll(list);
    }
}
