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
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Proxy #2 (MainFrame / GUI Panels -> Managers):
 * Protection + Activity Logging Proxy implementing HospitalService.
 * Every manager call passes through this proxy, which enforces Role-Based Access Control (RBAC)
 * and throws SecurityException on unauthorized operations (Scenario 5 in specification).
 */
public class HospitalServiceProxy implements HospitalService {
    private final User currentUser;
    private final HospitalServiceImpl realService;
    private final AuthProxy authProxy;

    public HospitalServiceProxy(User currentUser, HospitalServiceImpl realService, AuthProxy authProxy) {
        if (currentUser == null || realService == null) {
            throw new IllegalArgumentException("Authenticated user and real service are required.");
        }
        this.currentUser = currentUser;
        this.realService = realService;
        this.authProxy = authProxy;
    }

    @Override public User getCurrentUser() { return currentUser; }
    @Override public Role getCurrentRole() { return currentUser.getRole(); }

    public AuthProxy getAuthProxy() { return authProxy; }

    private void requireRoles(String action, Role... allowed) {
        Set<Role> set = EnumSet.noneOf(Role.class);
        set.addAll(Arrays.asList(allowed));
        if (!set.contains(currentUser.getRole())) {
            throw new SecurityException("Access denied: " + currentUser.getRole()
                    + " is not authorized to " + action + ".");
        }
    }

    private void checkCrossRoleUsername(String username, String ignoreId) {
        if (isUsernameTaken(username, ignoreId)) {
            throw new IllegalArgumentException("Username '" + username + "' is already used by another staff account.");
        }
    }

    private void requireDoctorOwns(String entityDoctorId, String action) {
        if (currentUser.getRole() == Role.DOCTOR
                && (entityDoctorId == null || !entityDoctorId.equalsIgnoreCase(currentUser.getId()))) {
            throw new SecurityException("Access denied: " + currentUser.getName()
                    + " (" + currentUser.getId() + ") cannot " + action
                    + " (assigned to " + entityDoctorId + ").");
        }
    }

    @Override
    public boolean canAccessModule(String moduleName) {
        if (moduleName == null) return false;
        Role r = currentUser.getRole();
        switch (moduleName.toUpperCase()) {
            case "DASHBOARD":
                return true;
            case "PATIENTS":
                return r == Role.ADMIN || r == Role.RECEPTIONIST || r == Role.DOCTOR || r == Role.PHARMACIST || r == Role.ACCOUNTANT;
            case "DEPARTMENTS":
            case "DOCTORS":
                return true;
            case "APPOINTMENTS":
                return r == Role.ADMIN || r == Role.RECEPTIONIST || r == Role.DOCTOR || r == Role.ACCOUNTANT;
            case "QUEUE":
                return r == Role.ADMIN || r == Role.RECEPTIONIST || r == Role.DOCTOR;
            case "CONSULTATIONS":
                return r == Role.ADMIN || r == Role.DOCTOR;
            case "PHARMACY":
                return r == Role.ADMIN || r == Role.PHARMACIST || r == Role.DOCTOR;
            case "BILLING":
                return r == Role.ADMIN || r == Role.ACCOUNTANT || r == Role.RECEPTIONIST;
            case "REPORTS":
                return r == Role.ADMIN || r == Role.ACCOUNTANT;
            case "ADMIN_STAFF":
                return r == Role.ADMIN;
            default:
                return false;
        }
    }

    @Override
    public boolean isUsernameTaken(String username, String ignoreId) {
        return realService.isUsernameTaken(username, ignoreId);
    }

    @Override
    public boolean isEmailTaken(String email, String ignoreId) {
        return realService.isEmailTaken(email, ignoreId);
    }

    @Override
    public boolean isPhoneTaken(String phone, String ignoreId) {
        return realService.isPhoneTaken(phone, ignoreId);
    }

    // Activity Log
    @Override public List<ActivityLogEntry> getRecentActivities() { return realService.getRecentActivities(); }
    @Override public void logActivity(String category, String message, String actor) {
        realService.logActivity(category, message, actor);
    }

