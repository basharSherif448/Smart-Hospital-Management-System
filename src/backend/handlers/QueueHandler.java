package backend.handlers;

import backend.model.*;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.Priority;
import backend.model.enums.QueueStatus;
import backend.repository.Repository;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class QueueHandler {

    private final Repository<QueueTicket> queueRepository;
    private final Repository<Appointment> appointmentRepository;

    private static final int MAX_NO_SHOW_ATTEMPTS = 2;

    public QueueHandler(
            Repository<QueueTicket> queueRepository,
            Repository<Appointment> appointmentRepository) {

        if (queueRepository == null || appointmentRepository == null) {
            throw new IllegalArgumentException("Repositories cannot be null.");
        }

        this.queueRepository = queueRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public QueueTicket addToQueue(String appointmentId, Priority priority) {

        if (appointmentId == null || appointmentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }

        if (priority == null) {
            throw new IllegalArgumentException("Priority cannot be null.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Appointment not found."));

        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException(
                    "Appointment must be checked in before joining the queue.");
        }

        for (QueueTicket ticket : queueRepository.findAll()) {
            if (ticket.getAppointmentId().equalsIgnoreCase(appointmentId)) {
                throw new IllegalArgumentException(
                        "Appointment already has a queue ticket.");
            }
        }

        String token = "Q-" +
                UUID.randomUUID().toString().substring(0, 8);

        QueueTicket ticket = new QueueTicket(
                token,
                appointment.getId(),
                appointment.getPatientId(),
                appointment.getDoctorId(),
                priority,
                LocalTime.now(),
                QueueStatus.WAITING,
                0
        );

        queueRepository.save(ticket);

        return ticket;
    }

    public QueueTicket getTicketByToken(String token) {

        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("Token cannot be empty.");
        }

        return queueRepository.findById(token)
                .orElseThrow(() ->
                        new IllegalArgumentException("Queue ticket not found."));
    }

    public List<QueueTicket> getAllTickets() {
        return queueRepository.findAll();
    }

    public List<QueueTicket> getWaitingQueue(String doctorId) {

        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID cannot be empty.");
        }

        List<QueueTicket> result = new ArrayList<>();

        for (QueueTicket ticket : queueRepository.findAll()) {

            if (ticket.getDoctorId().equalsIgnoreCase(doctorId.trim())
                    && ticket.getStatus() == QueueStatus.WAITING) {

                result.add(ticket);
            }
        }

        result.sort(
                Comparator.comparing(QueueTicket::getPriority)
                        .thenComparing(QueueTicket::getCheckInTime)
        );

        return result;
    }

    public QueueTicket callNextPatient(String doctorId) {

        List<QueueTicket> waiting = getWaitingQueue(doctorId);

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
            throw new IllegalStateException(
                    "Patient must be called before consultation.");
        }

        ticket.setStatus(QueueStatus.IN_CONSULTATION);

        queueRepository.update(ticket);
    }

    public void completeQueueTicket(String token) {

        QueueTicket ticket = getTicketByToken(token);

        if (ticket.getStatus() != QueueStatus.IN_CONSULTATION) {
            throw new IllegalStateException(
                    "Patient must be in consultation first.");
        }

        ticket.setStatus(QueueStatus.DONE);

        queueRepository.update(ticket);
    }

    public void handleNoResponse(String token) {

        QueueTicket ticket = getTicketByToken(token);

        if (ticket.getStatus() != QueueStatus.CALLED) {
            throw new IllegalStateException(
                    "Only called patients can be marked as no response.");
        }

        int attempts = ticket.getNoShowAttempts() + 1;

        ticket.setNoShowAttempts(attempts);
        ticket.setStatus(QueueStatus.SKIPPED);

        queueRepository.update(ticket);

        if (attempts >= MAX_NO_SHOW_ATTEMPTS) {

            Appointment appointment = appointmentRepository
                    .findById(ticket.getAppointmentId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Appointment not found."));

            appointment.setStatus(AppointmentStatus.NO_SHOW);

            appointmentRepository.update(appointment);
        }
    }

    public void returnToWaitingQueue(String token) {

        QueueTicket ticket = getTicketByToken(token);

        if (ticket.getStatus() != QueueStatus.SKIPPED) {
            throw new IllegalStateException(
                    "Only skipped patients can return to the queue.");
        }

        if (ticket.getNoShowAttempts() >= MAX_NO_SHOW_ATTEMPTS) {
            throw new IllegalStateException(
                    "Patient exceeded maximum no-show attempts.");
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

        List<QueueTicket> waiting =
                getWaitingQueue(ticket.getDoctorId());

        for (int i = 0; i < waiting.size(); i++) {

            if (waiting.get(i).getTokenNumber()
                    .equalsIgnoreCase(token)) {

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
                    && ticket.getStatus() != QueueStatus.DONE) {

                result.add(ticket);
            }
        }

        result.sort(
                Comparator.comparing(QueueTicket::getCheckInTime)
        );

        return result;
    }
}