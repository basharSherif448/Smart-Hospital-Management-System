package backend.patterns.proxy;

import backend.model.ActivityLogEntry;
import backend.model.Appointment;
import backend.model.Department;
import backend.model.DispenseRecord;
import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.MedicalRecord;
import backend.model.Medication;
import backend.model.Payment;
import backend.model.People.Patient;
import backend.model.People.Staff.Accountant;
import backend.model.People.Staff.Administrator;
import backend.model.People.Staff.Doctor;
import backend.model.People.Staff.Pharmacist;
import backend.model.People.Staff.Receptionist;
import backend.model.People.Staff.User;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.QueueTicket;
import backend.model.TestRequest;
import backend.model.enums.Priority;
import backend.model.enums.Role;
import backend.patterns.builder.PrescriptionBuilder;
import backend.patterns.strategy.QueueStrategy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Subject interface between MainFrame/GUI panels and all backend managers.
 * Implemented by HospitalServiceImpl (RealSubject) and HospitalServiceProxy (Protection & Logging Proxy).
 */
public interface HospitalService {
    User getCurrentUser();
    Role getCurrentRole();
    boolean canAccessModule(String moduleName);
    boolean isUsernameTaken(String username, String ignoreId);
    boolean isEmailTaken(String email, String ignoreId);
    boolean isPhoneTaken(String phone, String ignoreId);

    // Activity Log
    List<ActivityLogEntry> getRecentActivities();
    void logActivity(String category, String message, String actor);

    // Departments
    List<Department> getAllDepartments();
    Department findDepartmentById(String id);
    Department findDepartmentByName(String name);
    String generateNextDepartmentId();
    void addDepartment(Department department);
    void updateDepartment(String id, String name, String description);
    void deleteDepartment(String id);

    // Doctors
    List<Doctor> getAllDoctors();
    List<Doctor> getActiveDoctors();
    List<Doctor> getDoctorsByDepartment(String departmentId);
    Doctor findDoctorById(String id);
    String generateNextDoctorId();
    void addDoctor(Doctor doctor);
    void updateDoctor(Doctor doctor);
    void setDoctorActive(String id, boolean active);

    // Patients
    List<Patient> getAllPatients();
    List<Patient> getActivePatients();
    List<Patient> searchPatients(String query);
    Patient findPatientById(String id);
    String generateNextPatientId();
    void registerPatient(Patient patient);
    void updatePatient(Patient patient);
    void setPatientActive(String id, boolean active);

    // Appointments
    List<Appointment> getAllAppointments();
    Appointment getAppointmentById(String id);
    List<Appointment> getPatientAppointments(String patientId);
    List<Appointment> getDoctorAppointments(String doctorId);
    List<LocalTime> getAvailableSlots(String doctorId, LocalDate date);
    Appointment bookAppointment(String patientId, String doctorId, String departmentId,
                                LocalDate date, LocalTime startTime, LocalTime endTime, String notes);
    void rescheduleAppointment(String appointmentId, LocalDate newDate, LocalTime newStart, LocalTime newEnd);
    void cancelAppointment(String appointmentId);
    void checkInAppointment(String appointmentId);
    void startAppointment(String appointmentId);
    void completeAppointment(String appointmentId);
    void markNoShow(String appointmentId);

    // Queue
    QueueStrategy getQueueStrategy();
    void setQueueStrategy(QueueStrategy strategy);
    List<QueueTicket> getAllQueueTickets();
    List<QueueTicket> getWaitingQueue(String doctorId);
    List<QueueTicket> getDoctorQueue(String doctorId);
    QueueTicket findQueueTicketByAppointment(String appointmentId);
    QueueTicket addToQueue(String appointmentId, Priority priority);
    QueueTicket callNextPatient(String doctorId);
    void startQueueConsultation(String token);
    void completeQueueTicket(String token);
    void handleQueueNoResponse(String token);
    void returnToWaitingQueue(String token);
    int getWaitingCount(String doctorId);

