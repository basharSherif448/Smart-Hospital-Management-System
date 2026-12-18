package backend.model;

import backend.model.enums.PrescriptionStatus;
import backend.patterns.state.prescription.PrescriptionState;
import backend.patterns.state.prescription.PrescriptionStateFactory;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Prescription {
    private final String id;
    private final String patientId;
    private final String doctorId;
    private final String appointmentId;
    private final LocalDate issueDate;
    private final String notes;
    private PrescriptionState state;
    private final List<PrescriptionItem> items;

    public Prescription(String id, String patientId, String doctorId, String appointmentId,
                        LocalDate issueDate, String notes, PrescriptionStatus status,
                        List<PrescriptionItem> items) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(patientId)
                || !ValidationHelper.isValidString(doctorId)) {
            throw new IllegalArgumentException("Prescription, patient and doctor IDs cannot be empty.");
        }
        if (issueDate == null || status == null) {
            throw new IllegalArgumentException("Issue date and status cannot be null.");
        }
        this.id = id.trim();
        this.patientId = patientId.trim();
        this.doctorId = doctorId.trim();
        this.appointmentId = appointmentId == null ? "" : appointmentId.trim();
        this.issueDate = issueDate;
        this.notes = notes == null ? "" : notes.trim().replace(",", ";");
        this.state = PrescriptionStateFactory.from(status);
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        for (PrescriptionItem item : this.items) {
            if (item == null || !item.getPrescriptionId().equalsIgnoreCase(this.id)) {
                throw new IllegalArgumentException("Every item must belong to this prescription.");
            }
        }
    }

    public void addItem(PrescriptionItem item) {
        if (item == null || !item.getPrescriptionId().equalsIgnoreCase(id)) {
            throw new IllegalArgumentException("Item must belong to this prescription.");
        }
        if (state.getStatus() != PrescriptionStatus.PENDING) {
            throw new IllegalStateException("Items can only be added to a pending prescription.");
        }
        for (PrescriptionItem existing : items) {
            if (existing.getId().equalsIgnoreCase(item.getId())) {
                throw new IllegalArgumentException("Duplicate prescription item ID.");
            }
            if (existing.getMedicationId().equalsIgnoreCase(item.getMedicationId())) {
                throw new IllegalArgumentException("Medication " + item.getMedicationId()
                        + " is already listed on this prescription.");
            }
        }
        items.add(item);
    }

    public void markPartiallyDispensed() { state = state.markPartiallyDispensed(); }
    public void markDispensed() { state = state.markDispensed(); }
    public void reject() { state = state.reject(); }
    public void cancel() { state = state.cancel(); }
    public boolean canDispense() { return state.canDispense(); }
    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getAppointmentId() { return appointmentId; }
    public LocalDate getIssueDate() { return issueDate; }
    public String getNotes() { return notes; }
    public PrescriptionStatus getStatus() { return state.getStatus(); }
    public List<PrescriptionItem> getItems() { return new ArrayList<>(items); }

    public void setStatus(PrescriptionStatus status) {
        this.state = PrescriptionStateFactory.from(status);
    }

    @Override
    public String toString() {
        return id + "," + patientId + "," + doctorId + "," + appointmentId + "," +
                issueDate + "," + notes + "," + getStatus();
    }
}
