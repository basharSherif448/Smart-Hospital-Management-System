package backend.managers;

import backend.handlers.PrescriptionHandler;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.PrescriptionStatus;
import backend.patterns.builder.PrescriptionBuilder;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionManager {
    private final PrescriptionHandler handler;
    private final List<Prescription> prescriptions;

    public PrescriptionManager(PrescriptionHandler handler) {
        if (handler == null) throw new IllegalArgumentException("PrescriptionHandler cannot be null.");
        this.handler = handler;
        this.prescriptions = handler.loadPrescriptions();
    }

    public synchronized Prescription createPrescription(String patientId, String doctorId,
                                                         String appointmentId, String notes) {
        if (!ValidationHelper.isValidString(patientId) || !ValidationHelper.isValidString(doctorId)) {
            throw new IllegalArgumentException("Patient ID and doctor ID are required.");
        }
        String id = generateNextPrescriptionId();
        Prescription prescription = new Prescription(id, patientId, doctorId, appointmentId,
                LocalDate.now(), notes, PrescriptionStatus.PENDING, new ArrayList<>());
        prescriptions.add(prescription);
        saveWithRollback(prescription);
        return prescription;
    }

    public synchronized Prescription createPrescription(PrescriptionBuilder builder) {
        if (builder == null) {
            throw new IllegalArgumentException("PrescriptionBuilder cannot be null.");
        }
        Prescription prescription = builder.build();
        if (findById(prescription.getId()) != null) {
            throw new IllegalArgumentException("Prescription ID already exists: " + prescription.getId());
        }
        prescriptions.add(prescription);
        try {
            handler.saveAllPrescriptions(prescriptions);
        } catch (RuntimeException e) {
            prescriptions.remove(prescription);
            throw e;
        }
        return prescription;
    }

    public synchronized void addItem(String prescriptionId, PrescriptionItem item) {
        Prescription prescription = requirePrescription(prescriptionId);
        prescription.addItem(item);
        saveWithRollback(prescription);
    }

    public synchronized void rejectPrescription(String id) {
        Prescription prescription = requirePrescription(id);
        prescription.reject();
        saveWithRollback(prescription);
    }

    public synchronized void cancelPrescription(String id) {
        Prescription prescription = requirePrescription(id);
        prescription.cancel();
        saveWithRollback(prescription);
    }

    /** Persist current prescription and item changes after dispensing. */
    public synchronized void saveChanges() {
        handler.saveAllPrescriptions(prescriptions);
    }

    public Prescription findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Prescription p : prescriptions) if (p.getId().equalsIgnoreCase(id.trim())) return p;
        return null;
    }

    public List<Prescription> getPrescriptionsByPatient(String patientId) {
        List<Prescription> result = new ArrayList<>();
        if (!ValidationHelper.isValidString(patientId)) return result;
        for (Prescription p : prescriptions) if (p.getPatientId().equalsIgnoreCase(patientId.trim())) result.add(p);
        return result;
    }

    public List<Prescription> getAllPrescriptions() { return new ArrayList<>(prescriptions); }

    public String generateNextPrescriptionId() {
        int max = 1000;
        for (Prescription p : prescriptions) {
            if (p.getId().startsWith("RX-")) {
                try { max = Math.max(max, Integer.parseInt(p.getId().substring(3))); }
                catch (NumberFormatException ignored) { }
            }
        }
        return "RX-" + (max + 1);
    }

    private Prescription requirePrescription(String id) {
        Prescription p = findById(id);
        if (p == null) throw new IllegalArgumentException("Prescription not found: " + id);
        return p;
    }

    private void saveWithRollback(Prescription changed) {
        try { handler.saveAllPrescriptions(prescriptions); }
        catch (RuntimeException e) {
            prescriptions.clear();
            prescriptions.addAll(handler.loadPrescriptions());
            throw e;
        }
    }
}
