package backend.patterns.strategy;

import backend.model.QueueTicket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders waiting patients strictly by arrival order (first-in, first-out). */
public class FifoStrategy implements QueueStrategy {
    @Override
    public String getName() {
        return "FIFO (Arrival Order)";
    }

    @Override
    public List<QueueTicket> sort(List<QueueTicket> waitingTickets) {
        List<QueueTicket> sorted = new ArrayList<>(waitingTickets);
        sorted.sort(Comparator.comparing(QueueTicket::getCheckInTime)
                .thenComparing(QueueTicket::getTokenNumber));
        return sorted;
    }
}
