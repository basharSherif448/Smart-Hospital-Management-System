package backend.patterns.state.prescription;

import backend.model.enums.PrescriptionStatus;

public final class PrescriptionStateFactory {
    private PrescriptionStateFactory() { }

    public static PrescriptionState from(PrescriptionStatus status) {
        if (status == null) throw new IllegalArgumentException("Prescription status cannot be null.");
        switch (status) {
            case PENDING: return new PendingState();
            case PARTIALLY_DISPENSED: return new PartiallyDispensedState();
            case DISPENSED: return new DispensedState();
            case REJECTED: return new RejectedState();
            case CANCELLED: return new CancelledState();
            default: throw new IllegalArgumentException("Unknown prescription status: " + status);
        }
    }
}
