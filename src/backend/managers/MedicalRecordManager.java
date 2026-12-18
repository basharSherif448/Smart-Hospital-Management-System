package backend.managers;

import backend.handlers.MedicalRecordHandler;
import backend.model.MedicalRecord;
import backend.model.TestRequest;
import backend.model.TestRequestStatus;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Business operations for consultations, patient medical history and test requests. */
public class MedicalRecordManager {
    private final MedicalRecordHandler handler;
    private final List<MedicalRecord> records;
    private final List<TestRequest> testRequests;

    public MedicalRecordManager(MedicalRecordHandler handler) {
        if (handler == null) throw new IllegalArgumentException("MedicalRecordHandler cannot be null.");
        this.handler = handler;
        this.records = handler.loadMedicalRecords();
        this.testRequests = handler.loadTestRequests();
    }

    public synchronized MedicalRecord createMedicalRecord(String id, String patientId, String doctorId,
            String appointmentId, LocalDateTime visitDateTime, String bloodPressure, int heartRate,
            double temperatureC, int oxygenSaturation, String symptoms, String diagnosis, String notes) {
        if (findById(id) != null) throw new IllegalArgumentException("Medical record ID already exists: " + id);
        MedicalRecord record = new MedicalRecord(id, patientId, doctorId, appointmentId, visitDateTime,
                bloodPressure, heartRate, temperatureC, oxygenSaturation, symptoms, diagnosis, notes);
        records.add(record);
        try { handler.saveAllMedicalRecords(records); }
        catch (RuntimeException failure) { records.remove(record); throw failure; }
        return record;
    }

    public synchronized void updateClinicalDetails(String recordId, String bloodPressure, int heartRate,
            double temperatureC, int oxygenSaturation, String symptoms, String diagnosis, String notes) {
        MedicalRecord record = requireRecord(recordId);
        String oldBP = record.getBloodPressure(), oldSymptoms = record.getSymptoms();
        String oldDiagnosis = record.getDiagnosis(), oldNotes = record.getNotes();
        int oldHR = record.getHeartRate(), oldOxygen = record.getOxygenSaturation();
        double oldTemp = record.getTemperatureC();
        try {
            record.setBloodPressure(bloodPressure); record.setHeartRate(heartRate);
            record.setTemperatureC(temperatureC); record.setOxygenSaturation(oxygenSaturation);
            record.setSymptoms(symptoms); record.setDiagnosis(diagnosis); record.setNotes(notes);
            handler.saveAllMedicalRecords(records);
        } catch (RuntimeException failure) {
            record.setBloodPressure(oldBP); record.setHeartRate(oldHR); record.setTemperatureC(oldTemp);
            record.setOxygenSaturation(oldOxygen); record.setSymptoms(oldSymptoms);
            record.setDiagnosis(oldDiagnosis); record.setNotes(oldNotes);
            throw failure;
        }
    }

    public synchronized TestRequest requestTest(String id, String medicalRecordId, String testName, String instructions) {
        MedicalRecord record = requireRecord(medicalRecordId);
        if (findTestById(id) != null) throw new IllegalArgumentException("Test request ID already exists: " + id);
        TestRequest request = new TestRequest(id, record.getId(), record.getPatientId(), record.getDoctorId(),
                testName, instructions, LocalDateTime.now(), TestRequestStatus.REQUESTED);
        testRequests.add(request);
        try { handler.saveAllTestRequests(testRequests); }
        catch (RuntimeException failure) { testRequests.remove(request); throw failure; }
        return request;
    }

    public synchronized void completeTestRequest(String requestId) { changeTestStatus(requestId, true); }
    public synchronized void cancelTestRequest(String requestId) { changeTestStatus(requestId, false); }

    private void changeTestStatus(String id, boolean complete) {
        TestRequest request = findTestById(id);
        if (request == null) throw new IllegalArgumentException("Test request not found: " + id);
        TestRequestStatus old = request.getStatus();
        try {
            if (complete) request.markCompleted(); else request.cancel();
            handler.saveAllTestRequests(testRequests);
        } catch (RuntimeException failure) {
            request.setStatus(old);
            throw failure;
        }
    }

    public synchronized MedicalRecord findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (MedicalRecord r : records) if (r.getId().equalsIgnoreCase(id.trim())) return r;
        return null;
    }
    public synchronized TestRequest findTestById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (TestRequest r : testRequests) if (r.getId().equalsIgnoreCase(id.trim())) return r;
        return null;
    }
    public synchronized List<MedicalRecord> getMedicalHistory(String patientId) {
        List<MedicalRecord> result = new ArrayList<>();
        if (!ValidationHelper.isValidString(patientId)) return result;
        for (MedicalRecord r : records) if (r.getPatientId().equalsIgnoreCase(patientId.trim())) result.add(r);
        return result;
    }
    public synchronized List<TestRequest> getTestsForMedicalRecord(String medicalRecordId) {
        List<TestRequest> result = new ArrayList<>();
        if (!ValidationHelper.isValidString(medicalRecordId)) return result;
        for (TestRequest r : testRequests) if (r.getMedicalRecordId().equalsIgnoreCase(medicalRecordId.trim())) result.add(r);
        return result;
    }
    public synchronized List<MedicalRecord> getAllMedicalRecords() { return new ArrayList<>(records); }
    public synchronized List<TestRequest> getAllTestRequests() { return new ArrayList<>(testRequests); }
    public synchronized void saveChanges() {
        handler.saveAllMedicalRecords(records);
        handler.saveAllTestRequests(testRequests);
    }
    public synchronized String generateNextMedicalRecordId() {
        return "MR-" + (nextNumber(records, true) + 1);
    }
    public synchronized String generateNextTestRequestId() {
        return "TR-" + (nextNumber(testRequests, false) + 1);
    }
    private int nextNumber(List<?> list, boolean medical) {
        int max = 1000;
        for (Object value : list) {
            String id = medical ? ((MedicalRecord) value).getId() : ((TestRequest) value).getId();
            String prefix = medical ? "MR-" : "TR-";
            if (id.regionMatches(true, 0, prefix, 0, prefix.length())) {
                try { max = Math.max(max, Integer.parseInt(id.substring(prefix.length()))); }
                catch (NumberFormatException ignored) { }
            }
        }
        return max;
    }
    private MedicalRecord requireRecord(String id) {
        MedicalRecord record = findById(id);
        if (record == null) throw new IllegalArgumentException("Medical record not found: " + id);
        return record;
    }
}
