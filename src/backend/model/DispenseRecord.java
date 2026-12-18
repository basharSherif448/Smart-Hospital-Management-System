package backend.model;

import backend.util.ValidationHelper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Immutable audit record for one prescription-item dispensing operation. */
public class DispenseRecord {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private final String id, prescriptionId, prescriptionItemId, medicationId, pharmacistId;
    private final int quantity;
    private final LocalDateTime dispensedAt;

    public DispenseRecord(String id, String prescriptionId, String prescriptionItemId,
                          String medicationId, String pharmacistId, int quantity,
                          LocalDateTime dispensedAt) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(prescriptionId)
                || !ValidationHelper.isValidString(prescriptionItemId)
                || !ValidationHelper.isValidString(medicationId)
                || !ValidationHelper.isValidString(pharmacistId))
            throw new IllegalArgumentException("Dispensing record IDs cannot be empty.");
        if (quantity <= 0 || dispensedAt == null)
            throw new IllegalArgumentException("Dispensed quantity and date are required.");
        this.id=id.trim(); this.prescriptionId=prescriptionId.trim();
        this.prescriptionItemId=prescriptionItemId.trim(); this.medicationId=medicationId.trim();
        this.pharmacistId=pharmacistId.trim(); this.quantity=quantity; this.dispensedAt=dispensedAt;
    }
    public String getId(){return id;}
    public String getPrescriptionId(){return prescriptionId;}
    public String getPrescriptionItemId(){return prescriptionItemId;}
    public String getMedicationId(){return medicationId;}
    public String getPharmacistId(){return pharmacistId;}
    public int getQuantity(){return quantity;}
    public LocalDateTime getDispensedAt(){return dispensedAt;}
    @Override public String toString() {
        return id+","+prescriptionId+","+prescriptionItemId+","+medicationId+","+pharmacistId+","+quantity+","+FORMAT.format(dispensedAt);
    }
}
