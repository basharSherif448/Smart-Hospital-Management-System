package backend.patterns.state.prescription;

import backend.model.PrescriptionStatus;

public interface PrescriptionState {
    PrescriptionStatus getStatus();
    boolean canDispense();
    PrescriptionState markPartiallyDispensed();
    PrescriptionState markDispensed();
    PrescriptionState reject();
    PrescriptionState cancel();
}