    // Departments
    @Override public List<Department> getAllDepartments() { return realService.getAllDepartments(); }
    @Override public Department findDepartmentById(String id) { return realService.findDepartmentById(id); }
    @Override public Department findDepartmentByName(String name) { return realService.findDepartmentByName(name); }
    @Override public String generateNextDepartmentId() { return realService.generateNextDepartmentId(); }
    @Override
    public void addDepartment(Department department) {
        requireRoles("add departments", Role.ADMIN);
        realService.addDepartment(department);
        realService.logActivity("DEPARTMENT", "Added department " + department.getName(), currentUser.getName());
    }
    @Override
    public void updateDepartment(String id, String name, String description) {
        requireRoles("update departments", Role.ADMIN);
        realService.updateDepartment(id, name, description);
        realService.logActivity("DEPARTMENT", "Updated department " + id, currentUser.getName());
    }
    @Override
    public void deleteDepartment(String id) {
        requireRoles("delete departments", Role.ADMIN);
        realService.deleteDepartment(id);
        realService.logActivity("DEPARTMENT", "Deleted department " + id, currentUser.getName());
    }

    // Doctors
    @Override public List<Doctor> getAllDoctors() { return realService.getAllDoctors(); }
    @Override public List<Doctor> getActiveDoctors() { return realService.getActiveDoctors(); }
    @Override public List<Doctor> getDoctorsByDepartment(String deptId) { return realService.getDoctorsByDepartment(deptId); }
    @Override public Doctor findDoctorById(String id) { return realService.findDoctorById(id); }
    @Override public String generateNextDoctorId() { return realService.generateNextDoctorId(); }
    @Override
    public void addDoctor(Doctor doctor) {
        requireRoles("add doctors", Role.ADMIN);
        checkCrossRoleUsername(doctor.getUsername(), null);
        realService.addDoctor(doctor);
        realService.logActivity("DOCTOR", "Added " + doctor.getName() + " (" + doctor.getId() + ")", currentUser.getName());
    }
    @Override
    public void updateDoctor(Doctor doctor) {
        requireRoles("update doctors", Role.ADMIN);
        checkCrossRoleUsername(doctor.getUsername(), doctor.getId());
        realService.updateDoctor(doctor);
        realService.logActivity("DOCTOR", "Updated " + doctor.getName(), currentUser.getName());
    }
    @Override
    public void setDoctorActive(String id, boolean active) {
        requireRoles("change doctor status", Role.ADMIN);
        realService.setDoctorActive(id, active);
        realService.logActivity("DOCTOR", (active ? "Reactivated " : "Deactivated ") + "doctor " + id, currentUser.getName());
    }

    // Patients
    @Override public List<Patient> getAllPatients() { return realService.getAllPatients(); }
    @Override public List<Patient> getActivePatients() { return realService.getActivePatients(); }
    @Override public List<Patient> searchPatients(String query) { return realService.searchPatients(query); }
    @Override public Patient findPatientById(String id) { return realService.findPatientById(id); }
    @Override public String generateNextPatientId() { return realService.generateNextPatientId(); }
    @Override
    public void registerPatient(Patient patient) {
        requireRoles("register patients", Role.ADMIN, Role.RECEPTIONIST);
        realService.registerPatient(patient);
        realService.logActivity("PATIENT", "New patient registered: " + patient.getName(), currentUser.getName());
    }
    @Override
    public void updatePatient(Patient patient) {
        requireRoles("update patients", Role.ADMIN, Role.RECEPTIONIST);
        realService.updatePatient(patient);
        realService.logActivity("PATIENT", "Updated patient " + patient.getId(), currentUser.getName());
    }
    @Override
    public void setPatientActive(String id, boolean active) {
        requireRoles("change patient status", Role.ADMIN, Role.RECEPTIONIST);
        realService.setPatientActive(id, active);
        realService.logActivity("PATIENT", (active ? "Reactivated " : "Deactivated ") + "patient " + id, currentUser.getName());
    }

