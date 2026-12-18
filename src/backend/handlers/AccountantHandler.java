package backend.handlers;

import backend.model.People.Staff.Accountant;
import backend.repository.FileOperator;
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
        List<Accountant> list = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();

        for (String line : fileOperator.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length != 9) {
                continue;
            }
            try {
                String id = p[0].trim();
                String activeStr = p[7].trim().toLowerCase();
                if (!activeStr.equals("true") && !activeStr.equals("false")) continue;
                if (!seenIds.add(id.toLowerCase())) continue;
                if (!seenUsernames.add(p[4].trim().toLowerCase())) continue;

                Accountant a = new Accountant(id, p[1].trim(), p[2].trim(), p[3].trim(),
                        p[4].trim(), p[5].trim(), p[8].trim());
                a.setActive(Boolean.parseBoolean(activeStr));
                list.add(a);
            } catch (RuntimeException ignored) {
                // Skip malformed CSV rows safely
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
