package backend.handlers;

import backend.model.DispenseRecord;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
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
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Dispensing log path cannot be empty.");
        }
        fileOperator = new FileOperator<>(filePath.trim());
    }

    public List<DispenseRecord> loadRecords() {
        String file = fileOperator.getFileName();
        List<DispenseRecord> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return result;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 7) {
                CsvLoadReporter.report(file, lineNo, "Expected 7 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (!ids.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate dispensing record ID '" + id + "'.", line);
                    continue;
                }
                result.add(new DispenseRecord(
                        id, p[1].trim(), p[2].trim(), p[3].trim(),
                        p[4].trim(), Integer.parseInt(p[5].trim()),
                        LocalDateTime.parse(p[6].trim())
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return result;
    }

    public void saveAll(List<DispenseRecord> records) {
        if (records == null) throw new IllegalArgumentException("Dispensing records cannot be null.");
        fileOperator.saveAll(records);
    }
}
