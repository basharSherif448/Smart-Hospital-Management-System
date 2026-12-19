package backend.handlers;

import backend.model.People.Staff.Pharmacist;
import backend.model.enums.Role;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and writes full pharmacist user accounts in pharmacists.csv. */
public class PharmacistHandler {
    private final FileOperator<Pharmacist> fileOperator;
    private static PharmacistHandler instance;

    public PharmacistHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Pharmacist file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static PharmacistHandler getInstance() {
        if (instance == null) {
            instance = new PharmacistHandler("data/pharmacists.csv");
        }
        return instance;
    }

    public List<Pharmacist> loadAll() {
        String file = fileOperator.getFileName();
        List<Pharmacist> pharmacists = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return pharmacists;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty()
                    || line.trim().toLowerCase().startsWith("id,")) continue;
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

                if (!roleStr.equals(Role.PHARMACIST.name())) {
                    CsvLoadReporter.report(file, lineNo, "Invalid role '" + p[6].trim() + "' (expected PHARMACIST).", line);
                    continue;
                }
                if (!activeStr.equals("true") && !activeStr.equals("false")) {
                    CsvLoadReporter.report(file, lineNo, "Invalid active flag '" + p[7].trim() + "' (expected true/false).", line);
                    continue;
                }
                String normPhone = phone.replaceAll("[^0-9]", "");
                String normEmail = email.toLowerCase();
                if (seenIds.contains(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate pharmacist ID '" + id + "'.", line);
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

                Pharmacist ph = new Pharmacist(
                        id, p[1].trim(), phone, email,
                        username, p[5].trim(), p[8].trim()
                );
                ph.setActive(Boolean.parseBoolean(activeStr));
                pharmacists.add(ph);

                seenIds.add(id.toLowerCase());
                seenUsernames.add(username.toLowerCase());
                if (!normPhone.isEmpty()) seenPhones.add(normPhone);
                if (!normEmail.isEmpty()) seenEmails.add(normEmail);
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return pharmacists;
    }

    public void savePharmacist(Pharmacist pharmacist) {
        if (pharmacist == null) {
            throw new IllegalArgumentException("Pharmacist cannot be null.");
        }
        fileOperator.save(pharmacist);
    }

    public void saveAll(List<Pharmacist> pharmacists) {
        if (pharmacists == null) {
            throw new IllegalArgumentException("Pharmacist list cannot be null.");
        }
        fileOperator.saveAll(pharmacists);
    }
}
