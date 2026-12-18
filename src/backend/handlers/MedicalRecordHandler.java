package backend.handlers;

import backend.model.MedicalRecord;
import backend.model.TestRequest;
import backend.model.enums.TestRequestStatus;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** CSV persistence for medical records and diagnostic test requests. */
public class MedicalRecordHandler {
    private final FileOperator<MedicalRecord> recordFile;
    private final FileOperator<TestRequest> testFile;

    public MedicalRecordHandler(String medicalRecordsPath, String testRequestsPath) {
        if (!ValidationHelper.isValidString(medicalRecordsPath) || !ValidationHelper.isValidString(testRequestsPath))
            throw new IllegalArgumentException("Medical record and test request CSV paths are required.");
        recordFile = new FileOperator<>(medicalRecordsPath.trim());
        testFile = new FileOperator<>(testRequestsPath.trim());
    }

    public List<MedicalRecord> loadMedicalRecords() {
        List<MedicalRecord> result = new ArrayList<>();
        for (String line : recordFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 12) continue;
            try {
                if (containsRecordId(result, p[0])) continue;
                result.add(new MedicalRecord(p[0], p[1], p[2], p[3], LocalDateTime.parse(p[4]), p[5],
                        Integer.parseInt(p[6]), Double.parseDouble(p[7]), Integer.parseInt(p[8]),
                        p[9], p[10], p[11]));
            } catch (RuntimeException ignored) { /* Skip malformed rows, keep loading valid records. */ }
        }
        return result;
    }

    public List<TestRequest> loadTestRequests() {
        List<TestRequest> result = new ArrayList<>();
        for (String line : testFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 8) continue;
            try {
                if (containsTestId(result, p[0])) continue;
                result.add(new TestRequest(p[0], p[1], p[2], p[3], p[4], p[5], LocalDateTime.parse(p[6]),
                        TestRequestStatus.valueOf(p[7].trim().toUpperCase())));
            } catch (RuntimeException ignored) { /* Skip malformed rows. */ }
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
    private boolean containsRecordId(List<MedicalRecord> list, String id) {
        for (MedicalRecord r : list) if (r.getId().equalsIgnoreCase(id.trim())) return true;
        return false;
    }
    private boolean containsTestId(List<TestRequest> list, String id) {
        for (TestRequest r : list) if (r.getId().equalsIgnoreCase(id.trim())) return true;
        return false;
    }
}