    // Appointments
    @Override
    public List<Appointment> getAllAppointments() {
        requireRoles("view appointments", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.ACCOUNTANT);
        return realService.getAllAppointments();
    }
    @Override
    public Appointment getAppointmentById(String id) {
        requireRoles("view appointments", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.ACCOUNTANT);
        return realService.getAppointmentById(id);
    }
    @Override
    public List<Appointment> getPatientAppointments(String patientId) {
        requireRoles("view patient appointments", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.ACCOUNTANT);
        return realService.getPatientAppointments(patientId);
    }
    @Override
    public List<Appointment> getDoctorAppointments(String doctorId) {
        requireRoles("view doctor appointments", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.ACCOUNTANT);
        return realService.getDoctorAppointments(doctorId);
    }
    @Override
    public List<LocalTime> getAvailableSlots(String doctorId, LocalDate date) {
        return realService.getAvailableSlots(doctorId, date);
    }
    @Override
    public Appointment bookAppointment(String pId, String dId, String deptId, LocalDate date, LocalTime start, LocalTime end, String notes) {
        requireRoles("book appointments", Role.ADMIN, Role.RECEPTIONIST);
        Appointment a = realService.bookAppointment(pId, dId, deptId, date, start, end, notes);
        realService.logActivity("APPOINTMENT", "Booked " + a.getId() + " for " + pId + " on " + date, currentUser.getName());
        return a;
    }
    @Override
    public void rescheduleAppointment(String id, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        requireRoles("reschedule appointments", Role.ADMIN, Role.RECEPTIONIST);
        realService.rescheduleAppointment(id, newDate, newStart, newEnd);
        realService.logActivity("APPOINTMENT", "Appointment rescheduled: " + id + " -> " + newDate, currentUser.getName());
    }
    @Override
    public void cancelAppointment(String id) {
        requireRoles("cancel appointments", Role.ADMIN, Role.RECEPTIONIST);
        realService.cancelAppointment(id);
        realService.logActivity("APPOINTMENT", "Appointment cancelled: " + id, currentUser.getName());
    }
    @Override
    public void checkInAppointment(String id) {
        requireRoles("check in appointments", Role.ADMIN, Role.RECEPTIONIST);
        realService.checkInAppointment(id);
        realService.logActivity("QUEUE", "Patient checked in for " + id, currentUser.getName());
    }
    @Override
    public void startAppointment(String id) {
        requireRoles("start consultations", Role.ADMIN, Role.DOCTOR);
        Appointment appt = realService.getAppointmentById(id);
        requireDoctorOwns(appt.getDoctorId(), "start appointment " + id);
        realService.startAppointment(id);
        realService.logActivity("CONSULTATION", "Started appointment " + id, currentUser.getName());
    }
    @Override
    public void completeAppointment(String id) {
        requireRoles("complete consultations", Role.ADMIN, Role.DOCTOR);
        Appointment appt = realService.getAppointmentById(id);
        requireDoctorOwns(appt.getDoctorId(), "complete appointment " + id);
        realService.completeAppointment(id);
        realService.logActivity("CONSULTATION", "Completed appointment " + id, currentUser.getName());
    }
    @Override
    public void markNoShow(String id) {
        requireRoles("mark no-show", Role.ADMIN, Role.RECEPTIONIST);
        realService.markNoShow(id);
        realService.logActivity("APPOINTMENT", "Marked no-show: " + id, currentUser.getName());
    }

