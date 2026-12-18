package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public class PartiallyDispensedState implements PrescriptionState {
    @Override public PrescriptionStatus getStatus() { return PrescriptionStatus.PARTIALLY_DISPENSED; }
    @Override public boolean canDispense() { return true; }
    @Override public PrescriptionState markPartiallyDispensed() { return this; }
    @Override public PrescriptionState markDispensed() { return new DispensedState(); }
    @Override public PrescriptionState reject() { throw new IllegalStateException("A partially dispensed prescription cannot be rejected."); }
    @Override public PrescriptionState cancel() { throw new IllegalStateException("A partially dispensed prescription cannot be cancelled."); }
}
