package backend.handlers;

import backend.model.MedicalRecord;
import backend.model.TestRequest;
import backend.model.enums.TestRequestStatus;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence for medical records and diagnostic test requests. */
public class MedicalRecordHandler {
    private final FileOperator<MedicalRecord> recordFile;
    private final FileOperator<TestRequest> testFile;

    public MedicalRecordHandler(String medicalRecordsPath, String testRequestsPath) {
        if (!ValidationHelper.isValidString(medicalRecordsPath) || !ValidationHelper.isValidString(testRequestsPath)) {
            throw new IllegalArgumentException("Medical record and test request CSV paths are required.");
        }
        recordFile = new FileOperator<>(medicalRecordsPath.trim());
        testFile = new FileOperator<>(testRequestsPath.trim());
    }

    public List<MedicalRecord> loadMedicalRecords() {
        String file = recordFile.getFileName();
        List<MedicalRecord> result = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        List<String> lines;
        try {
            lines = recordFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return result;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 12) {
                CsvLoadReporter.report(file, lineNo, "Expected 12 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate medical record ID '" + id + "'.", line);
                    continue;
                }
                result.add(new MedicalRecord(
                        id, p[1], p[2], p[3], LocalDateTime.parse(p[4].trim()), p[5],
                        Integer.parseInt(p[6].trim()), Double.parseDouble(p[7].trim()),
                        Integer.parseInt(p[8].trim()), p[9], p[10], p[11]
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return result;
    }

    public List<TestRequest> loadTestRequests() {
        String file = testFile.getFileName();
        List<TestRequest> result = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        List<String> lines;
        try {
            lines = testFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return result;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 8) {
                CsvLoadReporter.report(file, lineNo, "Expected 8 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate test request ID '" + id + "'.", line);
                    continue;
                }
                result.add(new TestRequest(
                        id, p[1], p[2], p[3], p[4], p[5],
                        LocalDateTime.parse(p[6].trim()),
                        TestRequestStatus.valueOf(p[7].trim().toUpperCase())
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return result;
    }

    public void saveMedicalRecord(MedicalRecord record) {
        if (record == null) throw new IllegalArgumentException("Cannot save a null medical record.");
        recordFile.save(record);
    }

    public void saveAllMedicalRecords(List<MedicalRecord> records) {
        if (records == null) throw new IllegalArgumentException("Medical record list cannot be null.");
        recordFile.saveAll(records);
    }

    public void saveAllTestRequests(List<TestRequest> requests) {
        if (requests == null) throw new IllegalArgumentException("Test request list cannot be null.");
        testFile.saveAll(requests);
    }
}
