package backend.facade;

import backend.handler.DispensingManager;
import backend.handler.MedicalRecordManager;
import backend.handler.PharmacyManager;
import backend.handler.PrescriptionManager;
import backend.model.DispenseRecord;
import backend.model.MedicalRecord;
import backend.model.Medication;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.TestRequest;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Facade for the consultation-to-pharmacy workflow. It provides one simplified
 * entry point while delegating business rules and persistence to the managers.
 */
public class ConsultationPharmacyFacade {
    private final MedicalRecordManager medicalRecords;
    private final PrescriptionManager prescriptions;
    private final PharmacyManager pharmacy;
    private final DispensingManager dispensing;

    public ConsultationPharmacyFacade(MedicalRecordManager medicalRecords,
            PrescriptionManager prescriptions, PharmacyManager pharmacy,
            DispensingManager dispensing) {
        if (medicalRecords == null || prescriptions == null || pharmacy == null || dispensing == null) {
            throw new IllegalArgumentException("Facade dependencies cannot be null.");
        }
        this.medicalRecords = medicalRecords;
        this.prescriptions = prescriptions;
        this.pharmacy = pharmacy;
        this.dispensing = dispensing;
    }

    /** Creates a consultation record and persists it through MedicalRecordManager. */
    public MedicalRecord createConsultation(String id, String patientId, String doctorId,
            String appointmentId, LocalDateTime visitDateTime, String bloodPressure, int heartRate,
            double temperatureC, int oxygenSaturation, String symptoms, String diagnosis, String notes) {
        return medicalRecords.createMedicalRecord(id, patientId, doctorId, appointmentId, visitDateTime,
                bloodPressure, heartRate, temperatureC, oxygenSaturation, symptoms, diagnosis, notes);
    }

    /** Requests a test for an existing consultation record. */
    public TestRequest requestTest(String medicalRecordId, String testRequestId,
            String testName, String instructions) {
        return medicalRecords.requestTest(testRequestId, medicalRecordId, testName, instructions);
    }

    /** Creates a prescription using the patient, doctor and appointment on the consultation. */
    public Prescription createPrescriptionForConsultation(String medicalRecordId, String notes) {
        MedicalRecord record = medicalRecords.findById(medicalRecordId);
        if (record == null) throw new IllegalArgumentException("Medical record not found: " + medicalRecordId);
        return prescriptions.createPrescription(record.getPatientId(), record.getDoctorId(),
                record.getAppointmentId(), notes);
    }

    /** Adds an item to an existing prescription. */
    public void addPrescriptionItem(String prescriptionId, PrescriptionItem item) {
        prescriptions.addItem(prescriptionId, item);
    }

    /** Executes a dispensing operation through the dispensing business manager. */
    public DispenseRecord dispensePrescriptionItem(String prescriptionId, String itemId,
            String pharmacistId, int quantity) {
        return dispensing.dispenseItem(prescriptionId, itemId, pharmacistId, quantity);
    }

    /** Marks a requested laboratory test complete. */
    public void completeTest(String testRequestId) {
        medicalRecords.completeTestRequest(testRequestId);
    }

    /** Marks a requested laboratory test cancelled. */
    public void cancelTest(String testRequestId) {
        medicalRecords.cancelTestRequest(testRequestId);
    }

    public List<MedicalRecord> getPatientMedicalHistory(String patientId) {
        return medicalRecords.getMedicalHistory(patientId);
    }

    public List<DispenseRecord> getDispensingHistory(String prescriptionId) {
        return dispensing.getRecordsForPrescription(prescriptionId);
    }

    /** Finds a medication through the inventory manager. */
    public Medication findMedication(String medicationId) {
        return pharmacy.findById(medicationId);
    }

    /** Returns medications that have reached their reorder threshold. */
    public List<Medication> getLowStockMedications() {
        return pharmacy.getLowStockMedications();
    }

    /** Adds received stock through the inventory manager. */
    public void addMedicationStock(String medicationId, int quantity) {
        pharmacy.addStock(medicationId, quantity);
    }
}
