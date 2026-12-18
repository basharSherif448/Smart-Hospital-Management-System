package backend.patterns.observer;

import backend.model.DispenseRecord;
import backend.model.Medication;

/** Observer notified after a dispensing operation has been successfully saved. */
public interface DispensingObserver {
    void onDispensed(DispenseRecord record, Medication medication, int remainingStock);
}
