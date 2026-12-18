package backend.patterns.observer;

import backend.model.DispenseRecord;
import backend.model.Medication;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete Observer that records a low-stock alert whenever a dispensing operation
 * leaves a medication at or below its configured reorder level.
 */
public class LowStockObserver implements DispensingObserver {
    private final List<String> alerts = new ArrayList<>();

    @Override
    public synchronized void onDispensed(DispenseRecord record, Medication medication, int remainingStock) {
        if (record == null || medication == null) return;
        if (remainingStock <= medication.getReorderLevel()) {
            alerts.add("LOW STOCK: " + medication.getName() + " (" + medication.getId()
                    + ") has " + remainingStock + " unit(s) remaining after dispensing "
                    + record.getId() + ". Reorder level: " + medication.getReorderLevel() + ".");
        }
    }

    /** Returns a read-only snapshot of all low-stock alerts received. */
    public synchronized List<String> getAlerts() {
        return Collections.unmodifiableList(new ArrayList<>(alerts));
    }

    public synchronized void clearAlerts() { alerts.clear(); }
}
