package backend.patterns.facade;

import backend.managers.DispensingManager;
import backend.managers.MedicalRecordManager;
import backend.managers.PharmacyManager;
import backend.managers.PrescriptionManager;
import backend.model.DispenseRecord;
import backend.model.MedicalRecord;
import backend.model.Medication;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.TestRequest;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Facade for the consultation-to-pharmacy workflow.
 * Provides one simplified entry point and delegates the actual business rules
 * and persistence to the existing managers.
 *
 * Requires the Part 3 pharmacy/dispensing classes as well as Part 4 consultation classes.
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

    public MedicalRecord createConsultation(String id, String patientId, String doctorId,
            String appointmentId, LocalDateTime visitDateTime, String bloodPressure, int heartRate,
            double temperatureC, int oxygenSaturation, String symptoms, String diagnosis, String notes) {
        return medicalRecords.createMedicalRecord(id, patientId, doctorId, appointmentId, visitDateTime,
                bloodPressure, heartRate, temperatureC, oxygenSaturation, symptoms, diagnosis, notes);
    }

    public TestRequest requestTest(String medicalRecordId, String testRequestId,
            String testName, String instructions) {
        return medicalRecords.requestTest(testRequestId, medicalRecordId, testName, instructions);
    }

    public Prescription createPrescriptionForConsultation(String medicalRecordId, String notes) {
        MedicalRecord record = medicalRecords.findById(medicalRecordId);
        if (record == null) {
            throw new IllegalArgumentException("Medical record not found: " + medicalRecordId);
        }
        return prescriptions.createPrescription(record.getPatientId(), record.getDoctorId(),
                record.getAppointmentId(), notes);
    }

    public void addPrescriptionItem(String prescriptionId, PrescriptionItem item) {
        prescriptions.addItem(prescriptionId, item);
    }

    public DispenseRecord dispensePrescriptionItem(String prescriptionId, String itemId,
            String pharmacistId, int quantity) {
        return dispensing.dispenseItem(prescriptionId, itemId, pharmacistId, quantity);
    }

    public void completeTest(String testRequestId) {
        medicalRecords.completeTestRequest(testRequestId);
    }

    public void cancelTest(String testRequestId) {
        medicalRecords.cancelTestRequest(testRequestId);
    }

    public List<MedicalRecord> getPatientMedicalHistory(String patientId) {
        return medicalRecords.getMedicalHistory(patientId);
    }

    public List<DispenseRecord> getDispensingHistory(String prescriptionId) {
        return dispensing.getRecordsForPrescription(prescriptionId);
    }

    public Medication findMedication(String medicationId) {
        return pharmacy.findById(medicationId);
    }

    public List<Medication> getLowStockMedications() {
        return pharmacy.getLowStockMedications();
    }

    public void addMedicationStock(String medicationId, int quantity) {
        pharmacy.addStock(medicationId, quantity);
    }
}
