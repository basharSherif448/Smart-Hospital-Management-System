package backend.patterns.builder;

import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.enums.PrescriptionStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionBuilder {
    private String id;
    private String patientId;
    private String doctorId;
    private String appointmentId = "";
    private LocalDate issueDate = LocalDate.now();
    private String notes = "";
    private final List<PrescriptionItem> items = new ArrayList<>();

    public PrescriptionBuilder setId(String id) {
        this.id = id;
        return this;
    }

    public PrescriptionBuilder setPatientId(String patientId) {
        this.patientId = patientId;
        return this;
    }

    public PrescriptionBuilder setDoctorId(String doctorId) {
        this.doctorId = doctorId;
        return this;
    }

    public PrescriptionBuilder setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId == null ? "" : appointmentId;
        return this;
    }

    public PrescriptionBuilder setIssueDate(LocalDate issueDate) {
        if (issueDate != null) {
            this.issueDate = issueDate;
        }
        return this;
    }

    public PrescriptionBuilder setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
        return this;
    }

    public PrescriptionBuilder addItem(PrescriptionItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Prescription item cannot be null.");
        }
        if (id == null || !item.getPrescriptionId().equalsIgnoreCase(id.trim())) {
            throw new IllegalArgumentException("Item must belong to the prescription ID set in the builder.");
        }
        for (PrescriptionItem existing : items) {
            if (existing.getId().equalsIgnoreCase(item.getId())) {
                throw new IllegalArgumentException("Duplicate prescription item ID: " + item.getId());
            }
            if (existing.getMedicationId().equalsIgnoreCase(item.getMedicationId())) {
                throw new IllegalArgumentException("Medication " + item.getMedicationId()
                        + " is already added to this prescription.");
            }
        }
        items.add(item);
        return this;
    }

    public PrescriptionBuilder addItem(String itemId, String medicationId, String dosage,
                                       String frequency, int durationDays, String instructions,
                                       int quantityPrescribed) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalStateException("Set the prescription ID before adding items.");
        }
        PrescriptionItem item = new PrescriptionItem(itemId, id, medicationId, dosage,
                frequency, durationDays, instructions, quantityPrescribed, 0);
        return addItem(item);
    }

    public Prescription build() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalStateException("Prescription ID is required.");
        }
        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalStateException("Patient ID is required.");
        }
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalStateException("Doctor ID is required.");
        }
        if (items.isEmpty()) {
            throw new IllegalStateException("A prescription must contain at least one item.");
        }
        return new Prescription(id, patientId, doctorId, appointmentId, issueDate,
                notes, PrescriptionStatus.PENDING, items);
    }
}
