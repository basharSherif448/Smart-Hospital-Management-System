package backend.patterns.proxy;

import backend.handlers.AppointmentHandler;
import backend.handlers.DispensingHandler;
import backend.handlers.MedicalRecordHandler;
import backend.handlers.MedicationHandler;
import backend.handlers.PrescriptionHandler;
import backend.handlers.QueueHandler;
import backend.managers.AccountantManager;
import backend.managers.AdministratorManager;
import backend.managers.AppointmentManager;
import backend.managers.BillingManager;
import backend.managers.DepartmentManager;
import backend.managers.DispensingManager;
import backend.managers.DoctorManager;
import backend.managers.MedicalRecordManager;
import backend.managers.PatientManager;
import backend.managers.PharmacistManager;
import backend.managers.PharmacyManager;
import backend.managers.PrescriptionManager;
import backend.managers.QueueManager;
import backend.managers.ReceptionistManager;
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
import backend.patterns.facade.ConsultationPharmacyFacade;
import backend.patterns.observer.LowStockObserver;
import backend.patterns.strategy.QueueStrategy;
import backend.repository.AppointmentRepository;
import backend.repository.QueueRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * RealSubject for HospitalService. Coordinates all domain managers, repositories,
 * the ConsultationPharmacyFacade, LowStockObserver, and the activity log.
 * Should only be accessed by GUI layers through HospitalServiceProxy.
 */
public class HospitalServiceImpl implements HospitalService {
    private static final int MAX_ACTIVITY_LOG = 50;

    private final AdministratorManager administratorManager;
    private final DoctorManager doctorManager;
    private final ReceptionistManager receptionistManager;
    private final PharmacistManager pharmacistManager;
    private final AccountantManager accountantManager;

    private final DepartmentManager departmentManager;
    private final PatientManager patientManager;
    private final AppointmentManager appointmentManager;
    private final QueueManager queueManager;
    private final MedicalRecordManager medicalRecordManager;
    private final PrescriptionManager prescriptionManager;
    private final PharmacyManager pharmacyManager;
    private final DispensingManager dispensingManager;
    private final BillingManager billingManager;

    private final ConsultationPharmacyFacade clinicalFacade;
    private final LowStockObserver lowStockObserver;
    private final LinkedList<ActivityLogEntry> activityLog = new LinkedList<>();

    public HospitalServiceImpl(AdministratorManager administratorManager,
                               DoctorManager doctorManager,
                               ReceptionistManager receptionistManager,
                               PharmacistManager pharmacistManager,
                               AccountantManager accountantManager) {
        this.administratorManager = administratorManager;
        this.doctorManager = doctorManager;
        this.receptionistManager = receptionistManager;
        this.pharmacistManager = pharmacistManager;
        this.accountantManager = accountantManager;

        this.departmentManager = DepartmentManager.getInstance();
        this.patientManager = PatientManager.getInstance();

        AppointmentRepository appointmentRepository = new AppointmentRepository("data/appointments.csv");
        QueueRepository queueRepository = new QueueRepository("data/queue.csv");
        AppointmentHandler appointmentHandler = new AppointmentHandler(appointmentRepository);
        QueueHandler queueHandler = new QueueHandler(queueRepository, appointmentRepository);
        this.appointmentManager = new AppointmentManager(appointmentHandler, doctorManager, patientManager);
        this.queueManager = new QueueManager(queueHandler);

        this.medicalRecordManager = new MedicalRecordManager(
                new MedicalRecordHandler("data/medical_records.csv", "data/test_requests.csv"));
        this.prescriptionManager = new PrescriptionManager(
                new PrescriptionHandler("data/prescriptions.csv", "data/prescription_items.csv"));
        this.pharmacyManager = new PharmacyManager(new MedicationHandler("data/medications.csv"));
        this.dispensingManager = new DispensingManager(
                pharmacyManager, prescriptionManager,
                new DispensingHandler("data/dispensing_log.csv"),
                pharmacistManager);

        this.lowStockObserver = new LowStockObserver();
        this.dispensingManager.addObserver(lowStockObserver);

        this.clinicalFacade = new ConsultationPharmacyFacade(
                medicalRecordManager, prescriptionManager, pharmacyManager, dispensingManager);

        this.billingManager = BillingManager.getInstance();

        // Seed initial system startup entry
        logActivity("SYSTEM", "CareFlow Hospital System initialized", "System");
    }

