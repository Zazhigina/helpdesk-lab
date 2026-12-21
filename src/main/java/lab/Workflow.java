package lab;

import java.util.Objects;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

class Workflow {
    static void apply(Ticket ticket, Auth.Person actor, String next) {
        boolean allowed = switch (ticket.status) {
            case "NEW", "ON_REVISION" -> next.equals("IN_PROGRESS");
            case "IN_PROGRESS" -> next.equals("RESOLVED");
            case "RESOLVED" -> next.equals("CLOSED") || next.equals("ON_REVISION");
            default -> false;
        };
        if (!allowed) throw new ResponseStatusException(CONFLICT,"Недопустимый переход");
        boolean canAct = ticket.status.equals("RESOLVED")
            ? actor.manager() || ticket.authorId.equals(actor.id())
            : Objects.equals(ticket.assigneeId,actor.id());
        if (!canAct) throw new ResponseStatusException(FORBIDDEN,"Недостаточно прав");
        ticket.status=next;
    }
}
