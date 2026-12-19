package backend.handlers;

import backend.model.People.Staff.Receptionist;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence handler for Receptionist accounts (data/receptionists.csv). */
public class ReceptionistHandler {
    private final FileOperator<Receptionist> fileOperator;
    private static ReceptionistHandler instance;

    public ReceptionistHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Receptionist file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static ReceptionistHandler getInstance() {
        if (instance == null) {
            instance = new ReceptionistHandler("data/receptionists.csv");
        }
        return instance;
    }

    public List<Receptionist> loadReceptionists() {
        String file = fileOperator.getFileName();
        List<Receptionist> list = new ArrayList<>();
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

                if (!roleStr.equals(Role.RECEPTIONIST.name())) {
                    CsvLoadReporter.report(file, lineNo, "Invalid role '" + p[6].trim() + "' (expected RECEPTIONIST).", line);
                    continue;
                }
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    CsvLoadReporter.report(file, lineNo, "Invalid active flag '" + p[7].trim() + "' (expected true/false).", line);
                    continue;
                }
                String normPhone = phone.replaceAll("[^0-9]", "");
                String normEmail = email.toLowerCase();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate receptionist ID '" + id + "'.", line);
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

                Receptionist r = new Receptionist(id, p[1].trim(), phone, email,
                        username, p[5].trim(), p[8].trim());
                r.setActive(Boolean.parseBoolean(activeStr));
                list.add(r);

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

    public void saveReceptionist(Receptionist receptionist) {
        if (receptionist == null) {
            throw new IllegalArgumentException("Receptionist cannot be null.");
        }
        fileOperator.save(receptionist);
    }

    public void saveAllReceptionists(List<Receptionist> list) {
        if (list == null) {
            throw new IllegalArgumentException("Receptionists list cannot be null.");
        }
        fileOperator.saveAll(list);
    }
}
