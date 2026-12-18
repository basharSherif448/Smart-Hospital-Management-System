package backend.managers;

import backend.handlers.QueueHandler;
import backend.model.QueueTicket;
import backend.model.enums.Priority;

import java.util.List;

public class QueueManager {

    private final QueueHandler handler;

    public QueueManager(QueueHandler handler) {

        if (handler == null) {
            throw new IllegalArgumentException("QueueHandler cannot be null.");
        }

        this.handler = handler;
    }

    public QueueTicket addToQueue(String appointmentId, Priority priority) {
        return handler.addToQueue(appointmentId, priority);
    }

    public QueueTicket getTicketByToken(String token) {
        return handler.getTicketByToken(token);
    }

    public List<QueueTicket> getAllTickets() {
        return handler.getAllTickets();
    }

    public List<QueueTicket> getWaitingQueue(String doctorId) {
        return handler.getWaitingQueue(doctorId);
    }

    public QueueTicket callNextPatient(String doctorId) {
        return handler.callNextPatient(doctorId);
    }

    public void startConsultation(String token) {
        handler.startConsultation(token);
    }

    public void completeQueueTicket(String token) {
        handler.completeQueueTicket(token);
    }

    public void handleNoResponse(String token) {
        handler.handleNoResponse(token);
    }

    public void returnToWaitingQueue(String token) {
        handler.returnToWaitingQueue(token);
    }

    public int getWaitingCount(String doctorId) {
        return handler.getWaitingCount(doctorId);
    }

    public int getPatientPosition(String token) {
        return handler.getPatientPosition(token);
    }

    public List<QueueTicket> getDoctorQueue(String doctorId) {
        return handler.getDoctorQueue(doctorId);
    }
}