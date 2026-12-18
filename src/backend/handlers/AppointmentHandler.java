package backend.handlers;

import backend.model.Appointment;
import backend.repository.Repository;

import java.util.ArrayList;
import java.util.List;

public class AppointmentHandler {

    private final Repository<Appointment> appointmentRepository;

    public AppointmentHandler(Repository<Appointment> appointmentRepository) {
        if (appointmentRepository == null) {
            throw new IllegalArgumentException("Appointment repository cannot be null.");
        }

        this.appointmentRepository = appointmentRepository;
    }

    public List<Appointment> loadAppointments() {
        List<Appointment> appointments = appointmentRepository.findAll();

        if (appointments == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(appointments);
    }

    public void saveAppointment(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null.");
        }

        appointmentRepository.save(appointment);
    }

    public void updateAppointment(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null.");
        }

        appointmentRepository.update(appointment);
    }
}