    // Queue
    @Override
    public QueueStrategy getQueueStrategy() {
        return realService.getQueueStrategy();
    }
    @Override
    public void setQueueStrategy(QueueStrategy strategy) {
        requireRoles("change queue strategy", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        realService.setQueueStrategy(strategy);
        realService.logActivity("QUEUE", "Queue strategy switched to " + strategy.getName(), currentUser.getName());
    }
    @Override
    public List<QueueTicket> getAllQueueTickets() {
        requireRoles("view queue", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        return realService.getAllQueueTickets();
    }
    @Override
    public List<QueueTicket> getWaitingQueue(String doctorId) {
        requireRoles("view queue", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        return realService.getWaitingQueue(doctorId);
    }
    @Override
    public List<QueueTicket> getDoctorQueue(String doctorId) {
        requireRoles("view queue", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        return realService.getDoctorQueue(doctorId);
    }
    @Override
    public QueueTicket findQueueTicketByAppointment(String apptId) {
        requireRoles("view queue", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        return realService.findQueueTicketByAppointment(apptId);
    }
    @Override
    public QueueTicket addToQueue(String apptId, Priority priority) {
        requireRoles("add patients to queue", Role.ADMIN, Role.RECEPTIONIST);
        QueueTicket t = realService.addToQueue(apptId, priority);
        realService.logActivity("QUEUE", "Issued token " + t.getTokenNumber() + " (" + priority + ")", currentUser.getName());
        return t;
    }
    @Override
    public QueueTicket callNextPatient(String doctorId) {
        requireRoles("call next patient", Role.ADMIN, Role.DOCTOR);
        String effectiveDoctorId = doctorId;
        if (currentUser.getRole() == Role.DOCTOR) {
            if (doctorId != null && !doctorId.trim().isEmpty()
                    && !doctorId.trim().equalsIgnoreCase(currentUser.getId())) {
                throw new SecurityException("Access denied: doctors can only call patients from their own queue ("
                        + currentUser.getId() + ").");
            }
            effectiveDoctorId = currentUser.getId();
        }
        QueueTicket t = realService.callNextPatient(effectiveDoctorId);
        if (t != null) {
            realService.logActivity("QUEUE", "Called patient token " + t.getTokenNumber(), currentUser.getName());
        }
        return t;
    }
    @Override
    public void startQueueConsultation(String token) {
        requireRoles("start consultation from queue", Role.ADMIN, Role.DOCTOR);
        QueueTicket ticket = findTicketOrThrow(token);
        requireDoctorOwns(ticket.getDoctorId(), "start queue ticket " + token);
        realService.startQueueConsultation(token);
        realService.logActivity("CONSULTATION", "Token " + token + " entered consultation", currentUser.getName());
    }
    @Override
    public void completeQueueTicket(String token) {
        requireRoles("complete queue ticket", Role.ADMIN, Role.DOCTOR);
        QueueTicket ticket = findTicketOrThrow(token);
        requireDoctorOwns(ticket.getDoctorId(), "complete queue ticket " + token);
        realService.completeQueueTicket(token);
        realService.logActivity("QUEUE", "Completed token " + token, currentUser.getName());
    }
    @Override
    public void handleQueueNoResponse(String token) {
        requireRoles("mark queue no response", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        QueueTicket ticket = findTicketOrThrow(token);
        requireDoctorOwns(ticket.getDoctorId(), "mark no-response for token " + token);
        realService.handleQueueNoResponse(token);
        realService.logActivity("QUEUE", "Skipped unresponsive token " + token, currentUser.getName());
    }
    @Override
    public void returnToWaitingQueue(String token) {
        requireRoles("return skipped token to queue", Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        QueueTicket ticket = findTicketOrThrow(token);
        requireDoctorOwns(ticket.getDoctorId(), "return token " + token + " to queue");
        realService.returnToWaitingQueue(token);
        realService.logActivity("QUEUE", "Returned token " + token + " to queue", currentUser.getName());
    }

    private QueueTicket findTicketOrThrow(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("Queue token cannot be empty.");
        }
        for (QueueTicket t : realService.getAllQueueTickets()) {
            if (t.getTokenNumber().equalsIgnoreCase(token.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Queue ticket not found: " + token);
    }
    @Override
    public int getWaitingCount(String doctorId) {
        return realService.getWaitingCount(doctorId);
    }

    // Consultations / Medical Records
    @Override
    public List<MedicalRecord> getAllMedicalRecords() {
        requireRoles("view medical records", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST);
        return realService.getAllMedicalRecords();
    }
    @Override
    public List<MedicalRecord> getMedicalHistory(String patientId) {
        requireRoles("view medical history", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST);
        return realService.getMedicalHistory(patientId);
    }
    @Override
    public MedicalRecord findMedicalRecordById(String id) {
        requireRoles("view medical records", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST);
        return realService.findMedicalRecordById(id);
    }
    @Override
    public String generateNextMedicalRecordId() {
        return realService.generateNextMedicalRecordId();
    }
    @Override
    public MedicalRecord createMedicalRecord(String id, String patientId, String doctorId, String appointmentId,
                                             LocalDateTime visitDateTime, String bp, int hr, double temp,
                                             int o2, String symptoms, String diagnosis, String notes) {
        requireRoles("create medical records", Role.ADMIN, Role.DOCTOR);
        requireDoctorOwns(doctorId, "create a medical record for another doctor");
        if (appointmentId != null && !appointmentId.trim().isEmpty()) {
            Appointment appt = realService.getAppointmentById(appointmentId.trim());
            requireDoctorOwns(appt.getDoctorId(), "create medical record for appointment " + appointmentId);
        }
        MedicalRecord rec = realService.createMedicalRecord(id, patientId, doctorId, appointmentId,
                visitDateTime, bp, hr, temp, o2, symptoms, diagnosis, notes);
        realService.logActivity("CONSULTATION", "Created medical record " + rec.getId() + " for " + patientId, currentUser.getName());
        return rec;
    }
    @Override
    public void updateClinicalDetails(String recordId, String bp, int hr, double temp,
                                      int o2, String symptoms, String diagnosis, String notes) {
        requireRoles("update medical records", Role.ADMIN, Role.DOCTOR);
        MedicalRecord existing = realService.findMedicalRecordById(recordId);
        if (existing == null) throw new IllegalArgumentException("Medical record not found: " + recordId);
        requireDoctorOwns(existing.getDoctorId(), "update medical record " + recordId);
        realService.updateClinicalDetails(recordId, bp, hr, temp, o2, symptoms, diagnosis, notes);
        realService.logActivity("CONSULTATION", "Updated medical record " + recordId, currentUser.getName());
    }
    @Override
    public List<TestRequest> getAllTestRequests() {
        requireRoles("view test requests", Role.ADMIN, Role.DOCTOR);
        return realService.getAllTestRequests();
    }
    @Override
    public List<TestRequest> getTestsForMedicalRecord(String mrId) {
        requireRoles("view test requests", Role.ADMIN, Role.DOCTOR);
        return realService.getTestsForMedicalRecord(mrId);
    }
    @Override public String generateNextTestRequestId() { return realService.generateNextTestRequestId(); }
    @Override
    public TestRequest requestTest(String id, String mrId, String testName, String instructions) {
        requireRoles("request diagnostic tests", Role.ADMIN, Role.DOCTOR);
        MedicalRecord mr = realService.findMedicalRecordById(mrId);
        if (mr == null) throw new IllegalArgumentException("Medical record not found: " + mrId);
        requireDoctorOwns(mr.getDoctorId(), "request test for medical record " + mrId);
        TestRequest tr = realService.requestTest(id, mrId, testName, instructions);
        realService.logActivity("CONSULTATION", "Requested test " + testName + " (" + tr.getId() + ")", currentUser.getName());
        return tr;
    }
    @Override
    public void completeTestRequest(String requestId) {
        requireRoles("complete test requests", Role.ADMIN, Role.DOCTOR);
        TestRequest tr = findTestOrThrow(requestId);
        requireDoctorOwns(tr.getDoctorId(), "complete test request " + requestId);
        realService.completeTestRequest(requestId);
        realService.logActivity("CONSULTATION", "Completed test request " + requestId, currentUser.getName());
    }
    @Override
    public void cancelTestRequest(String requestId) {
        requireRoles("cancel test requests", Role.ADMIN, Role.DOCTOR);
        TestRequest tr = findTestOrThrow(requestId);
        requireDoctorOwns(tr.getDoctorId(), "cancel test request " + requestId);
        realService.cancelTestRequest(requestId);
        realService.logActivity("CONSULTATION", "Cancelled test request " + requestId, currentUser.getName());
    }

    private TestRequest findTestOrThrow(String requestId) {
        for (TestRequest t : realService.getAllTestRequests()) {
            if (t.getId().equalsIgnoreCase(requestId)) return t;
        }
        throw new IllegalArgumentException("Test request not found: " + requestId);
    }

    // Prescriptions
    @Override
    public List<Prescription> getAllPrescriptions() {
        requireRoles("view prescriptions", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST, Role.ACCOUNTANT);
        return realService.getAllPrescriptions();
    }
    @Override
    public List<Prescription> getPrescriptionsByPatient(String patientId) {
        requireRoles("view prescriptions", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST, Role.ACCOUNTANT);
        return realService.getPrescriptionsByPatient(patientId);
    }
    @Override
    public Prescription findPrescriptionById(String id) {
        requireRoles("view prescriptions", Role.ADMIN, Role.DOCTOR, Role.PHARMACIST, Role.ACCOUNTANT);
        return realService.findPrescriptionById(id);
    }
    @Override public String generateNextPrescriptionId() { return realService.generateNextPrescriptionId(); }
    @Override
    public Prescription createPrescription(PrescriptionBuilder builder) {
        requireRoles("create prescriptions", Role.ADMIN, Role.DOCTOR);
        if (builder == null) throw new IllegalArgumentException("PrescriptionBuilder cannot be null.");
        Prescription preview = builder.build();
        requireDoctorOwns(preview.getDoctorId(), "issue a prescription for another doctor");
        if (!preview.getAppointmentId().isEmpty()) {
            Appointment appt = realService.getAppointmentById(preview.getAppointmentId());
            requireDoctorOwns(appt.getDoctorId(), "issue prescription for appointment " + preview.getAppointmentId());
        }
        Prescription rx = realService.createPrescription(builder);
        realService.logActivity("PHARMACY", "Issued prescription " + rx.getId(), currentUser.getName());
        return rx;
    }
    @Override
    public Prescription createPrescription(String patientId, String doctorId, String appointmentId, String notes) {
        requireRoles("create prescriptions", Role.ADMIN, Role.DOCTOR);
        requireDoctorOwns(doctorId, "issue a prescription for another doctor");
        if (appointmentId != null && !appointmentId.trim().isEmpty()) {
            Appointment appt = realService.getAppointmentById(appointmentId.trim());
            requireDoctorOwns(appt.getDoctorId(), "issue prescription for appointment " + appointmentId);
        }
        Prescription rx = realService.createPrescription(patientId, doctorId, appointmentId, notes);
        realService.logActivity("PHARMACY", "Created prescription " + rx.getId(), currentUser.getName());
        return rx;
    }
    @Override
    public void addPrescriptionItem(String rxId, PrescriptionItem item) {
        requireRoles("modify prescriptions", Role.ADMIN, Role.DOCTOR);
        Prescription rx = realService.findPrescriptionById(rxId);
        if (rx == null) throw new IllegalArgumentException("Prescription not found: " + rxId);
        requireDoctorOwns(rx.getDoctorId(), "modify prescription " + rxId);
        realService.addPrescriptionItem(rxId, item);
    }
    @Override
    public void rejectPrescription(String id) {
        requireRoles("reject prescriptions", Role.ADMIN, Role.PHARMACIST);
        realService.rejectPrescription(id);
        realService.logActivity("PHARMACY", "Rejected prescription " + id, currentUser.getName());
    }
    @Override
    public void cancelPrescription(String id) {
        requireRoles("cancel prescriptions", Role.ADMIN, Role.DOCTOR);
        Prescription rx = realService.findPrescriptionById(id);
        if (rx == null) throw new IllegalArgumentException("Prescription not found: " + id);
        requireDoctorOwns(rx.getDoctorId(), "cancel prescription " + id);
        realService.cancelPrescription(id);
        realService.logActivity("PHARMACY", "Cancelled prescription " + id, currentUser.getName());
    }

    // Pharmacy & Dispensing
    @Override public List<Medication> getAllMedications() { return realService.getAllMedications(); }
    @Override public List<Medication> searchMedications(String query) { return realService.searchMedications(query); }
    @Override public List<Medication> getLowStockMedications() { return realService.getLowStockMedications(); }
    @Override public Medication findMedicationById(String id) { return realService.findMedicationById(id); }
    @Override public String generateNextMedicationId() { return realService.generateNextMedicationId(); }
    @Override
    public void addMedication(Medication medication) {
        requireRoles("add medications", Role.ADMIN, Role.PHARMACIST);
        realService.addMedication(medication);
        realService.logActivity("PHARMACY", "Added medication " + medication.getName(), currentUser.getName());
    }
    @Override
    public void updateMedication(String id, String category, int reorderLevel, double unitPrice) {
        requireRoles("update medications", Role.ADMIN, Role.PHARMACIST);
        realService.updateMedication(id, category, reorderLevel, unitPrice);
        realService.logActivity("PHARMACY", "Updated medication " + id, currentUser.getName());
    }
    @Override
    public void updateMedication(String id, String category, int reorderLevel, double unitPrice, List<String> allergens) {
        requireRoles("update medications", Role.ADMIN, Role.PHARMACIST);
        realService.updateMedication(id, category, reorderLevel, unitPrice, allergens);
        realService.logActivity("PHARMACY", "Updated medication " + id + " (incl. allergens)", currentUser.getName());
    }
    @Override
    public void addStock(String id, int quantity) {
        requireRoles("restock medications", Role.ADMIN, Role.PHARMACIST);
        realService.addStock(id, quantity);
        realService.logActivity("PHARMACY", "Restocked +" + quantity + " units of " + id, currentUser.getName());
    }
    @Override
    public DispenseRecord dispenseItem(String rxId, String itemId, String pharmacistId, int qty) {
        requireRoles("dispense medications", Role.ADMIN, Role.PHARMACIST);
        if (currentUser.getRole() == Role.PHARMACIST
                && (pharmacistId == null || !pharmacistId.equalsIgnoreCase(currentUser.getId()))) {
            throw new SecurityException("Access denied: pharmacists can only dispense under their own ID ("
                    + currentUser.getId() + ").");
        }
        DispenseRecord rec = realService.dispenseItem(rxId, itemId, pharmacistId, qty);
        realService.logActivity("PHARMACY", "Dispensed " + qty + "x of " + rec.getMedicationId() + " (" + rxId + ")", currentUser.getName());
        return rec;
    }
    @Override
    public Invoice findInvoiceForDispense(String dispenseRecordId) {
        requireRoles("view invoices", Role.ADMIN, Role.PHARMACIST, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.findInvoiceForDispense(dispenseRecordId);
    }
    @Override
    public List<DispenseRecord> getAllDispenseRecords() {
        requireRoles("view dispensing log", Role.ADMIN, Role.PHARMACIST);
        return realService.getAllDispenseRecords();
    }
    @Override
    public List<DispenseRecord> getDispenseRecordsForPrescription(String rxId) {
        requireRoles("view dispensing log", Role.ADMIN, Role.PHARMACIST, Role.DOCTOR);
        return realService.getDispenseRecordsForPrescription(rxId);
    }
    @Override public List<String> getLowStockAlerts() { return realService.getLowStockAlerts(); }
    @Override
    public void clearLowStockAlerts() {
        requireRoles("clear low-stock alerts", Role.ADMIN, Role.PHARMACIST);
        realService.clearLowStockAlerts();
    }

    // Billing
    @Override
    public List<Invoice> getAllInvoices() {
        requireRoles("view invoices", Role.ADMIN, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.getAllInvoices();
    }
    @Override
    public Invoice findInvoiceById(String id) {
        requireRoles("view invoices", Role.ADMIN, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.findInvoiceById(id);
    }
    @Override
    public List<Invoice> getInvoicesByPatient(String pId) {
        requireRoles("view patient invoices", Role.ADMIN, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.getInvoicesByPatient(pId);
    }
    @Override
    public List<Invoice> getUnpaidOrPartialInvoices() {
        requireRoles("view unpaid invoices", Role.ADMIN, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.getUnpaidOrPartialInvoices();
    }
    @Override
    public List<Payment> getAllPayments() {
        requireRoles("view payment history", Role.ADMIN, Role.ACCOUNTANT);
        return realService.getAllPayments();
    }
    @Override
    public double getTotalCollectedRevenue() {
        return realService.getTotalCollectedRevenue();
    }
    @Override
    public double getTotalPendingBalance() {
        return realService.getTotalPendingBalance();
    }
    @Override
    public Invoice createInvoice(String pId, String apptId, List<InvoiceItem> items, double discount) {
        requireRoles("create invoices", Role.ADMIN, Role.ACCOUNTANT);
        Invoice inv = realService.createInvoice(pId, apptId, items, discount);
        realService.logActivity("BILLING", "Created invoice " + inv.getId() + " (EGP " + inv.getTotal() + ")", currentUser.getName());
        return inv;
    }
    @Override
    public List<backend.patterns.prototype.PaymentMethodPrototype> getPaymentMethodPrototypes() {
        requireRoles("view payment methods", Role.ADMIN, Role.ACCOUNTANT, Role.RECEPTIONIST);
        return realService.getPaymentMethodPrototypes();
    }
    @Override
    public Payment recordPayment(String invId, double amount, String method) {
        requireRoles("record payments", Role.ADMIN, Role.ACCOUNTANT);
        Payment pay = realService.recordPayment(invId, amount, method);
        realService.logActivity("BILLING", "Payment received: EGP " + pay.getAmount() + " (" + pay.getMethod() + ") on " + invId, currentUser.getName());
        return pay;
    }
    @Override
    public Payment recordPayment(String invId, double amount, String method, String referenceDetails) {
        requireRoles("record payments", Role.ADMIN, Role.ACCOUNTANT);
        Payment pay = realService.recordPayment(invId, amount, method, referenceDetails);
        realService.logActivity("BILLING", "Payment received: EGP " + pay.getAmount() + " (" + pay.getMethod() + ") on " + invId, currentUser.getName());
        return pay;
    }
    @Override
    public void cancelInvoice(String invId) {
        requireRoles("cancel invoices", Role.ADMIN, Role.ACCOUNTANT);
        realService.cancelInvoice(invId);
        realService.logActivity("BILLING", "Cancelled invoice " + invId, currentUser.getName());
    }

    // Admin Staff Management
    @Override
    public List<Administrator> getAllAdministrators() {
        requireRoles("manage administrators", Role.ADMIN);
        return realService.getAllAdministrators();
    }
    @Override public String generateNextAdministratorId() {
        requireRoles("manage administrators", Role.ADMIN);
        return realService.generateNextAdministratorId();
    }
    @Override
    public void addAdministrator(Administrator admin) {
        requireRoles("add administrators", Role.ADMIN);
        checkCrossRoleUsername(admin.getUsername(), null);
        realService.addAdministrator(admin);
        realService.logActivity("ADMIN", "Added administrator " + admin.getUsername(), currentUser.getName());
    }
    @Override
    public void updateAdministrator(Administrator admin) {
        requireRoles("update administrators", Role.ADMIN);
        checkCrossRoleUsername(admin.getUsername(), admin.getId());
        realService.updateAdministrator(admin);
        realService.logActivity("ADMIN", "Updated administrator " + admin.getId(), currentUser.getName());
    }
    @Override
    public void setAdministratorActive(String id, boolean active) {
        requireRoles("change administrator status", Role.ADMIN);
        if (!active && id != null && id.equalsIgnoreCase(currentUser.getId())) {
            throw new IllegalStateException("You cannot deactivate your own currently logged-in administrator account.");
        }
        realService.setAdministratorActive(id, active);
        realService.logActivity("ADMIN", (active ? "Reactivated " : "Deactivated ") + "admin " + id, currentUser.getName());
    }

    @Override
    public List<Receptionist> getAllReceptionists() {
        requireRoles("manage receptionists", Role.ADMIN);
        return realService.getAllReceptionists();
    }
    @Override public String generateNextReceptionistId() {
        requireRoles("manage receptionists", Role.ADMIN);
        return realService.generateNextReceptionistId();
    }
    @Override
    public void addReceptionist(Receptionist r) {
        requireRoles("add receptionists", Role.ADMIN);
        checkCrossRoleUsername(r.getUsername(), null);
        realService.addReceptionist(r);
        realService.logActivity("ADMIN", "Added receptionist " + r.getUsername(), currentUser.getName());
    }
    @Override
    public void updateReceptionist(Receptionist r) {
        requireRoles("update receptionists", Role.ADMIN);
        checkCrossRoleUsername(r.getUsername(), r.getId());
        realService.updateReceptionist(r);
        realService.logActivity("ADMIN", "Updated receptionist " + r.getId(), currentUser.getName());
    }
    @Override
    public void setReceptionistActive(String id, boolean active) {
        requireRoles("change receptionist status", Role.ADMIN);
        realService.setReceptionistActive(id, active);
        realService.logActivity("ADMIN", (active ? "Reactivated " : "Deactivated ") + "receptionist " + id, currentUser.getName());
    }

    @Override
    public List<Pharmacist> getAllPharmacists() {
        requireRoles("view pharmacists", Role.ADMIN, Role.PHARMACIST);
        return realService.getAllPharmacists();
    }
    @Override
    public List<Pharmacist> getActivePharmacists() {
        requireRoles("view pharmacists", Role.ADMIN, Role.PHARMACIST);
        return realService.getActivePharmacists();
    }
    @Override public String generateNextPharmacistId() {
        requireRoles("manage pharmacists", Role.ADMIN);
        return realService.generateNextPharmacistId();
    }
    @Override
    public void addPharmacist(Pharmacist ph) {
        requireRoles("add pharmacists", Role.ADMIN);
        checkCrossRoleUsername(ph.getUsername(), null);
        realService.addPharmacist(ph);
        realService.logActivity("ADMIN", "Added pharmacist " + ph.getUsername(), currentUser.getName());
    }
    @Override
    public void updatePharmacist(Pharmacist ph) {
        requireRoles("update pharmacists", Role.ADMIN);
        checkCrossRoleUsername(ph.getUsername(), ph.getId());
        realService.updatePharmacist(ph);
        realService.logActivity("ADMIN", "Updated pharmacist " + ph.getId(), currentUser.getName());
    }
    @Override
    public void setPharmacistActive(String id, boolean active) {
        requireRoles("change pharmacist status", Role.ADMIN);
        realService.setPharmacistActive(id, active);
        realService.logActivity("ADMIN", (active ? "Reactivated " : "Deactivated ") + "pharmacist " + id, currentUser.getName());
    }

    @Override
    public List<Accountant> getAllAccountants() {
        requireRoles("manage accountants", Role.ADMIN);
        return realService.getAllAccountants();
    }
    @Override public String generateNextAccountantId() {
        requireRoles("manage accountants", Role.ADMIN);
        return realService.generateNextAccountantId();
    }
    @Override
    public void addAccountant(Accountant a) {
        requireRoles("add accountants", Role.ADMIN);
        checkCrossRoleUsername(a.getUsername(), null);
        realService.addAccountant(a);
        realService.logActivity("ADMIN", "Added accountant " + a.getUsername(), currentUser.getName());
    }
    @Override
    public void updateAccountant(Accountant a) {
        requireRoles("update accountants", Role.ADMIN);
        checkCrossRoleUsername(a.getUsername(), a.getId());
        realService.updateAccountant(a);
        realService.logActivity("ADMIN", "Updated accountant " + a.getId(), currentUser.getName());
    }
    @Override
    public void setAccountantActive(String id, boolean active) {
        requireRoles("change accountant status", Role.ADMIN);
        realService.setAccountantActive(id, active);
        realService.logActivity("ADMIN", (active ? "Reactivated " : "Deactivated ") + "accountant " + id, currentUser.getName());
    }
}
