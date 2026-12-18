package backend.model;

import backend.model.enums.AppointmentStatus;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.time.LocalTime;

public class Appointment {
    private String id;
    private String patientId;
    private String doctorId;
    private String departmentId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentStatus status;
    private String notes;

    public Appointment(String id, String patientId, String doctorId, String departmentId,
                       LocalDate date, LocalTime startTime, LocalTime endTime,
                       AppointmentStatus status, String notes) {
        setId(id);
        setPatientId(patientId);
        setDoctorId(doctorId);
        setDepartmentId(departmentId);
        setDate(date);
        setTimeRange(startTime, endTime);
        setStatus(status);
        setNotes(notes);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (!ValidationHelper.isValidString(id)) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }
        this.id = id.trim();
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        if (!ValidationHelper.isValidString(patientId)) {
            throw new IllegalArgumentException("Patient ID cannot be empty.");
        }
        this.patientId = patientId.trim();
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        if (!ValidationHelper.isValidString(doctorId)) {
            throw new IllegalArgumentException("Doctor ID cannot be empty.");
        }
        this.doctorId = doctorId.trim();
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        if (!ValidationHelper.isValidString(departmentId)) {
            throw new IllegalArgumentException("Department ID cannot be empty.");
        }
        this.departmentId = departmentId.trim();
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Appointment date cannot be null.");
        }
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setTimeRange(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Appointment end time must be after start time.");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Appointment status cannot be null.");
        }
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = (notes == null) ? "" : notes.trim().replace(",", ";");
    }

    @Override
    public String toString() {
        return id + "," + patientId + "," + doctorId + "," + departmentId + "," +
               date + "," + startTime + "," + endTime + "," + status + "," + notes;
    }
}