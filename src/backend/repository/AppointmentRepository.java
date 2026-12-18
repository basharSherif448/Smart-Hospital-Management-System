package backend.repository;

import backend.model.Appointment;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AppointmentRepository implements Repository<Appointment> {

    private final List<Appointment> appointments;

    public AppointmentRepository() {
        this.appointments = new ArrayList<>();
    }

    @Override
    public void save(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null.");
        }

        if (findById(appointment.getId()).isPresent()) {
            throw new IllegalArgumentException("Appointment already exists.");
        }

        appointments.add(appointment);
    }

    @Override
    public Optional<Appointment> findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }

        for (Appointment appointment : appointments) {
            if (appointment.getId().equalsIgnoreCase(id.trim())) {
                return Optional.of(appointment);
            }
        }

        return Optional.empty();
    }

    @Override
    public List<Appointment> findAll() {
        return new ArrayList<>(appointments);
    }

    @Override
    public void update(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null.");
        }

        for (int i = 0; i < appointments.size(); i++) {
            if (appointments.get(i).getId().equalsIgnoreCase(appointment.getId())) {
                appointments.set(i, appointment);
                return;
            }
        }

        throw new IllegalArgumentException("Appointment not found.");
    }

    @Override
    public void deleteById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }

        boolean removed = appointments.removeIf(
                appointment -> appointment.getId().equalsIgnoreCase(id.trim())
        );

        if (!removed) {
            throw new IllegalArgumentException("Appointment not found.");
        }
    }
}