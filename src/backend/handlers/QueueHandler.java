package backend.handlers;

import backend.model.Appointment;
import backend.model.QueueTicket;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.Priority;
import backend.model.enums.QueueStatus;
import backend.patterns.strategy.PriorityFirstStrategy;
import backend.patterns.strategy.QueueStrategy;
import backend.repository.Repository;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Coordinates queue ticket lifecycle, token generation, and ordering strategy. */
public class QueueHandler {
    private final Repository<QueueTicket> queueRepository;
    private final Repository<Appointment> appointmentRepository;
    private QueueStrategy strategy;

    private static final int MAX_NO_SHOW_ATTEMPTS = 2;

    public QueueHandler(Repository<QueueTicket> queueRepository,
                        Repository<Appointment> appointmentRepository) {
        this(queueRepository, appointmentRepository, new PriorityFirstStrategy());
    }

    public QueueHandler(Repository<QueueTicket> queueRepository,
                        Repository<Appointment> appointmentRepository,
                        QueueStrategy strategy) {
        if (queueRepository == null || appointmentRepository == null) {
            throw new IllegalArgumentException("Repositories cannot be null.");
        }
        this.queueRepository = queueRepository;
        this.appointmentRepository = appointmentRepository;
        this.strategy = (strategy == null) ? new PriorityFirstStrategy() : strategy;
    }

