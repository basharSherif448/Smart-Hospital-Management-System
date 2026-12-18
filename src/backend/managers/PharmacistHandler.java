package backend.managers;

import backend.model.Pharmacist;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and writes pharmacist records in pharmacists.csv. */
public class PharmacistHandler {
    private final FileOperator<Pharmacist> fileOperator;

    public PharmacistHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Pharmacist file path cannot be empty.");
        }
        fileOperator = new FileOperator<>(filePath.trim());
    }

    public List<Pharmacist> loadAll() {
        List<Pharmacist> pharmacists = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (String line : fileOperator.load()) {
            if (line == null || line.trim().isEmpty()
                    || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 4) continue;
            try {
                String id = p[0].trim();
                if (!ids.add(id.toLowerCase())) continue;
                pharmacists.add(new Pharmacist(id, p[1].trim(), p[2].trim(),
                        Boolean.parseBoolean(p[3].trim())));
            } catch (RuntimeException ignored) {
                // Ignore malformed rows and continue loading valid pharmacist records.
            }
        }
        return pharmacists;
    }

    public void saveAll(List<Pharmacist> pharmacists) {
        if (pharmacists == null) {
            throw new IllegalArgumentException("Pharmacist list cannot be null.");
        }
        fileOperator.saveAll(pharmacists);
    }
}
