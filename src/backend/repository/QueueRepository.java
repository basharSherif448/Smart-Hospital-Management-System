package backend.repository;

import backend.model.QueueTicket;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class QueueRepository implements Repository<QueueTicket> {

    private final List<QueueTicket> tickets;

    public QueueRepository() {
        tickets = new ArrayList<>();
    }

    @Override
    public void save(QueueTicket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("Queue ticket cannot be null.");
        }

        if (findById(ticket.getTokenNumber()).isPresent()) {
            throw new IllegalArgumentException("Token already exists.");
        }

        tickets.add(ticket);
    }

    @Override
    public Optional<QueueTicket> findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Token number cannot be empty.");
        }

        for (QueueTicket ticket : tickets) {
            if (ticket.getTokenNumber().equalsIgnoreCase(id.trim())) {
                return Optional.of(ticket);
            }
        }

        return Optional.empty();
    }

    @Override
    public List<QueueTicket> findAll() {
        return new ArrayList<>(tickets);
    }

    @Override
    public void update(QueueTicket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("Queue ticket cannot be null.");
        }

        for (int i = 0; i < tickets.size(); i++) {
            if (tickets.get(i).getTokenNumber()
                    .equalsIgnoreCase(ticket.getTokenNumber())) {

                tickets.set(i, ticket);
                return;
            }
        }

        throw new IllegalArgumentException("Queue ticket not found.");
    }

    @Override
    public void deleteById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Token number cannot be empty.");
        }

        boolean removed = tickets.removeIf(
                ticket -> ticket.getTokenNumber().equalsIgnoreCase(id.trim())
        );

        if (!removed) {
            throw new IllegalArgumentException("Queue ticket not found.");
        }
    }
}