    public void setStrategy(QueueStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Queue strategy cannot be null.");
        }
        this.strategy = strategy;
    }

    public QueueStrategy getStrategy() {
        return strategy;
    }

    public QueueTicket addToQueue(String appointmentId, Priority priority) {
        if (appointmentId == null || appointmentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }
        if (priority == null) {
            throw new IllegalArgumentException("Priority cannot be null.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));

        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Appointment must be checked in before joining the queue.");
        }
        if (!appointment.getDate().equals(java.time.LocalDate.now())) {
            throw new IllegalStateException("Only today's checked-in appointments can join the live queue.");
        }

        for (QueueTicket ticket : queueRepository.findAll()) {
            if (ticket.getAppointmentId().equalsIgnoreCase(appointmentId.trim())) {
                throw new IllegalArgumentException("Appointment already has a queue ticket: " + ticket.getTokenNumber());
            }
        }

        String token = generateNextToken();
        QueueTicket ticket = new QueueTicket(
                token,
                appointment.getId(),
                appointment.getPatientId(),
                appointment.getDoctorId(),
                priority,
                LocalTime.now().withNano(0),
                QueueStatus.WAITING,
                0
        );

        queueRepository.save(ticket);
        return ticket;
    }

    private String generateNextToken() {
        int max = 0;
        for (QueueTicket t : queueRepository.findAll()) {
            String tok = t.getTokenNumber();
            if (tok.startsWith("A-")) {
                try {
                    max = Math.max(max, Integer.parseInt(tok.substring(2)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return String.format("A-%03d", max + 1);
    }

    public QueueTicket getTicketByToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("Token cannot be empty.");
        }
        return queueRepository.findById(token.trim())
                .orElseThrow(() -> new IllegalArgumentException("Queue ticket not found: " + token));
    }

    public QueueTicket findByAppointmentId(String appointmentId) {
        if (appointmentId == null || appointmentId.trim().isEmpty()) return null;
        for (QueueTicket t : queueRepository.findAll()) {
            if (t.getAppointmentId().equalsIgnoreCase(appointmentId.trim())) {
                return t;
            }
        }
        return null;
    }

    public List<QueueTicket> getAllTickets() {
        return queueRepository.findAll();
    }

    public List<QueueTicket> getWaitingQueue(String doctorId) {
        List<QueueTicket> result = new ArrayList<>();
        for (QueueTicket ticket : queueRepository.findAll()) {
            boolean matchDoctor = (doctorId == null || doctorId.trim().isEmpty())
                    || ticket.getDoctorId().equalsIgnoreCase(doctorId.trim());
            if (matchDoctor && ticket.getStatus() == QueueStatus.WAITING) {
                result.add(ticket);
            }
        }
        return strategy.sort(result);
    }

    public QueueTicket callNextPatient(String doctorId) {
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Please select a specific doctor room before calling the next patient.");
        }
        String doc = doctorId.trim();
        for (QueueTicket t : queueRepository.findAll()) {
            if (t.getDoctorId().equalsIgnoreCase(doc)) {
                if (t.getStatus() == QueueStatus.CALLED) {
                    throw new IllegalStateException("Doctor already has a called patient ("
                            + t.getTokenNumber() + "). Start their consultation or mark no response first.");
                }
                if (t.getStatus() == QueueStatus.IN_CONSULTATION) {
                    throw new IllegalStateException("Doctor is currently in consultation with "
                            + t.getTokenNumber() + ". Complete that visit first.");
                }
            }
        }
        List<QueueTicket> waiting = getWaitingQueue(doc);
        if (waiting.isEmpty()) {
            return null;
        }
        QueueTicket next = waiting.get(0);
        next.setStatus(QueueStatus.CALLED);
        queueRepository.update(next);
        return next;
    }

    public void startConsultation(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() != QueueStatus.CALLED) {
            throw new IllegalStateException("Patient must be called before consultation.");
        }
        for (QueueTicket t : queueRepository.findAll()) {
            if (!t.getTokenNumber().equalsIgnoreCase(ticket.getTokenNumber())
                    && t.getDoctorId().equalsIgnoreCase(ticket.getDoctorId())
                    && t.getStatus() == QueueStatus.IN_CONSULTATION) {
                throw new IllegalStateException("Doctor is already in consultation with "
                        + t.getTokenNumber() + ". Complete that visit first.");
            }
        }
        ticket.setStatus(QueueStatus.IN_CONSULTATION);
        queueRepository.update(ticket);
    }

    public void cancelQueueTicket(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() == QueueStatus.IN_CONSULTATION || ticket.getStatus() == QueueStatus.DONE) {
            throw new IllegalStateException("Cannot cancel a queue ticket that is " + ticket.getStatus() + ".");
        }
        ticket.setStatus(QueueStatus.CANCELLED);
        queueRepository.update(ticket);
    }

    public void completeQueueTicket(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() != QueueStatus.IN_CONSULTATION) {
            throw new IllegalStateException("Patient must be in consultation first.");
        }
        ticket.setStatus(QueueStatus.DONE);
        queueRepository.update(ticket);
    }

    public void handleNoResponse(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() != QueueStatus.CALLED) {
            throw new IllegalStateException("Only called patients can be marked as no response.");
        }
        int attempts = ticket.getNoShowAttempts() + 1;
        ticket.setNoShowAttempts(attempts);
        ticket.setStatus(QueueStatus.SKIPPED);
        queueRepository.update(ticket);

        if (attempts >= MAX_NO_SHOW_ATTEMPTS) {
            Appointment appointment = appointmentRepository
                    .findById(ticket.getAppointmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
            appointment.setStatus(AppointmentStatus.NO_SHOW);
            appointmentRepository.update(appointment);
        }
    }

    public void returnToWaitingQueue(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() != QueueStatus.SKIPPED) {
            throw new IllegalStateException("Only skipped patients can return to the queue.");
        }
        Appointment appt = appointmentRepository.findById(ticket.getAppointmentId()).orElse(null);
        if (appt == null || appt.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Only patients with CHECKED_IN appointments can return to the queue.");
        }
        if (ticket.getNoShowAttempts() >= MAX_NO_SHOW_ATTEMPTS) {
            throw new IllegalStateException("Patient exceeded maximum no-show attempts.");
        }
        ticket.setStatus(QueueStatus.WAITING);
        queueRepository.update(ticket);
    }

    public int getWaitingCount(String doctorId) {
        return getWaitingQueue(doctorId).size();
    }

    public int getPatientPosition(String token) {
        QueueTicket ticket = getTicketByToken(token);
        if (ticket.getStatus() != QueueStatus.WAITING) {
            return -1;
        }
        List<QueueTicket> waiting = getWaitingQueue(ticket.getDoctorId());
        for (int i = 0; i < waiting.size(); i++) {
            if (waiting.get(i).getTokenNumber().equalsIgnoreCase(token.trim())) {
                return i + 1;
            }
        }
        return -1;
    }

    public List<QueueTicket> getDoctorQueue(String doctorId) {
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID cannot be empty.");
        }
        List<QueueTicket> result = new ArrayList<>();
        for (QueueTicket ticket : queueRepository.findAll()) {
            if (ticket.getDoctorId().equalsIgnoreCase(doctorId.trim())
                    && ticket.getStatus() != QueueStatus.DONE
                    && ticket.getStatus() != QueueStatus.CANCELLED) {
                result.add(ticket);
            }
        }
        result.sort(Comparator.comparing(QueueTicket::getCheckInTime));
        return result;
    }
}
