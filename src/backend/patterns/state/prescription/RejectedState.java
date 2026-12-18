package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public class RejectedState implements PrescriptionState {
    @Override public PrescriptionStatus getStatus() { return PrescriptionStatus.REJECTED; }
    @Override public boolean canDispense() { return false; }
    @Override public PrescriptionState markPartiallyDispensed() { throw new IllegalStateException("A rejected prescription cannot be dispensed."); }
    @Override public PrescriptionState markDispensed() { throw new IllegalStateException("A rejected prescription cannot be dispensed."); }
    @Override public PrescriptionState reject() { return this; }
    @Override public PrescriptionState cancel() { throw new IllegalStateException("A rejected prescription cannot be cancelled."); }
}
