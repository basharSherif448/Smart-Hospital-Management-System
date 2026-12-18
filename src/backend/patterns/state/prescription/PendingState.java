package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public class PendingState implements PrescriptionState {
    @Override public PrescriptionStatus getStatus() { return PrescriptionStatus.PENDING; }
    @Override public boolean canDispense() { return true; }
    @Override public PrescriptionState markPartiallyDispensed() { return new PartiallyDispensedState(); }
    @Override public PrescriptionState markDispensed() { return new DispensedState(); }
    @Override public PrescriptionState reject() { return new RejectedState(); }
    @Override public PrescriptionState cancel() { return new CancelledState(); }
}