    public HospitalServiceImpl(AdministratorManager administratorManager,
                               DoctorManager doctorManager,
                               ReceptionistManager receptionistManager,
                               PharmacistManager pharmacistManager,
                               AccountantManager accountantManager,
                               DepartmentManager departmentManager,
                               PatientManager patientManager,
                               AppointmentManager appointmentManager,
                               QueueManager queueManager,
                               MedicalRecordManager medicalRecordManager,
                               PrescriptionManager prescriptionManager,
                               PharmacyManager pharmacyManager,
                               DispensingManager dispensingManager,
                               BillingManager billingManager) {
        this.administratorManager = administratorManager;
        this.doctorManager = doctorManager;
        this.receptionistManager = receptionistManager;
        this.pharmacistManager = pharmacistManager;
        this.accountantManager = accountantManager;
        this.departmentManager = departmentManager;
        this.patientManager = patientManager;
        this.appointmentManager = appointmentManager;
        this.queueManager = queueManager;
        this.medicalRecordManager = medicalRecordManager;
        this.prescriptionManager = prescriptionManager;
        this.pharmacyManager = pharmacyManager;
        this.dispensingManager = dispensingManager;
        this.billingManager = billingManager;
        this.lowStockObserver = new LowStockObserver();
        this.dispensingManager.addObserver(lowStockObserver);
        this.clinicalFacade = new ConsultationPharmacyFacade(
                medicalRecordManager, prescriptionManager, pharmacyManager, dispensingManager);
    }

    @Override public User getCurrentUser() { return null; }
    @Override public Role getCurrentRole() { return null; }
    @Override public boolean canAccessModule(String moduleName) { return true; }

    @Override
    public boolean isUsernameTaken(String username, String ignoreId) {
        if (username == null || username.trim().isEmpty()) return false;
        String u = username.trim();
        User a = administratorManager.findByUsername(u);
        if (a != null && (ignoreId == null || !a.getId().equalsIgnoreCase(ignoreId))) return true;
        User d = doctorManager.findByUsername(u);
        if (d != null && (ignoreId == null || !d.getId().equalsIgnoreCase(ignoreId))) return true;
        User r = receptionistManager.findByUsername(u);
        if (r != null && (ignoreId == null || !r.getId().equalsIgnoreCase(ignoreId))) return true;
        User ph = pharmacistManager.findByUsername(u);
        if (ph != null && (ignoreId == null || !ph.getId().equalsIgnoreCase(ignoreId))) return true;
        User ac = accountantManager.findByUsername(u);
        if (ac != null && (ignoreId == null || !ac.getId().equalsIgnoreCase(ignoreId))) return true;
        return false;
    }

