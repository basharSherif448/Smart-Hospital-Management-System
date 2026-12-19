package backend.repository;

import backend.model.Appointment;
import backend.model.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CSV-backed repository for appointments (data/appointments.csv). */
public class AppointmentRepository implements Repository<Appointment> {
    private final List<Appointment> appointments;
    private final FileOperator<Appointment> fileOperator;

    public AppointmentRepository() {
        this("data/appointments.csv");
    }

    public AppointmentRepository(String filePath) {
        this.fileOperator = (filePath == null || filePath.trim().isEmpty())
                ? null
                : new FileOperator<>(filePath.trim());
        this.appointments = new ArrayList<>();
        if (this.fileOperator != null) {
            loadFromFile();
        }
    }

    private void loadFromFile() {
        String file = fileOperator.getFileName();
        appointments.clear();
        List<String> lines;
        try {
            lines = fileOperator.load();
        } catch (RuntimeException ex) {
            backend.util.CsvLoadReporter.report(file, 0, ex.getMessage());
            return;
        }
        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length != 9) {
                backend.util.CsvLoadReporter.report(file, lineNo, "Expected 9 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (findById(id).isPresent()) {
                    backend.util.CsvLoadReporter.report(file, lineNo, "Duplicate appointment ID '" + id + "'.", line);
                    continue;
                }
                Appointment appointment = new Appointment(
                        id,
                        p[1].trim(),
                        p[2].trim(),
                        p[3].trim(),
                        LocalDate.parse(p[4].trim()),
                        LocalTime.parse(p[5].trim()),
                        LocalTime.parse(p[6].trim()),
                        AppointmentStatus.valueOf(p[7].trim().toUpperCase()),
                        p[8].trim()
                );
                appointments.add(appointment);
            } catch (RuntimeException ex) {
                backend.util.CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
    }

    private void persist() {
        if (fileOperator != null) {
            fileOperator.saveAll(appointments);
        }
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
        try {
            persist();
        } catch (RuntimeException e) {
            appointments.remove(appointment);
            throw e;
        }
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
                Appointment previous = appointments.get(i);
                appointments.set(i, appointment);
                try {
                    persist();
                } catch (RuntimeException e) {
                    appointments.set(i, previous);
                    throw e;
                }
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
        Appointment removedItem = null;
        int index = -1;
        for (int i = 0; i < appointments.size(); i++) {
            if (appointments.get(i).getId().equalsIgnoreCase(id.trim())) {
                removedItem = appointments.remove(i);
                index = i;
                break;
            }
        }
        if (removedItem == null) {
            throw new IllegalArgumentException("Appointment not found.");
        }
        try {
            persist();
        } catch (RuntimeException e) {
            appointments.add(index, removedItem);
            throw e;
        }
    }
}
