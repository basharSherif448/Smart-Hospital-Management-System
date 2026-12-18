import FrontEnd.MainFrame;
import backend.handler.*;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        DepartmentManager deptMgr = new DepartmentManager(new DepartmentHandler("data/departments.csv"));
        DoctorManager docMgr = new DoctorManager(new DoctorHandler("data/doctors.csv", deptMgr), deptMgr);
        PatientManager patMgr = new PatientManager(new PatientHandler("data/patients.csv"));
        BillingManager billMgr = new BillingManager(
                new BillingHandler("data/invoices.csv", "data/invoice_items.csv", "data/payments.csv"),
                patMgr
        );

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(deptMgr, docMgr, patMgr, billMgr);
            frame.setVisible(true);
        });
    }
}