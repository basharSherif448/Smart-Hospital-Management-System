package backend.model;

import backend.util.ValidationHelper;

public class PrescriptionItem {
    private final String id;
    private final String prescriptionId;
    private final String medicationId;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;
    private final int quantityPrescribed;
    private int quantityDispensed;

    public PrescriptionItem(String id, String prescriptionId, String medicationId,
                            String dosage, String frequency, int durationDays,
                            String instructions, int quantityPrescribed, int quantityDispensed) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(prescriptionId)
                || !ValidationHelper.isValidString(medicationId)) {
            throw new IllegalArgumentException("Item, prescription and medication IDs cannot be empty.");
        }
        if (!ValidationHelper.isValidString(dosage) || !ValidationHelper.isValidString(frequency)) {
            throw new IllegalArgumentException("Dosage and frequency cannot be empty.");
        }
        if (durationDays <= 0 || durationDays > 365) {
            throw new IllegalArgumentException("Duration must be between 1 and 365 days.");
        }
        if (quantityPrescribed <= 0 || quantityPrescribed > 1000) {
            throw new IllegalArgumentException("Prescribed quantity must be between 1 and 1000.");
        }
        if (quantityDispensed < 0 || quantityDispensed > quantityPrescribed) {
            throw new IllegalArgumentException("Dispensed quantity must be between 0 and prescribed quantity.");
        }
        this.id = id.trim();
        this.prescriptionId = prescriptionId.trim();
        this.medicationId = medicationId.trim();
        this.dosage = clean(dosage);
        this.frequency = clean(frequency);
        this.durationDays = durationDays;
        this.instructions = instructions == null ? "" : clean(instructions);
        this.quantityPrescribed = quantityPrescribed;
        this.quantityDispensed = quantityDispensed;
    }

    private String clean(String value) { return value.trim().replace(",", ";"); }
    public String getId() { return id; }
    public String getPrescriptionId() { return prescriptionId; }
    public String getMedicationId() { return medicationId; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public int getQuantityPrescribed() { return quantityPrescribed; }
    public int getQuantityDispensed() { return quantityDispensed; }
    public int getRemainingQuantity() { return quantityPrescribed - quantityDispensed; }

    public void setQuantityDispensed(int quantity) {
        if (quantity < 0 || quantity > quantityPrescribed) {
            throw new IllegalArgumentException("Invalid dispensed quantity.");
        }
        this.quantityDispensed = quantity;
    }

    @Override
    public String toString() {
        return id + "," + prescriptionId + "," + medicationId + "," + dosage + "," + frequency + "," +
                durationDays + "," + instructions + "," + quantityPrescribed + "," + quantityDispensed;
    }
}