    private String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("[^0-9]", "");
    }

    private boolean matchesContact(backend.model.People.Person person, String normPhone, String normEmail, String ignoreId) {
        if (person == null) return false;
        if (ignoreId != null && person.getId().equalsIgnoreCase(ignoreId)) return false;
        if (!normPhone.isEmpty() && normalizePhone(person.getPhone()).equals(normPhone)) return true;
        if (!normEmail.isEmpty() && person.getEmail() != null && person.getEmail().trim().equalsIgnoreCase(normEmail)) return true;
        return false;
    }

    @Override
    public boolean isEmailTaken(String email, String ignoreId) {
        if (email == null || email.trim().isEmpty()) return false;
        String normEmail = email.trim().toLowerCase();
        for (Patient p : patientManager.getAllPatients()) if (matchesContact(p, "", normEmail, ignoreId)) return true;
        for (Administrator a : administratorManager.getAllAdministrators()) if (matchesContact(a, "", normEmail, ignoreId)) return true;
        for (Doctor d : doctorManager.getAllDoctors()) if (matchesContact(d, "", normEmail, ignoreId)) return true;
        for (Receptionist r : receptionistManager.getAllReceptionists()) if (matchesContact(r, "", normEmail, ignoreId)) return true;
        for (Pharmacist ph : pharmacistManager.getAllPharmacists()) if (matchesContact(ph, "", normEmail, ignoreId)) return true;
        for (Accountant ac : accountantManager.getAllAccountants()) if (matchesContact(ac, "", normEmail, ignoreId)) return true;
        return false;
    }

    @Override
    public boolean isPhoneTaken(String phone, String ignoreId) {
        String normPhone = normalizePhone(phone);
        if (normPhone.isEmpty()) return false;
        for (Patient p : patientManager.getAllPatients()) if (matchesContact(p, normPhone, "", ignoreId)) return true;
        for (Administrator a : administratorManager.getAllAdministrators()) if (matchesContact(a, normPhone, "", ignoreId)) return true;
        for (Doctor d : doctorManager.getAllDoctors()) if (matchesContact(d, normPhone, "", ignoreId)) return true;
        for (Receptionist r : receptionistManager.getAllReceptionists()) if (matchesContact(r, normPhone, "", ignoreId)) return true;
        for (Pharmacist ph : pharmacistManager.getAllPharmacists()) if (matchesContact(ph, normPhone, "", ignoreId)) return true;
        for (Accountant ac : accountantManager.getAllAccountants()) if (matchesContact(ac, normPhone, "", ignoreId)) return true;
        return false;
    }

    private void validateGlobalContactUniqueness(String phone, String email, String ignoreId) {
        if (isPhoneTaken(phone, ignoreId)) {
            throw new IllegalArgumentException("Phone number '" + phone
                    + "' is already registered to another patient or staff account.");
        }
        if (email != null && !email.trim().isEmpty() && isEmailTaken(email, ignoreId)) {
            throw new IllegalArgumentException("Email address '" + email.trim()
                    + "' is already registered to another patient or staff account.");
        }
    }

    @Override
    public List<ActivityLogEntry> getRecentActivities() {
        return Collections.unmodifiableList(new ArrayList<>(activityLog));
    }

    @Override
    public void logActivity(String category, String message, String actor) {
        activityLog.addFirst(new ActivityLogEntry(category, message, actor, LocalTime.now()));
        while (activityLog.size() > MAX_ACTIVITY_LOG) {
            activityLog.removeLast();
        }
    }

    // Departments
    @Override public List<Department> getAllDepartments() { return departmentManager.getAllDepartments(); }
    @Override public Department findDepartmentById(String id) { return departmentManager.findById(id); }
    @Override public Department findDepartmentByName(String name) { return departmentManager.findByName(name); }
    @Override public String generateNextDepartmentId() { return departmentManager.generateNextId(); }
    @Override public void addDepartment(Department d) { departmentManager.addDepartment(d); }
    @Override public void updateDepartment(String id, String name, String desc) { departmentManager.updateDepartment(id, name, desc); }
    @Override
    public void deleteDepartment(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Department ID cannot be empty.");
        }
        String deptId = id.trim();
        for (Doctor d : doctorManager.getAllDoctors()) {
            if (d.getDepartment().getId().equalsIgnoreCase(deptId)) {
                throw new IllegalStateException("Cannot delete department " + deptId
                        + " because doctor " + d.getName() + " (" + d.getId() + ") is assigned to it.");
            }
        }
        for (Appointment a : appointmentManager.getAllAppointments()) {
            if (a.getDepartmentId().equalsIgnoreCase(deptId)) {
                throw new IllegalStateException("Cannot delete department " + deptId
                        + " because appointment history references it (" + a.getId() + ").");
            }
        }
        departmentManager.deleteDepartment(deptId);
    }

    // Doctors
    @Override public List<Doctor> getAllDoctors() { return doctorManager.getAllDoctors(); }
    @Override public List<Doctor> getActiveDoctors() { return doctorManager.getActiveDoctors(); }
    @Override public List<Doctor> getDoctorsByDepartment(String deptId) { return doctorManager.getDoctorsByDepartment(deptId); }
    @Override public Doctor findDoctorById(String id) { return doctorManager.findById(id); }
    @Override public String generateNextDoctorId() { return doctorManager.generateNextId(); }
    @Override
    public void addDoctor(Doctor doctor) {
        if (doctor != null) validateGlobalContactUniqueness(doctor.getPhone(), doctor.getEmail(), null);
        doctorManager.addDoctor(doctor);
    }
    @Override
    public void updateDoctor(Doctor doctor) {
        if (doctor != null) validateGlobalContactUniqueness(doctor.getPhone(), doctor.getEmail(), doctor.getId());
        doctorManager.updateDoctor(doctor);
    }
    @Override
    public void setDoctorActive(String id, boolean active) {
        if (active) doctorManager.reactivateDoctor(id);
        else doctorManager.deactivateDoctor(id);
    }

    // Patients
    @Override public List<Patient> getAllPatients() { return patientManager.getAllPatients(); }
    @Override public List<Patient> getActivePatients() { return patientManager.getActivePatients(); }
    @Override public List<Patient> searchPatients(String query) { return patientManager.searchPatients(query); }
    @Override public Patient findPatientById(String id) { return patientManager.findById(id); }
    @Override public String generateNextPatientId() { return patientManager.generateNextId(); }
    @Override
    public void registerPatient(Patient patient) {
        if (patient != null) validateGlobalContactUniqueness(patient.getPhone(), patient.getEmail(), null);
        patientManager.registerPatient(patient);
    }
    @Override
    public void updatePatient(Patient patient) {
        if (patient != null) validateGlobalContactUniqueness(patient.getPhone(), patient.getEmail(), patient.getId());
        patientManager.updatePatient(patient);
    }
    @Override
    public void setPatientActive(String id, boolean active) {
        if (active) patientManager.reactivatePatient(id);
        else patientManager.deactivatePatient(id);
    }

    // Appointments
    @Override public List<Appointment> getAllAppointments() { return appointmentManager.getAllAppointments(); }
    @Override public Appointment getAppointmentById(String id) { return appointmentManager.getAppointmentById(id); }
    @Override public List<Appointment> getPatientAppointments(String patientId) { return appointmentManager.getPatientAppointments(patientId); }
    @Override public List<Appointment> getDoctorAppointments(String doctorId) { return appointmentManager.getDoctorAppointments(doctorId); }
    @Override public List<LocalTime> getAvailableSlots(String doctorId, LocalDate date) { return appointmentManager.getAvailableSlots(doctorId, date); }
    @Override
    public Appointment bookAppointment(String pId, String dId, String deptId, LocalDate date, LocalTime start, LocalTime end, String notes) {
        return appointmentManager.bookAppointment(pId, dId, deptId, date, start, end, notes);
    }
    @Override
    public void rescheduleAppointment(String id, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        appointmentManager.rescheduleAppointment(id, newDate, newStart, newEnd);
    }
    @Override
    public void cancelAppointment(String id) {
        QueueTicket ticket = queueManager.findByAppointmentId(id);
        if (ticket != null
                && (ticket.getStatus() == backend.model.enums.QueueStatus.IN_CONSULTATION
                || ticket.getStatus() == backend.model.enums.QueueStatus.DONE)) {
            throw new IllegalStateException("Cannot cancel appointment because queue ticket "
                    + ticket.getTokenNumber() + " is already " + ticket.getStatus() + ".");
        }
        appointmentManager.cancelAppointment(id);
        if (ticket != null && ticket.getStatus() != backend.model.enums.QueueStatus.CANCELLED) {
            queueManager.cancelQueueTicket(ticket.getTokenNumber());
        }
    }

    @Override public void checkInAppointment(String id) { appointmentManager.checkInAppointment(id); }

    @Override
    public void startAppointment(String id) {
        Appointment appt = appointmentManager.getAppointmentById(id);
        if (appt.getStatus() != backend.model.enums.AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Appointment must be checked in first.");
        }
        QueueTicket ticket = queueManager.findByAppointmentId(id);
        if (ticket != null) {
            if (ticket.getStatus() == backend.model.enums.QueueStatus.WAITING) {
                throw new IllegalStateException("Patient token " + ticket.getTokenNumber()
                        + " must be called from the queue before starting the visit.");
            }
            if (ticket.getStatus() == backend.model.enums.QueueStatus.SKIPPED) {
                throw new IllegalStateException("Patient token " + ticket.getTokenNumber()
                        + " is skipped. Return them to the queue and call them first.");
            }
            if (ticket.getStatus() == backend.model.enums.QueueStatus.CANCELLED
                    || ticket.getStatus() == backend.model.enums.QueueStatus.DONE) {
                throw new IllegalStateException("Queue ticket " + ticket.getTokenNumber()
                        + " is already " + ticket.getStatus() + ".");
            }
            if (ticket.getStatus() == backend.model.enums.QueueStatus.CALLED) {
                queueManager.startConsultation(ticket.getTokenNumber());
            }
        }
        // Prevent doctor from having two IN_PROGRESS appointments at the same time
        for (Appointment other : appointmentManager.getDoctorAppointments(appt.getDoctorId())) {
            if (!other.getId().equalsIgnoreCase(appt.getId())
                    && other.getStatus() == backend.model.enums.AppointmentStatus.IN_PROGRESS) {
                throw new IllegalStateException("Doctor already has an appointment in progress ("
                        + other.getId() + "). Complete it first.");
            }
        }
        appointmentManager.startAppointment(id);
    }

    @Override
    public void completeAppointment(String id) {
        Appointment appt = appointmentManager.getAppointmentById(id);
        if (appt.getStatus() != backend.model.enums.AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Appointment must be in progress first.");
        }
        QueueTicket ticket = queueManager.findByAppointmentId(id);
        if (ticket != null && ticket.getStatus() != backend.model.enums.QueueStatus.DONE) {
            if (ticket.getStatus() != backend.model.enums.QueueStatus.IN_CONSULTATION) {
                throw new IllegalStateException("Queue ticket " + ticket.getTokenNumber()
                        + " must be IN_CONSULTATION before completing the visit.");
            }
            queueManager.completeQueueTicket(ticket.getTokenNumber());
        }
        appointmentManager.completeAppointment(id);
    }

    @Override public void markNoShow(String id) { appointmentManager.markNoShow(id); }

    // Queue
    @Override public QueueStrategy getQueueStrategy() { return queueManager.getStrategy(); }
    @Override public void setQueueStrategy(QueueStrategy strategy) { queueManager.setStrategy(strategy); }
    @Override public List<QueueTicket> getAllQueueTickets() { return queueManager.getAllTickets(); }
    @Override public List<QueueTicket> getWaitingQueue(String doctorId) { return queueManager.getWaitingQueue(doctorId); }
    @Override public List<QueueTicket> getDoctorQueue(String doctorId) { return queueManager.getDoctorQueue(doctorId); }
    @Override public QueueTicket findQueueTicketByAppointment(String apptId) { return queueManager.findByAppointmentId(apptId); }
    @Override public QueueTicket addToQueue(String apptId, Priority priority) { return queueManager.addToQueue(apptId, priority); }
    @Override public QueueTicket callNextPatient(String doctorId) { return queueManager.callNextPatient(doctorId); }
    @Override
    public void startQueueConsultation(String token) {
        QueueTicket ticket = queueManager.getTicketByToken(token);
        Appointment appt = appointmentManager.getAppointmentById(ticket.getAppointmentId());
        if (appt.getStatus() != backend.model.enums.AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Linked appointment " + appt.getId()
                    + " must be CHECKED_IN before starting consultation.");
        }
        for (Appointment other : appointmentManager.getDoctorAppointments(appt.getDoctorId())) {
            if (!other.getId().equalsIgnoreCase(appt.getId())
                    && other.getStatus() == backend.model.enums.AppointmentStatus.IN_PROGRESS) {
                throw new IllegalStateException("Doctor already has an appointment in progress ("
                        + other.getId() + "). Complete it first.");
            }
        }
        queueManager.startConsultation(token);
        appointmentManager.startAppointment(appt.getId());
    }
    @Override
    public void completeQueueTicket(String token) {
        QueueTicket ticket = queueManager.getTicketByToken(token);
        Appointment appt = appointmentManager.getAppointmentById(ticket.getAppointmentId());
        if (appt.getStatus() != backend.model.enums.AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Linked appointment " + appt.getId()
                    + " must be IN_PROGRESS before completing the ticket.");
        }
        queueManager.completeQueueTicket(token);
        appointmentManager.completeAppointment(appt.getId());
    }
    @Override
    public void handleQueueNoResponse(String token) {
        queueManager.handleNoResponse(token);
        appointmentManager.syncFromRepository();
    }
    @Override public void returnToWaitingQueue(String token) { queueManager.returnToWaitingQueue(token); }
    @Override public int getWaitingCount(String doctorId) { return queueManager.getWaitingCount(doctorId); }

    // Consultations / Medical Records
    @Override public List<MedicalRecord> getAllMedicalRecords() { return medicalRecordManager.getAllMedicalRecords(); }
    @Override public List<MedicalRecord> getMedicalHistory(String patientId) { return clinicalFacade.getPatientMedicalHistory(patientId); }
    @Override public MedicalRecord findMedicalRecordById(String id) { return medicalRecordManager.findById(id); }
    @Override public String generateNextMedicalRecordId() { return medicalRecordManager.generateNextMedicalRecordId(); }
    private void validateClinicalLink(String patientId, String doctorId, String appointmentId, boolean requireActivePatient) {
        Patient patient = patientManager.findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        if (requireActivePatient && !patient.isActive()) {
            throw new IllegalArgumentException("Patient is inactive: " + patientId);
        }
        Doctor doctor = doctorManager.findById(doctorId);
        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Doctor not found or inactive: " + doctorId);
        }
        if (appointmentId != null && !appointmentId.trim().isEmpty()) {
            Appointment appt = appointmentManager.getAppointmentById(appointmentId.trim());
            if (!appt.getPatientId().equalsIgnoreCase(patientId.trim())) {
                throw new IllegalArgumentException("Appointment " + appt.getId()
                        + " does not belong to patient " + patientId + ".");
            }
            if (!appt.getDoctorId().equalsIgnoreCase(doctorId.trim())) {
                throw new IllegalArgumentException("Appointment " + appt.getId()
                        + " is assigned to " + appt.getDoctorId() + ", not " + doctorId + ".");
            }
            backend.model.enums.AppointmentStatus st = appt.getStatus();
            if (st != backend.model.enums.AppointmentStatus.CHECKED_IN
                    && st != backend.model.enums.AppointmentStatus.IN_PROGRESS
                    && st != backend.model.enums.AppointmentStatus.COMPLETED) {
                throw new IllegalStateException("Cannot link consultation/prescription to an appointment in status " + st + ".");
            }
        }
    }

    @Override
    public MedicalRecord createMedicalRecord(String id, String patientId, String doctorId, String appointmentId,
                                             LocalDateTime visitDateTime, String bp, int hr, double temp,
                                             int o2, String symptoms, String diagnosis, String notes) {
        validateClinicalLink(patientId, doctorId, appointmentId, true);
        if (appointmentId != null && !appointmentId.trim().isEmpty()) {
            for (MedicalRecord existing : medicalRecordManager.getMedicalHistory(patientId)) {
                if (existing.getAppointmentId().equalsIgnoreCase(appointmentId.trim())) {
                    throw new IllegalArgumentException("A medical record (" + existing.getId()
                            + ") already exists for appointment " + appointmentId.trim()
                            + ". Please load and update it instead.");
                }
            }
        }
        return clinicalFacade.createConsultation(id, patientId, doctorId, appointmentId,
                visitDateTime, bp, hr, temp, o2, symptoms, diagnosis, notes);
    }
    @Override
    public void updateClinicalDetails(String recordId, String bp, int hr, double temp,
                                      int o2, String symptoms, String diagnosis, String notes) {
        medicalRecordManager.updateClinicalDetails(recordId, bp, hr, temp, o2, symptoms, diagnosis, notes);
    }
    @Override public List<TestRequest> getAllTestRequests() { return medicalRecordManager.getAllTestRequests(); }
    @Override public List<TestRequest> getTestsForMedicalRecord(String mrId) { return medicalRecordManager.getTestsForMedicalRecord(mrId); }
    @Override public String generateNextTestRequestId() { return medicalRecordManager.generateNextTestRequestId(); }
    @Override
    public TestRequest requestTest(String id, String mrId, String testName, String instructions) {
        return clinicalFacade.requestTest(mrId, id, testName, instructions);
    }
    @Override public void completeTestRequest(String requestId) { clinicalFacade.completeTest(requestId); }
    @Override public void cancelTestRequest(String requestId) { clinicalFacade.cancelTest(requestId); }

    // Prescriptions
    @Override public List<Prescription> getAllPrescriptions() { return prescriptionManager.getAllPrescriptions(); }
    @Override public List<Prescription> getPrescriptionsByPatient(String patientId) { return prescriptionManager.getPrescriptionsByPatient(patientId); }
    @Override public Prescription findPrescriptionById(String id) { return prescriptionManager.findById(id); }
    @Override public String generateNextPrescriptionId() { return prescriptionManager.generateNextPrescriptionId(); }
    private void checkAllergySafety(Patient patient, Medication medication) {
        List<String> conflicts = backend.util.AllergyChecker.findConflicts(patient, medication);
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Allergy conflict! Patient " + patient.getName()
                    + " cannot receive '" + medication.getName() + "' — matched: "
                    + String.join("; ", conflicts) + ".");
        }
    }

    @Override
    public Prescription createPrescription(PrescriptionBuilder builder) {
        if (builder == null) {
            throw new IllegalArgumentException("PrescriptionBuilder cannot be null.");
        }
        Prescription built = builder.build();
        validateClinicalLink(built.getPatientId(), built.getDoctorId(), built.getAppointmentId(), true);
        Patient patient = patientManager.findById(built.getPatientId());
        for (PrescriptionItem item : built.getItems()) {
            Medication med = pharmacyManager.findById(item.getMedicationId());
            if (med == null) {
                throw new IllegalArgumentException("Unknown medication ID: " + item.getMedicationId());
            }
            checkAllergySafety(patient, med);
        }
        return prescriptionManager.createPrescription(builder);
    }
    @Override
    public Prescription createPrescription(String patientId, String doctorId, String appointmentId, String notes) {
        validateClinicalLink(patientId, doctorId, appointmentId, true);
        return prescriptionManager.createPrescription(patientId, doctorId, appointmentId, notes);
    }
    @Override
    public void addPrescriptionItem(String rxId, PrescriptionItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Prescription item cannot be null.");
        }
        Medication med = pharmacyManager.findById(item.getMedicationId());
        if (med == null) {
            throw new IllegalArgumentException("Unknown medication ID: " + item.getMedicationId());
        }
        Prescription rx = prescriptionManager.findById(rxId);
        if (rx != null) {
            Patient patient = patientManager.findById(rx.getPatientId());
            checkAllergySafety(patient, med);
        }
        clinicalFacade.addPrescriptionItem(rxId, item);
    }
    @Override public void rejectPrescription(String id) { prescriptionManager.rejectPrescription(id); }
    @Override public void cancelPrescription(String id) { prescriptionManager.cancelPrescription(id); }

    // Pharmacy & Dispensing
    @Override public List<Medication> getAllMedications() { return pharmacyManager.getAllMedications(); }
    @Override public List<Medication> searchMedications(String query) { return pharmacyManager.searchMedications(query); }
    @Override public List<Medication> getLowStockMedications() { return clinicalFacade.getLowStockMedications(); }
    @Override public Medication findMedicationById(String id) { return clinicalFacade.findMedication(id); }
    @Override public String generateNextMedicationId() { return pharmacyManager.generateNextId(); }
    @Override public void addMedication(Medication med) { pharmacyManager.addMedication(med); }
    @Override public void updateMedication(String id, String cat, int reorder, double price) { pharmacyManager.updateMedication(id, cat, reorder, price); }
    @Override public void updateMedication(String id, String cat, int reorder, double price, List<String> allergens) { pharmacyManager.updateMedication(id, cat, reorder, price, allergens); }
    @Override public void addStock(String id, int qty) { clinicalFacade.addMedicationStock(id, qty); }
    @Override
    public DispenseRecord dispenseItem(String rxId, String itemId, String pharmacistId, int qty) {
        // Validate allergy safety before dispensing as a second safety barrier
        Prescription rx = prescriptionManager.findById(rxId);
        if (rx != null) {
            Patient patient = patientManager.findById(rx.getPatientId());
            for (PrescriptionItem pi : rx.getItems()) {
                if (pi.getId().equalsIgnoreCase(itemId)) {
                    Medication med = pharmacyManager.findById(pi.getMedicationId());
                    if (med != null) {
                        checkAllergySafety(patient, med);
                    }
                    break;
                }
            }
        }

        DispenseRecord rec = clinicalFacade.dispensePrescriptionItem(rxId, itemId, pharmacistId, qty);

        // Automatically generate an UNPAID invoice for the exact dispensed amount (full OR partial)
        Prescription updatedRx = prescriptionManager.findById(rec.getPrescriptionId());
        Medication dispensedMed = pharmacyManager.findById(rec.getMedicationId());
        if (updatedRx != null && dispensedMed != null) {
            String desc = "Medication: " + dispensedMed.getName()
                    + " (" + rec.getPrescriptionId() + " / " + rec.getId() + ")";
            InvoiceItem line = new InvoiceItem(
                    "TMP-1", "TMP", desc, rec.getQuantity(), dispensedMed.getUnitPrice());
            Invoice inv = billingManager.createInvoice(
                    updatedRx.getPatientId(),
                    updatedRx.getAppointmentId(),
                    List.of(line),
                    0.0);
            logActivity("BILLING",
                    String.format("Auto-invoice %s (EGP %.2f) for %s (%dx %s)",
                            inv.getId(), inv.getTotal(), rec.getId(), rec.getQuantity(), dispensedMed.getName()),
                    "Pharmacy Auto-Billing");
        }
        return rec;
    }

    @Override
    public Invoice findInvoiceForDispense(String dispenseRecordId) {
        if (dispenseRecordId == null || dispenseRecordId.trim().isEmpty()) return null;
        String marker = "/ " + dispenseRecordId.trim() + ")";
        for (Invoice inv : billingManager.getAllInvoices()) {
            for (InvoiceItem item : inv.getItems()) {
                if (item.getDescription().contains(marker)) {
                    return inv;
                }
            }
        }
        return null;
    }
    @Override public List<DispenseRecord> getAllDispenseRecords() { return dispensingManager.getAllRecords(); }
    @Override public List<DispenseRecord> getDispenseRecordsForPrescription(String rxId) { return clinicalFacade.getDispensingHistory(rxId); }
    @Override public List<String> getLowStockAlerts() { return lowStockObserver.getAlerts(); }
    @Override public void clearLowStockAlerts() { lowStockObserver.clearAlerts(); }

    // Billing
    @Override public List<Invoice> getAllInvoices() { return billingManager.getAllInvoices(); }
    @Override public Invoice findInvoiceById(String id) { return billingManager.findById(id); }
    @Override public List<Invoice> getInvoicesByPatient(String pId) { return billingManager.getInvoicesByPatient(pId); }
    @Override public List<Invoice> getUnpaidOrPartialInvoices() { return billingManager.getUnpaidOrPartialInvoices(); }
    @Override public List<Payment> getAllPayments() { return billingManager.getAllPayments(); }
    @Override public double getTotalCollectedRevenue() { return billingManager.getTotalCollectedRevenue(); }
    @Override public double getTotalPendingBalance() { return billingManager.getTotalPendingBalance(); }
    @Override
    public Invoice createInvoice(String pId, String apptId, List<InvoiceItem> items, double discount) {
        if (apptId != null && !apptId.trim().isEmpty()) {
            Appointment appt = appointmentManager.getAppointmentById(apptId.trim());
            if (!appt.getPatientId().equalsIgnoreCase(pId.trim())) {
                throw new IllegalArgumentException("Appointment " + appt.getId()
                        + " does not belong to patient " + pId + ".");
            }
            if (appt.getStatus() == backend.model.enums.AppointmentStatus.CANCELLED
                    || appt.getStatus() == backend.model.enums.AppointmentStatus.NO_SHOW) {
                throw new IllegalStateException("Cannot create an invoice for a " + appt.getStatus() + " appointment.");
            }
        }
        return billingManager.createInvoice(pId, apptId, items, discount);
    }
    @Override
    public List<backend.patterns.prototype.PaymentMethodPrototype> getPaymentMethodPrototypes() {
        return billingManager.getPaymentMethodPrototypes();
    }
    @Override
    public Payment recordPayment(String invId, double amount, String method) {
        return billingManager.recordPayment(invId, amount, method);
    }
    @Override
    public Payment recordPayment(String invId, double amount, String method, String referenceDetails) {
        return billingManager.recordPayment(invId, amount, method, referenceDetails);
    }
    @Override public void cancelInvoice(String invId) { billingManager.cancelInvoice(invId); }

    // Staff Management
    @Override public List<Administrator> getAllAdministrators() { return administratorManager.getAllAdministrators(); }
    @Override public String generateNextAdministratorId() { return administratorManager.generateNextId(); }
    @Override
    public void addAdministrator(Administrator admin) {
        if (admin != null) validateGlobalContactUniqueness(admin.getPhone(), admin.getEmail(), null);
        administratorManager.addAdministrator(admin);
    }
    @Override
    public void updateAdministrator(Administrator admin) {
        if (admin != null) validateGlobalContactUniqueness(admin.getPhone(), admin.getEmail(), admin.getId());
        administratorManager.updateAdministrator(admin);
    }
    @Override public void setAdministratorActive(String id, boolean active) { administratorManager.setActive(id, active); }

    @Override public List<Receptionist> getAllReceptionists() { return receptionistManager.getAllReceptionists(); }
    @Override public String generateNextReceptionistId() { return receptionistManager.generateNextId(); }
    @Override
    public void addReceptionist(Receptionist r) {
        if (r != null) validateGlobalContactUniqueness(r.getPhone(), r.getEmail(), null);
        receptionistManager.addReceptionist(r);
    }
    @Override
    public void updateReceptionist(Receptionist r) {
        if (r != null) validateGlobalContactUniqueness(r.getPhone(), r.getEmail(), r.getId());
        receptionistManager.updateReceptionist(r);
    }
    @Override public void setReceptionistActive(String id, boolean active) { receptionistManager.setActive(id, active); }

    @Override public List<Pharmacist> getAllPharmacists() { return pharmacistManager.getAllPharmacists(); }
    @Override public List<Pharmacist> getActivePharmacists() { return pharmacistManager.getActivePharmacists(); }
    @Override public String generateNextPharmacistId() { return pharmacistManager.generateNextId(); }
    @Override
    public void addPharmacist(Pharmacist ph) {
        if (ph != null) validateGlobalContactUniqueness(ph.getPhone(), ph.getEmail(), null);
        pharmacistManager.addPharmacist(ph);
    }
    @Override
    public void updatePharmacist(Pharmacist ph) {
        if (ph != null) validateGlobalContactUniqueness(ph.getPhone(), ph.getEmail(), ph.getId());
        pharmacistManager.updatePharmacist(ph);
    }
    @Override public void setPharmacistActive(String id, boolean active) { pharmacistManager.setActive(id, active); }

    @Override public List<Accountant> getAllAccountants() { return accountantManager.getAllAccountants(); }
    @Override public String generateNextAccountantId() { return accountantManager.generateNextId(); }
    @Override
    public void addAccountant(Accountant a) {
        if (a != null) validateGlobalContactUniqueness(a.getPhone(), a.getEmail(), null);
        accountantManager.addAccountant(a);
    }
    @Override
    public void updateAccountant(Accountant a) {
        if (a != null) validateGlobalContactUniqueness(a.getPhone(), a.getEmail(), a.getId());
        accountantManager.updateAccountant(a);
    }
    @Override public void setAccountantActive(String id, boolean active) { accountantManager.setActive(id, active); }
}
