package backend.managers;

import backend.handlers.DispensingHandler;
import backend.model.DispenseRecord;
import backend.model.Medication;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.PrescriptionStatus;
import backend.util.ValidationHelper;
import backend.patterns.observer.DispensingObserver;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Coordinates dispensing: validates quantities, deducts stock, updates prescription state,
 * and writes an audit log. All dispensing operations are synchronized within this manager.
 */
public class DispensingManager {
    private final PharmacyManager pharmacy;
    private final PrescriptionManager prescriptions;
    private final DispensingHandler logHandler;
    private final PharmacistManager pharmacists;
    private final List<DispenseRecord> records;
    private final List<DispensingObserver> observers = new CopyOnWriteArrayList<>();

    public DispensingManager(PharmacyManager pharmacy, PrescriptionManager prescriptions,
                             DispensingHandler logHandler, PharmacistManager pharmacists) {
        if (pharmacy == null || prescriptions == null || logHandler == null || pharmacists == null)
            throw new IllegalArgumentException("Dispensing dependencies cannot be null.");
        this.pharmacy=pharmacy;
        this.prescriptions=prescriptions;
        this.logHandler=logHandler;
        this.pharmacists=pharmacists;
        this.records=logHandler.loadRecords();
    }

    /** Register an observer to receive notifications after successful dispensing. */
    public void addObserver(DispensingObserver observer) {
        if (observer == null) throw new IllegalArgumentException("Observer cannot be null.");
        if (!observers.contains(observer)) observers.add(observer);
    }

    /** Remove a previously registered dispensing observer. */
    public void removeObserver(DispensingObserver observer) {
        observers.remove(observer);
    }

    /** Number of currently registered observers. */
    public int getObserverCount() { return observers.size(); }

    /**
     * Dispense a quantity for one prescription item. quantity must be positive and no greater
     * than either the item's remaining prescribed quantity or current medication stock.
     */
    public synchronized DispenseRecord dispenseItem(String prescriptionId, String itemId,
                                                       String pharmacistId, int quantity) {
        if (!ValidationHelper.isValidString(prescriptionId) || !ValidationHelper.isValidString(itemId)
                || !ValidationHelper.isValidString(pharmacistId))
            throw new IllegalArgumentException("Prescription, item and pharmacist IDs are required.");
        if (quantity <= 0) throw new IllegalArgumentException("Dispensing quantity must be positive.");
        PharmacistManager pharmacistManager = pharmacists;
        backend.model.Pharmacist pharmacist = pharmacistManager.findById(pharmacistId);
        if (pharmacist == null || !pharmacist.isActive()) {
            throw new IllegalArgumentException("Unknown or inactive pharmacist: " + pharmacistId);
        }

        Prescription prescription = prescriptions.findById(prescriptionId);
        if (prescription == null) throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
        if (!prescription.canDispense()) throw new IllegalStateException("This prescription is not eligible for dispensing.");
        PrescriptionItem item = null;
        for (PrescriptionItem candidate : prescription.getItems())
            if (candidate.getId().equalsIgnoreCase(itemId.trim())) { item=candidate; break; }
        if (item == null) throw new IllegalArgumentException("Prescription item not found: " + itemId);
        if (quantity > item.getRemainingQuantity())
            throw new IllegalArgumentException("Quantity exceeds the remaining prescribed amount ("+item.getRemainingQuantity()+").");
        Medication medication = pharmacy.findById(item.getMedicationId());
        if (medication == null) throw new IllegalArgumentException("Medication not found: " + item.getMedicationId());
        if (quantity > medication.getStock())
            throw new IllegalStateException("Insufficient stock. Available: " + medication.getStock());

        int oldStock=medication.getStock(), oldDispensed=item.getQuantityDispensed();
        PrescriptionStatus oldStatus=prescription.getStatus();
        String recordId=nextRecordId();
        DispenseRecord record = new DispenseRecord(recordId, prescription.getId(), item.getId(),
                medication.getId(), pharmacistId, quantity, LocalDateTime.now());

        try {
            medication.setStock(oldStock-quantity);
            item.setQuantityDispensed(oldDispensed+quantity);
            boolean allComplete=true, anyDispensed=false;
            for (PrescriptionItem pItem : prescription.getItems()) {
                if (pItem.getRemainingQuantity()>0) allComplete=false;
                if (pItem.getQuantityDispensed()>0) anyDispensed=true;
            }
            if (allComplete) prescription.markDispensed();
            else if (anyDispensed) prescription.markPartiallyDispensed();

            pharmacy.saveInventory();
            prescriptions.saveChanges();
            records.add(record);
            logHandler.saveAll(records);
            // Notify only after inventory, prescription and audit log have been saved.
            // Observer failures must not undo an already completed dispensing operation.
            for (DispensingObserver observer : observers) {
                try {
                    observer.onDispensed(record, medication, medication.getStock());
                } catch (RuntimeException ignored) {
                    // A faulty observer must not break the dispensing transaction.
                }
            }
            return record;
        } catch (RuntimeException failure) {
            medication.setStock(oldStock);
            item.setQuantityDispensed(oldDispensed);
            prescription.setStatus(oldStatus);
            records.remove(record);
            // Best-effort persistence rollback, while preserving the original failure.
            try { pharmacy.saveInventory(); } catch (RuntimeException ignored) { }
            try { prescriptions.saveChanges(); } catch (RuntimeException ignored) { }
            try { logHandler.saveAll(records); } catch (RuntimeException ignored) { }
            throw new IllegalStateException("Dispensing failed; the operation was rolled back where possible.", failure);
        }
    }

    public synchronized List<DispenseRecord> getAllRecords() { return new ArrayList<>(records); }
    public synchronized List<DispenseRecord> getRecordsForPrescription(String prescriptionId) {
        List<DispenseRecord> result=new ArrayList<>();
        if (!ValidationHelper.isValidString(prescriptionId)) return result;
        for (DispenseRecord r:records) if (r.getPrescriptionId().equalsIgnoreCase(prescriptionId.trim())) result.add(r);
        return result;
    }
    private String nextRecordId() {
        int max=1000;
        for (DispenseRecord r:records) if (r.getId().startsWith("DSP-")) {
            try { max=Math.max(max,Integer.parseInt(r.getId().substring(4))); }
            catch (NumberFormatException ignored) { }
        }
        return "DSP-"+(max+1);
    }
}
