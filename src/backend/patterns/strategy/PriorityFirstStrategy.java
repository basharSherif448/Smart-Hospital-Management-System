package backend.patterns.strategy;

import backend.model.QueueTicket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders waiting patients by urgency (URGENT -> HIGH -> NORMAL), then check-in time. */
public class PriorityFirstStrategy implements QueueStrategy {
    @Override
    public String getName() {
        return "Priority First";
    }

    @Override
    public List<QueueTicket> sort(List<QueueTicket> waitingTickets) {
        List<QueueTicket> sorted = new ArrayList<>(waitingTickets);
        sorted.sort(Comparator.comparing(QueueTicket::getPriority)
                .thenComparing(QueueTicket::getCheckInTime)
                .thenComparing(QueueTicket::getTokenNumber));
        return sorted;
    }
}
