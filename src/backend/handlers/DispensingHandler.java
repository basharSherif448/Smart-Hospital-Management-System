package backend.handlers;

import backend.model.DispenseRecord;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence for the pharmacy dispensing audit log. */
public class DispensingHandler {
    private final FileOperator<DispenseRecord> fileOperator;
    public DispensingHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath))
            throw new IllegalArgumentException("Dispensing log path cannot be empty.");
        fileOperator = new FileOperator<>(filePath.trim());
    }
    public List<DispenseRecord> loadRecords() {
        List<DispenseRecord> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (String line : fileOperator.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 7) continue;
            try {
                if (!ids.add(p[0].trim().toLowerCase())) continue;
                result.add(new DispenseRecord(p[0].trim(),p[1].trim(),p[2].trim(),p[3].trim(),
                        p[4].trim(),Integer.parseInt(p[5].trim()),LocalDateTime.parse(p[6].trim())));
            } catch (RuntimeException ignored) { /* Ignore malformed rows; preserve other records. */ }
        }
        return result;
    }
    public void saveAll(List<DispenseRecord> records) {
        if (records == null) throw new IllegalArgumentException("Dispensing records cannot be null.");
        fileOperator.saveAll(records);
    }
}
