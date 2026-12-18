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
        if (visitDateTime.isAfter(LocalDateTime.now().plusMinutes(5))) {
            throw new IllegalArgumentException("Consultation visit date/time cannot be in the future.");
        }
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
        if (!ValidationHelper.isValidBloodPressure(value)) {
            throw new IllegalArgumentException(
                    "Invalid blood pressure. Use SYS/DIA format (e.g. 120/80) with systolic 50-260, diastolic 30-160, and systolic > diastolic.");
        }
        this.bloodPressure = clean(value);
    }
    public void setHeartRate(int value) {
        if (value < 30 || value > 250) {
            throw new IllegalArgumentException("Heart rate must be between 30 and 250 bpm.");
        }
        this.heartRate = value;
    }
    public void setTemperatureC(double value) {
        if (!Double.isFinite(value) || value < 30.0 || value > 45.0) {
            throw new IllegalArgumentException("Body temperature must be between 30.0 and 45.0 °C.");
        }
        this.temperatureC = Math.round(value * 10.0) / 10.0;
    }
    public void setOxygenSaturation(int value) {
        if (value < 50 || value > 100) {
            throw new IllegalArgumentException("Oxygen saturation (SpO2) must be between 50 and 100%.");
        }
        this.oxygenSaturation = value;
    }
    public void setSymptoms(String value) {
        if (!ValidationHelper.isValidString(value)) {
            throw new IllegalArgumentException("Symptoms cannot be empty.");
        }
        this.symptoms = clean(value);
    }
    public void setDiagnosis(String value) {
        if (!ValidationHelper.isValidString(value)) {
            throw new IllegalArgumentException("Diagnosis cannot be empty.");
        }
        this.diagnosis = clean(value);
    }
    public void setNotes(String value) { this.notes = cleanNullable(value); }

    @Override public String toString() {
        return id + "," + patientId + "," + doctorId + "," + appointmentId + "," + visitDateTime
                + "," + bloodPressure + "," + heartRate + "," + temperatureC + "," + oxygenSaturation
                + "," + symptoms + "," + diagnosis + "," + notes;
    }
}
