package backend.managers;

import backend.handlers.AppointmentHandler;
import backend.model.*;
import backend.model.People.Patient;
import backend.model.People.Staff.Doctor;
import backend.model.enums.AppointmentStatus;
import backend.util.ValidationHelper;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentManager {

    private final AppointmentHandler handler;
    private final DoctorManager doctorManager;
    private final PatientManager patientManager;

    private final List<Appointment> appointments;

    public AppointmentManager(
            AppointmentHandler handler,
            DoctorManager doctorManager,
            PatientManager patientManager) {

        if (handler == null || doctorManager == null || patientManager == null) {
            throw new IllegalArgumentException("Managers and Handler cannot be null.");
        }

        this.handler = handler;
        this.doctorManager = doctorManager;
        this.patientManager = patientManager;

        this.appointments = handler.loadAppointments();
    }

    // Appointment Management

    public Appointment bookAppointment(
            String patientId,
            String doctorId,
            String departmentId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String notes) {

        validateId(patientId, "Patient ID");
        validateId(doctorId, "Doctor ID");
        validateId(departmentId, "Department ID");
        validateDate(date);

        validateTimeRange(startTime, endTime);

        String safeNotes = (notes == null) ? "" : notes;

        Patient patient = patientManager.findById(patientId);
        Doctor doctor = doctorManager.findById(doctorId);

        if (patient == null) {
            throw new IllegalArgumentException("Patient not found.");
        }

        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found.");
        }

        if (!patient.isActive()) {
            throw new IllegalArgumentException("Patient is not active.");
        }

        if (!doctor.isActive()) {
            throw new IllegalArgumentException("Doctor is not active.");
        }

        if (!doctor.getDepartment().getId().equalsIgnoreCase(departmentId.trim())) {
            throw new IllegalArgumentException("Doctor does not belong to this department.");
        }

        if (!isSlotAvailable(doctorId, date, startTime, endTime)) {
            throw new IllegalArgumentException("Selected appointment slot is unavailable.");
        }

        for (Appointment a : appointments) {
            if (a.getPatientId().equalsIgnoreCase(patientId)
                    && a.getDate().equals(date)
                    && occupiesSlot(a.getStatus())
                    && overlaps(startTime, endTime, a.getStartTime(), a.getEndTime())) {

                throw new IllegalArgumentException("Patient already has an appointment at this time.");
            }
        }

        String appointmentId = generateNextAppointmentId();

        Appointment appointment = new Appointment(
                appointmentId,
                patientId,
                doctorId,
                departmentId,
                date,
                startTime,
                endTime,
                AppointmentStatus.BOOKED,
                safeNotes
        );

        handler.saveAppointment(appointment);
        appointments.add(appointment);

        return appointment;
    }

    public String generateNextAppointmentId() {
        int max = 200;
        for (Appointment a : appointments) {
            String id = a.getId();
            if (id.startsWith("APT-")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return "APT-" + (max + 1);
    }

    public void syncFromRepository() {
        appointments.clear();
        appointments.addAll(handler.loadAppointments());
    }

    public Appointment getAppointmentById(String appointmentId) {

        validateId(appointmentId, "Appointment ID");

        for (Appointment a : appointments) {
            if (a.getId().equalsIgnoreCase(appointmentId.trim())) {
                return a;
            }
        }

        throw new IllegalArgumentException("Appointment not found.");
    }

    public List<Appointment> getAllAppointments() {
        return new ArrayList<>(appointments);
    }

    public List<Appointment> getPatientAppointments(String patientId) {

        validateId(patientId, "Patient ID");

        if (patientManager.findById(patientId) == null) {
            throw new IllegalArgumentException("Patient not found.");
        }

        List<Appointment> result = new ArrayList<>();

        for (Appointment a : appointments) {
            if (a.getPatientId().equalsIgnoreCase(patientId.trim())) {
                result.add(a);
            }
        }

        return result;
    }

    public List<Appointment> getDoctorAppointments(String doctorId) {

        validateId(doctorId, "Doctor ID");

        if (doctorManager.findById(doctorId) == null) {
            throw new IllegalArgumentException("Doctor not found.");
        }

        List<Appointment> result = new ArrayList<>();

        for (Appointment a : appointments) {
            if (a.getDoctorId().equalsIgnoreCase(doctorId.trim())) {
                result.add(a);
            }
        }

        return result;
    }

    // Rescheduling and Cancellation

    public void rescheduleAppointment(
            String appointmentId,
            LocalDate newDate,
            LocalTime newStartTime,
            LocalTime newEndTime) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only booked appointments can be rescheduled.");
        }

        Patient patient = patientManager.findById(appointment.getPatientId());
        if (patient == null || !patient.isActive()) {
            throw new IllegalStateException("Cannot reschedule an appointment for an inactive or missing patient.");
        }

        validateDate(newDate);
        validateTimeRange(newStartTime, newEndTime);

        if (!isSlotAvailable(
                appointment.getDoctorId(),
                newDate,
                newStartTime,
                newEndTime,
                appointmentId)) {

            throw new IllegalArgumentException("New appointment slot is unavailable.");
        }

        for (Appointment a : appointments) {

            if (a.getPatientId().equalsIgnoreCase(appointment.getPatientId())
                    && !a.getId().equalsIgnoreCase(appointmentId)
                    && a.getDate().equals(newDate)
                    && occupiesSlot(a.getStatus())
                    && overlaps(newStartTime, newEndTime,
                    a.getStartTime(), a.getEndTime())) {

                throw new IllegalArgumentException("Patient already has another appointment at this time.");
            }
        }

        appointment.setDate(newDate);
        appointment.setTimeRange(newStartTime, newEndTime);

        handler.updateAppointment(appointment);
    }

    public void cancelAppointment(String appointmentId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED
                && appointment.getStatus() != AppointmentStatus.CHECKED_IN) {

            throw new IllegalStateException("This appointment cannot be cancelled.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);

        handler.updateAppointment(appointment);
    }

    // Availability Management

    public List<LocalTime> getAvailableSlots(String doctorId, LocalDate date) {

        validateId(doctorId, "Doctor ID");
        validateDate(date);

        Doctor doctor = doctorManager.findById(doctorId);

        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Doctor not found or inactive.");
        }

        List<LocalTime> result = new ArrayList<>();

        if (!doctor.getWorkingDays().contains(date.getDayOfWeek())) {
            return result;
        }

        LocalTime slotStart = doctor.getStartTime();

        while (!slotStart.plusMinutes(doctor.getSlotDurationMinutes())
                .isAfter(doctor.getEndTime())) {

            LocalTime slotEnd = slotStart.plusMinutes(
                    doctor.getSlotDurationMinutes()
            );

            if (isSlotAvailable(doctorId, date, slotStart, slotEnd)) {
                result.add(slotStart);
            }

            slotStart = slotEnd;
        }

        return result;
    }

    public List<Appointment> getOccupiedSlots(String doctorId, LocalDate date) {

        validateId(doctorId, "Doctor ID");
        validateDate(date);

        if (doctorManager.findById(doctorId) == null) {
            throw new IllegalArgumentException("Doctor not found.");
        }

        List<Appointment> result = new ArrayList<>();

        for (Appointment a : appointments) {

            if (a.getDoctorId().equalsIgnoreCase(doctorId.trim())
                    && a.getDate().equals(date)
                    && occupiesSlot(a.getStatus())) {

                result.add(a);
            }
        }

        return result;
    }

    public boolean isSlotAvailable(
            String doctorId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime) {

        return isSlotAvailable(doctorId, date, startTime, endTime, null);
    }

    private boolean isSlotAvailable(
            String doctorId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String ignoredAppointmentId) {

        if (!ValidationHelper.isValidString(doctorId)
                || date == null
                || startTime == null
                || endTime == null
                || !endTime.isAfter(startTime)) {

            return false;
        }

        Doctor doctor = doctorManager.findById(doctorId);

        if (doctor == null || !doctor.isActive()) {
            return false;
        }

        if (date.isBefore(LocalDate.now())) {
            return false;
        }

        if (!doctor.getWorkingDays().contains(date.getDayOfWeek())) {
            return false;
        }

        if (startTime.isBefore(doctor.getStartTime())
                || endTime.isAfter(doctor.getEndTime())) {

            return false;
        }

        if (startTime.plusMinutes(doctor.getSlotDurationMinutes())
                .isBefore(endTime)) {

            return false;
        }

        if (!endTime.equals(startTime.plusMinutes(doctor.getSlotDurationMinutes()))) {
            return false;
        }

        if (date.equals(LocalDate.now()) && !startTime.isAfter(LocalTime.now())) {
            return false;
        }

        for (Appointment a : appointments) {

            if (a.getDoctorId().equalsIgnoreCase(doctorId.trim())
                    && a.getDate().equals(date)
                    && occupiesSlot(a.getStatus())) {

                if (ignoredAppointmentId != null
                        && a.getId().equalsIgnoreCase(ignoredAppointmentId)) {
                    continue;
                }

                if (overlaps(startTime, endTime,
                        a.getStartTime(), a.getEndTime())) {

                    return false;
                }
            }
        }

        return true;
    }

    // Appointment Status Management

    public void checkInAppointment(String appointmentId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only booked appointments can be checked in.");
        }

        if (!appointment.getDate().equals(LocalDate.now())) {
            throw new IllegalStateException("Patient can only check in on the appointment date.");
        }

        appointment.setStatus(AppointmentStatus.CHECKED_IN);

        handler.updateAppointment(appointment);
    }

    public void startAppointment(String appointmentId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Appointment must be checked in first.");
        }

        appointment.setStatus(AppointmentStatus.IN_PROGRESS);

        handler.updateAppointment(appointment);
    }

    public void completeAppointment(String appointmentId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Appointment must be in progress first.");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);

        handler.updateAppointment(appointment);
    }

    public void markNoShow(String appointmentId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only booked appointments can be marked as no-show.");
        }

        LocalDate today = LocalDate.now();

        if (appointment.getDate().isAfter(today)) {
            throw new IllegalStateException("Cannot mark a future appointment as no-show.");
        }

        if (appointment.getDate().equals(today)
                && LocalTime.now().isBefore(appointment.getEndTime())) {

            throw new IllegalStateException("Appointment has not finished yet.");
        }

        appointment.setStatus(AppointmentStatus.NO_SHOW);

        handler.updateAppointment(appointment);
    }

    // Helper

    private boolean occupiesSlot(AppointmentStatus status) {

        return status != AppointmentStatus.CANCELLED
                && status != AppointmentStatus.NO_SHOW;
    }

    private boolean overlaps(
            LocalTime start1,
            LocalTime end1,
            LocalTime start2,
            LocalTime end2) {

        return start1.isBefore(end2) && end1.isAfter(start2);
    }

    private void validateId(String id, String fieldName) {

        if (!ValidationHelper.isValidString(id)) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
    }

    private void validateDate(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException("Appointment date cannot be null.");
        }

        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past.");
        }
    }

    private void validateTimeRange(LocalTime startTime, LocalTime endTime) {

        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Appointment times cannot be null.");
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
    }
}