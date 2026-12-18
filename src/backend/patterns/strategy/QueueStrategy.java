package backend.patterns.strategy;

import backend.model.QueueTicket;
import java.util.List;

/** Strategy interface defining how waiting queue tickets are ordered for calling next. */
public interface QueueStrategy {
    String getName();
    List<QueueTicket> sort(List<QueueTicket> waitingTickets);
}
