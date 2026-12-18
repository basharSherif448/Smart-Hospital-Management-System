package backend.model;

import backend.model.enums.Priority;
import backend.model.enums.QueueStatus;
import backend.util.ValidationHelper;
import java.time.LocalTime;

public class QueueTicket {
    private String tokenNumber;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private Priority priority;
    private LocalTime checkInTime;
    private QueueStatus status;
    private int noShowAttempts;

    public QueueTicket(String tokenNumber, String appointmentId, String patientId, String doctorId,
                       Priority priority, LocalTime checkInTime, QueueStatus status, int noShowAttempts) {
        setTokenNumber(tokenNumber);
        setAppointmentId(appointmentId);
        setPatientId(patientId);
        setDoctorId(doctorId);
        setPriority(priority);
        setCheckInTime(checkInTime);
        setStatus(status);
        setNoShowAttempts(noShowAttempts);
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        if (!ValidationHelper.isValidString(tokenNumber)) {
            throw new IllegalArgumentException("Token number cannot be empty.");
        }
        this.tokenNumber = tokenNumber.trim();
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        if (!ValidationHelper.isValidString(appointmentId)) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }
        this.appointmentId = appointmentId.trim();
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

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority cannot be null.");
        }
        this.priority = priority;
    }

    public LocalTime getCheckInTime() {
        return checkInTime;
    }

    public void setCheckInTime(LocalTime checkInTime) {
        if (checkInTime == null) {
            throw new IllegalArgumentException("Check-in time cannot be null.");
        }
        this.checkInTime = checkInTime;
    }

    public QueueStatus getStatus() {
        return status;
    }

    public void setStatus(QueueStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Queue status cannot be null.");
        }
        this.status = status;
    }

    public int getNoShowAttempts() {
        return noShowAttempts;
    }

    public void setNoShowAttempts(int noShowAttempts) {
        if (noShowAttempts < 0) {
            throw new IllegalArgumentException("No-show attempts cannot be negative.");
        }
        this.noShowAttempts = noShowAttempts;
    }

    @Override
    public String toString() {
        return tokenNumber + "," + appointmentId + "," + patientId + "," + doctorId + "," +
               priority + "," + checkInTime + "," + status + "," + noShowAttempts;
    }
}