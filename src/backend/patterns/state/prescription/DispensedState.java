package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public class DispensedState implements PrescriptionState {
    @Override public PrescriptionStatus getStatus() { return PrescriptionStatus.DISPENSED; }
    @Override public boolean canDispense() { return false; }
    @Override public PrescriptionState markPartiallyDispensed() { throw new IllegalStateException("Prescription is already fully dispensed."); }
    @Override public PrescriptionState markDispensed() { return this; }
    @Override public PrescriptionState reject() { throw new IllegalStateException("A dispensed prescription cannot be rejected."); }
    @Override public PrescriptionState cancel() { throw new IllegalStateException("A dispensed prescription cannot be cancelled."); }
}
