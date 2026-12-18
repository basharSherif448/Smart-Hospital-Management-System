import backend.handlers.*;
import backend.model.*;
import java.time.*;
import java.util.*;

public class SeedData {
    public static void main(String[] args) {
        DepartmentManager deptMgr = new DepartmentManager(new DepartmentHandler("data/departments.csv"));
        if (deptMgr.getAllDepartments().isEmpty()) {
            deptMgr.addDepartment(new Department("DEPT-101", "Cardiology", "Heart and vascular care"));
            deptMgr.addDepartment(new Department("DEPT-102", "Neurology", "Brain and nervous system"));
            deptMgr.addDepartment(new Department("DEPT-103", "Orthopedics", "Bone and joint treatment"));
            deptMgr.addDepartment(new Department("DEPT-104", "Pediatrics", "Infant and child healthcare"));
        }

        DoctorManager docMgr = new DoctorManager(new DoctorHandler("data/doctors.csv", deptMgr), deptMgr);
        if (docMgr.getAllDoctors().isEmpty()) {
            docMgr.addDoctor(new Doctor(
                    "DOC-101", "Dr. Khaled Mansour", "01011112222", "khaled@hospital.com",
                    "kmansour", "pass1234", true, deptMgr.findById("DEPT-101"),
                    "Interventional Cardiology",
                    Arrays.asList(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                    LocalTime.of(9, 0), LocalTime.of(15, 0), 30, 450.0
            ));
            docMgr.addDoctor(new Doctor(
                    "DOC-102", "Dr. Sara El-Masry", "01033334444", "sara@hospital.com",
                    "selmasry", "pass1234", true, deptMgr.findById("DEPT-102"),
                    "Clinical Neurology",
                    Arrays.asList(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                    LocalTime.of(10, 0), LocalTime.of(16, 0), 20, 400.0
            ));
        }

        PatientManager patMgr = new PatientManager(new PatientHandler("data/patients.csv"));
        if (patMgr.getAllPatients().isEmpty()) {
            patMgr.registerPatient(new Patient(
                    "P-1001", "Omar Hassan", "01012345678", "omar@example.com",
                    "Alexandria", LocalDate.of(1998, 5, 14),
                    "Mona Hassan", "01087654321",
                    Collections.singletonList("Penicillin"), true
            ));
            patMgr.registerPatient(new Patient(
                    "P-1002", "Nourhan Adel", "01098765432", "nourhan@example.com",
                    "Cairo", LocalDate.of(1992, 11, 3),
                    "Tarek Adel", "01055556666",
                    Collections.emptyList(), true
            ));
        }

        BillingManager billMgr = new BillingManager(
                new BillingHandler("data/invoices.csv", "data/invoice_items.csv", "data/payments.csv"),
                patMgr
        );
        if (billMgr.getAllInvoices().isEmpty()) {
            List<InvoiceItem> items = Arrays.asList(
                    new InvoiceItem("TMP-1", "TMP", "Cardiology Consultation", 1, 450.0),
                    new InvoiceItem("TMP-2", "TMP", "ECG Screening", 1, 150.0)
            );
            Invoice inv = billMgr.createInvoice("P-1001", "APT-201", items, 50.0);
            billMgr.recordPayment(inv.getId(), 250.0, "Cash");
        }

        System.out.println("Production CSV files seeded in data/.");
    }
}