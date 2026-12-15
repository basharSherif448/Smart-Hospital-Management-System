import backend.handler.DepartmentHandler;
import backend.handler.DepartmentManager;
import backend.handler.DoctorHandler;
import backend.handler.DoctorManager;
import backend.model.Department;
import backend.model.Doctor;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;

public class TestDoctorAndDepartment {
    public static void main(String[] args) {
        DepartmentHandler deptHandler = new DepartmentHandler("data/test_departments.csv");
        DepartmentManager deptManager = new DepartmentManager(deptHandler);

        Department cardio = new Department("DEPT-101", "Cardiology", "Heart and vascular care");
        Department neuro = new Department("DEPT-102", "Neurology", "Brain and nervous system");
        deptManager.addDepartment(cardio);
        deptManager.addDepartment(neuro);

        DoctorHandler docHandler = new DoctorHandler("data/test_doctors.csv", deptManager);
        DoctorManager docManager = new DoctorManager(docHandler, deptManager);

        Doctor d1 = new Doctor(
                "DOC-101", "Dr. Khaled Mansour", "01011112222", "khaled@hospital.com",
                "kmansour", "pass1234", true,
                cardio, "Interventional Cardiology",
                Arrays.asList(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                LocalTime.of(9, 0), LocalTime.of(15, 0), 30, 450.0
        );

        Doctor d2 = new Doctor(
                "DOC-102", "Dr. Sara El-Masry", "01033334444", "sara@hospital.com",
                "selmasry", "pass1234", true,
                neuro, "Clinical Neurology",
                Arrays.asList(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                LocalTime.of(10, 0), LocalTime.of(16, 0), 20, 400.0
        );

        docManager.addDoctor(d1);
        docManager.addDoctor(d2);

        System.out.println("Cardiology doctor count: " + deptManager.findById("DEPT-101").getDoctorCount());
        System.out.println("Neurology doctor count: " + deptManager.findById("DEPT-102").getDoctorCount());
        System.out.println("Next Doctor ID: " + docManager.generateNextId());

        // Test schedule check (2026-12-15 is a Tuesday)
        boolean workingTue10 = docManager.isDoctorWorkingOn("DOC-101", LocalDate.of(2026, 12, 15), LocalTime.of(10, 0));
        boolean workingMon10 = docManager.isDoctorWorkingOn("DOC-101", LocalDate.of(2026, 12, 14), LocalTime.of(10, 0));
        System.out.println("DOC-101 working Tue 10:00: " + workingTue10);
        System.out.println("DOC-101 working Mon 10:00: " + workingMon10);

        // Test reload from CSV
        DepartmentManager reloadedDeptMgr = new DepartmentManager(deptHandler);
        DoctorManager reloadedDocMgr = new DoctorManager(new DoctorHandler("data/test_doctors.csv", reloadedDeptMgr), reloadedDeptMgr);
        System.out.println("Reloaded doctors: " + reloadedDocMgr.getAllDoctors().size());
        System.out.println("Reloaded Cardiology count: " + reloadedDeptMgr.findById("DEPT-101").getDoctorCount());
    }
}