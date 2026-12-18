package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public class CancelledState implements PrescriptionState {
    @Override public PrescriptionStatus getStatus() { return PrescriptionStatus.CANCELLED; }
    @Override public boolean canDispense() { return false; }
    @Override public PrescriptionState markPartiallyDispensed() { throw new IllegalStateException("A cancelled prescription cannot be dispensed."); }
    @Override public PrescriptionState markDispensed() { throw new IllegalStateException("A cancelled prescription cannot be dispensed."); }
    @Override public PrescriptionState reject() { throw new IllegalStateException("A cancelled prescription cannot be rejected."); }
    @Override public PrescriptionState cancel() { return this; }
}
