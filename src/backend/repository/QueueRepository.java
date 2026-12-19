package backend.repository;

import backend.model.QueueTicket;
import backend.model.enums.Priority;
import backend.model.enums.QueueStatus;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CSV-backed repository for patient queue tickets (data/queue.csv). */
public class QueueRepository implements Repository<QueueTicket> {
    private final List<QueueTicket> tickets;
    private final FileOperator<QueueTicket> fileOperator;

    public QueueRepository() {
        this("data/queue.csv");
    }

    public QueueRepository(String filePath) {
        this.fileOperator = (filePath == null || filePath.trim().isEmpty())
                ? null
                : new FileOperator<>(filePath.trim());
        this.tickets = new ArrayList<>();
        if (this.fileOperator != null) {
            loadFromFile();
        }
    }

    private void loadFromFile() {
        String file = fileOperator.getFileName();
        tickets.clear();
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
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("token,")) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length != 8) {
                backend.util.CsvLoadReporter.report(file, lineNo, "Expected 8 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String token = p[0].trim();
                if (findById(token).isPresent()) {
                    backend.util.CsvLoadReporter.report(file, lineNo, "Duplicate queue token '" + token + "'.", line);
                    continue;
                }
                QueueTicket ticket = new QueueTicket(
                        token,
                        p[1].trim(),
                        p[2].trim(),
                        p[3].trim(),
                        Priority.valueOf(p[4].trim().toUpperCase()),
                        LocalTime.parse(p[5].trim()),
                        QueueStatus.valueOf(p[6].trim().toUpperCase()),
                        Integer.parseInt(p[7].trim())
                );
                tickets.add(ticket);
            } catch (RuntimeException ex) {
                backend.util.CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
    }

    private void persist() {
        if (fileOperator != null) {
            fileOperator.saveAll(tickets);
        }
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
        try {
            persist();
        } catch (RuntimeException e) {
            tickets.remove(ticket);
            throw e;
        }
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
            if (tickets.get(i).getTokenNumber().equalsIgnoreCase(ticket.getTokenNumber())) {
                QueueTicket previous = tickets.get(i);
                tickets.set(i, ticket);
                try {
                    persist();
                } catch (RuntimeException e) {
                    tickets.set(i, previous);
                    throw e;
                }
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
        QueueTicket removedItem = null;
        int index = -1;
        for (int i = 0; i < tickets.size(); i++) {
            if (tickets.get(i).getTokenNumber().equalsIgnoreCase(id.trim())) {
                removedItem = tickets.remove(i);
                index = i;
                break;
            }
        }
        if (removedItem == null) {
            throw new IllegalArgumentException("Queue ticket not found.");
        }
        try {
            persist();
        } catch (RuntimeException e) {
            tickets.add(index, removedItem);
            throw e;
        }
    }
}