    // Consultations / Medical Records & Tests
    List<MedicalRecord> getAllMedicalRecords();
    List<MedicalRecord> getMedicalHistory(String patientId);
    MedicalRecord findMedicalRecordById(String id);
    String generateNextMedicalRecordId();
    MedicalRecord createMedicalRecord(String id, String patientId, String doctorId, String appointmentId,
                                      LocalDateTime visitDateTime, String bloodPressure, int heartRate,
                                      double temperatureC, int oxygenSaturation, String symptoms,
                                      String diagnosis, String notes);
    void updateClinicalDetails(String recordId, String bloodPressure, int heartRate, double temperatureC,
                               int oxygenSaturation, String symptoms, String diagnosis, String notes);
    List<TestRequest> getAllTestRequests();
    List<TestRequest> getTestsForMedicalRecord(String medicalRecordId);
    String generateNextTestRequestId();
    TestRequest requestTest(String id, String medicalRecordId, String testName, String instructions);
    void completeTestRequest(String requestId);
    void cancelTestRequest(String requestId);

    // Prescriptions
    List<Prescription> getAllPrescriptions();
    List<Prescription> getPrescriptionsByPatient(String patientId);
    Prescription findPrescriptionById(String id);
    String generateNextPrescriptionId();
    Prescription createPrescription(PrescriptionBuilder builder);
    Prescription createPrescription(String patientId, String doctorId, String appointmentId, String notes);
    void addPrescriptionItem(String prescriptionId, PrescriptionItem item);
    void rejectPrescription(String id);
    void cancelPrescription(String id);

    // Pharmacy & Dispensing
    List<Medication> getAllMedications();
    List<Medication> searchMedications(String query);
    List<Medication> getLowStockMedications();
    Medication findMedicationById(String id);
    String generateNextMedicationId();
    void addMedication(Medication medication);
    void updateMedication(String id, String category, int reorderLevel, double unitPrice);
    void updateMedication(String id, String category, int reorderLevel, double unitPrice, List<String> allergens);
    void addStock(String id, int quantity);
    DispenseRecord dispenseItem(String prescriptionId, String itemId, String pharmacistId, int quantity);
    Invoice findInvoiceForDispense(String dispenseRecordId);
    List<DispenseRecord> getAllDispenseRecords();
    List<DispenseRecord> getDispenseRecordsForPrescription(String prescriptionId);
    List<String> getLowStockAlerts();
    void clearLowStockAlerts();

    // Billing & Payments
    List<Invoice> getAllInvoices();
    Invoice findInvoiceById(String id);
    List<Invoice> getInvoicesByPatient(String patientId);
    List<Invoice> getUnpaidOrPartialInvoices();
    List<Payment> getAllPayments();
    double getTotalCollectedRevenue();
    double getTotalPendingBalance();
    List<backend.patterns.prototype.PaymentMethodPrototype> getPaymentMethodPrototypes();
    Invoice createInvoice(String patientId, String appointmentId, List<InvoiceItem> items, double discount);
    Payment recordPayment(String invoiceId, double amount, String method);
    Payment recordPayment(String invoiceId, double amount, String method, String referenceDetails);
    void cancelInvoice(String invoiceId);

    // Admin Staff Management (all 5 roles)
    List<Administrator> getAllAdministrators();
    String generateNextAdministratorId();
    void addAdministrator(Administrator admin);
    void updateAdministrator(Administrator admin);
    void setAdministratorActive(String id, boolean active);

    List<Receptionist> getAllReceptionists();
    String generateNextReceptionistId();
    void addReceptionist(Receptionist receptionist);
    void updateReceptionist(Receptionist receptionist);
    void setReceptionistActive(String id, boolean active);

    List<Pharmacist> getAllPharmacists();
    List<Pharmacist> getActivePharmacists();
    String generateNextPharmacistId();
    void addPharmacist(Pharmacist pharmacist);
    void updatePharmacist(Pharmacist pharmacist);
    void setPharmacistActive(String id, boolean active);

    List<Accountant> getAllAccountants();
    String generateNextAccountantId();
    void addAccountant(Accountant accountant);
    void updateAccountant(Accountant accountant);
    void setAccountantActive(String id, boolean active);
}
