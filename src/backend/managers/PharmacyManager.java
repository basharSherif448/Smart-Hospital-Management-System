package backend.managers;

import backend.handlers.MedicationHandler;
import backend.model.Medication;
import backend.model.enums.StockStatus;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/**
 * Pharmacy inventory logic. Updates stock and persists changes reliably to CSV.
 */
public class PharmacyManager {
    private final MedicationHandler handler;
    private final List<Medication> medications;

    public PharmacyManager(MedicationHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("MedicationHandler cannot be null.");
        }
        this.handler = handler;
        this.medications = handler.loadMedications();
    }

    public void addMedication(Medication newMedication) {
        if (newMedication == null) {
            throw new IllegalArgumentException("Medication cannot be null.");
        }
        if (findById(newMedication.getId()) != null) {
            throw new IllegalArgumentException("Medication ID already exists: " + newMedication.getId());
        }
        if (findByName(newMedication.getName()) != null) {
            throw new IllegalArgumentException("Medication name already exists: " + newMedication.getName());
        }
        handler.saveMedication(newMedication);
        medications.add(newMedication);
    }

    public void updateMedication(String id, String newCategory,
                                 int newReorderLevel, double newUnitPrice) {
        Medication existing = requireMedication(id);
        updateMedication(id, newCategory, newReorderLevel, newUnitPrice, existing.getAllergens());
    }

    public void updateMedication(String id, String newCategory,
                                 int newReorderLevel, double newUnitPrice,
                                 List<String> newAllergens) {
        Medication existing = requireMedication(id);

        String oldCategory = existing.getCategory();
        int oldReorderLevel = existing.getReorderLevel();
        double oldUnitPrice = existing.getUnitPrice();
        List<String> oldAllergens = existing.getAllergens();
        try {
            existing.setCategory(newCategory);
            existing.setReorderLevel(newReorderLevel);
            existing.setUnitPrice(newUnitPrice);
            existing.setAllergens(newAllergens);
            handler.saveAllMedications(medications);
        } catch (RuntimeException e) {
            existing.setCategory(oldCategory);
            existing.setReorderLevel(oldReorderLevel);
            existing.setUnitPrice(oldUnitPrice);
            existing.setAllergens(oldAllergens);
            throw e;
        }
    }

    public void addStock(String id, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity to add must be positive.");
        }
        Medication medication = requireMedication(id);
        int oldStock = medication.getStock();
        try {
            medication.setStock(oldStock + quantity);
            handler.saveAllMedications(medications);
        } catch (RuntimeException e) {
            medication.setStock(oldStock);
            throw e;
        }
    }

    /** Persist the current inventory snapshot (used by dispensing transactions). */
    public void saveInventory() {
        handler.saveAllMedications(medications);
    }

    public Medication findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (Medication m : medications) {
            if (m.getId().equalsIgnoreCase(id.trim())) {
                return m;
            }
        }
        return null;
    }

    public Medication findByName(String name) {
        if (!ValidationHelper.isValidString(name)) {
            return null;
        }
        for (Medication m : medications) {
            if (m.getName().equalsIgnoreCase(name.trim())) {
                return m;
            }
        }
        return null;
    }

    public List<Medication> searchMedications(String query) {
        if (!ValidationHelper.isValidString(query)) {
            return getAllMedications();
        }
        String q = query.trim().toLowerCase();
        List<Medication> results = new ArrayList<>();
        for (Medication m : medications) {
            if (m.getId().toLowerCase().contains(q)
                    || m.getName().toLowerCase().contains(q)
                    || m.getCategory().toLowerCase().contains(q)) {
                results.add(m);
            }
        }
        return results;
    }

    public List<Medication> getLowStockMedications() {
        List<Medication> results = new ArrayList<>();
        for (Medication m : medications) {
            if (m.getStockStatus() != StockStatus.IN_STOCK) {
                results.add(m);
            }
        }
        return results;
    }

    public List<Medication> getAllMedications() {
        return new ArrayList<>(medications);
    }

    public String generateNextId() {
        int max = 1000;
        for (Medication m : medications) {
            String id = m.getId();
            if (id.startsWith("MED-")) {
                try {
                    int num = Integer.parseInt(id.substring(4));
                    if (num > max) {
                        max = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "MED-" + (max + 1);
    }

    private Medication requireMedication(String id) {
        Medication medication = findById(id);
        if (medication == null) {
            throw new IllegalArgumentException("Medication not found: " + id);
        }
        return medication;
    }
}
