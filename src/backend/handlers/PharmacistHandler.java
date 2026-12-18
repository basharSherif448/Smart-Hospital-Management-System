package backend.handlers;

import backend.model.People.Staff.Pharmacist;
import backend.repository.FileOperator;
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
        List<Pharmacist> pharmacists = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();

        for (String line : fileOperator.load()) {
            if (line == null || line.trim().isEmpty()
                    || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 9) continue;
            try {
                String id = p[0].trim();
                String activeStr = p[7].trim().toLowerCase();
                if (!activeStr.equals("true") && !activeStr.equals("false")) continue;
                if (!seenIds.add(id.toLowerCase())) continue;
                if (!seenUsernames.add(p[4].trim().toLowerCase())) continue;

                Pharmacist ph = new Pharmacist(
                        id, p[1].trim(), p[2].trim(), p[3].trim(),
                        p[4].trim(), p[5].trim(), p[8].trim()
                );
                ph.setActive(Boolean.parseBoolean(activeStr));
                pharmacists.add(ph);
            } catch (RuntimeException ignored) {
                // Ignore malformed rows and continue loading valid pharmacist records.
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
