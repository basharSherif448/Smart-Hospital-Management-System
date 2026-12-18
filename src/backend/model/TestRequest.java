package backend.model;

import backend.model.enums.TestRequestStatus;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;

/** A diagnostic test requested during a consultation. */
public class TestRequest {
    private final String id;
    private final String medicalRecordId;
    private final String patientId;
    private final String doctorId;
    private final String testName;
    private final String instructions;
    private final LocalDateTime requestedAt;
    private TestRequestStatus status;

    public TestRequest(String id, String medicalRecordId, String patientId, String doctorId,
                       String testName, String instructions, LocalDateTime requestedAt,
                       TestRequestStatus status) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(medicalRecordId)
                || !ValidationHelper.isValidString(patientId) || !ValidationHelper.isValidString(doctorId)
                || !ValidationHelper.isValidString(testName)) {
            throw new IllegalArgumentException("Test, medical record, patient, doctor and test name are required.");
        }
        if (requestedAt == null || status == null) throw new IllegalArgumentException("Request date and status are required.");
        this.id = clean(id);
        this.medicalRecordId = clean(medicalRecordId);
        this.patientId = clean(patientId);
        this.doctorId = clean(doctorId);
        this.testName = clean(testName);
        this.instructions = instructions == null ? "" : clean(instructions);
        this.requestedAt = requestedAt;
        this.status = status;
    }

    private static String clean(String value) { return value.trim().replace(',', ';').replace('\n', ' '); }
    public String getId() { return id; }
    public String getMedicalRecordId() { return medicalRecordId; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getTestName() { return testName; }
    public String getInstructions() { return instructions; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public TestRequestStatus getStatus() { return status; }
    public void markCompleted() {
        if (status != TestRequestStatus.REQUESTED) throw new IllegalStateException("Only requested tests can be completed.");
        status = TestRequestStatus.COMPLETED;
    }
    public void cancel() {
        if (status != TestRequestStatus.REQUESTED) throw new IllegalStateException("Only requested tests can be cancelled.");
        status = TestRequestStatus.CANCELLED;
    }
    public void setStatus(TestRequestStatus value) {
        if (value == null) throw new IllegalArgumentException("Test request status cannot be null.");
        status = value;
    }
    @Override public String toString() {
        return id + "," + medicalRecordId + "," + patientId + "," + doctorId + "," + testName
                + "," + instructions + "," + requestedAt + "," + status;
    }
}
