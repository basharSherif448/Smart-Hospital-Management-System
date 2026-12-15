import backend.handler.PatientHandler;
import backend.model.Patient;
import java.util.List;

public class TestPatientHandler {
    public static void main(String[] args) {
        PatientHandler handler = new PatientHandler("data/test_patients.csv");
        List<Patient> loaded = handler.loadPatients();

        System.out.println("Loaded count: " + loaded.size());
        for (Patient p : loaded) {
            System.out.println(
                p.getId() + " | " +
                p.getName() + " | " +
                p.getPhone() + " | DOB: " +
                p.getDateOfBirth() + " | Allergies: " +
                p.getAllergies() + " | Active: " +
                p.isActive()
            );
        }
    }
}