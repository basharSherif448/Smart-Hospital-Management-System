package backend.model;

import backend.util.ValidationHelper;
import java.time.LocalDateTime;

/** A consultation record belonging to one patient and one doctor. */
public class MedicalRecord {
    private final String id;
    private final String patientId;
    private final String doctorId;
    private final String appointmentId;
    private final LocalDateTime visitDateTime;
    private String bloodPressure;
    private int heartRate;
    private double temperatureC;
    private int oxygenSaturation;
    private String symptoms;
    private String diagnosis;
    private String notes;

    public MedicalRecord(String id, String patientId, String doctorId, String appointmentId,
                         LocalDateTime visitDateTime, String bloodPressure, int heartRate,
                         double temperatureC, int oxygenSaturation, String symptoms,
                         String diagnosis, String notes) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(patientId)
                || !ValidationHelper.isValidString(doctorId)) {
            throw new IllegalArgumentException("Medical record, patient and doctor IDs are required.");
        }
        if (visitDateTime == null) throw new IllegalArgumentException("Visit date/time is required.");
        this.id = clean(id);
        this.patientId = clean(patientId);
        this.doctorId = clean(doctorId);
        this.appointmentId = cleanNullable(appointmentId);
        this.visitDateTime = visitDateTime;
        setBloodPressure(bloodPressure);
        setHeartRate(heartRate);
        setTemperatureC(temperatureC);
        setOxygenSaturation(oxygenSaturation);
        setSymptoms(symptoms);
        setDiagnosis(diagnosis);
        setNotes(notes);
    }

    private static String clean(String value) { return value.trim().replace(',', ';').replace('\n', ' '); }
    private static String cleanNullable(String value) { return value == null ? "" : clean(value); }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getAppointmentId() { return appointmentId; }
    public LocalDateTime getVisitDateTime() { return visitDateTime; }
    public String getBloodPressure() { return bloodPressure; }
    public int getHeartRate() { return heartRate; }
    public double getTemperatureC() { return temperatureC; }
    public int getOxygenSaturation() { return oxygenSaturation; }
    public String getSymptoms() { return symptoms; }
    public String getDiagnosis() { return diagnosis; }
    public String getNotes() { return notes; }

    public void setBloodPressure(String value) {
        if (value == null) value = "";
        this.bloodPressure = cleanNullable(value);
    }
    public void setHeartRate(int value) {
        if (value < 0 || value > 300) throw new IllegalArgumentException("Heart rate must be between 0 and 300 bpm.");
        this.heartRate = value;
    }
    public void setTemperatureC(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 50) throw new IllegalArgumentException("Temperature must be between 0 and 50 C.");
        this.temperatureC = value;
    }
    public void setOxygenSaturation(int value) {
        if (value < 0 || value > 100) throw new IllegalArgumentException("Oxygen saturation must be between 0 and 100%.");
        this.oxygenSaturation = value;
    }
    public void setSymptoms(String value) { this.symptoms = cleanNullable(value); }
    public void setDiagnosis(String value) { this.diagnosis = cleanNullable(value); }
    public void setNotes(String value) { this.notes = cleanNullable(value); }

    @Override public String toString() {
        return id + "," + patientId + "," + doctorId + "," + appointmentId + "," + visitDateTime
                + "," + bloodPressure + "," + heartRate + "," + temperatureC + "," + oxygenSaturation
                + "," + symptoms + "," + diagnosis + "," + notes;
    }
}
