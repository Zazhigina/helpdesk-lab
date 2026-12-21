package lab;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowTest {
    private final Auth.Person author = new Auth.Person(1,"Анна","QA");
    private final Auth.Person developer = new Auth.Person(2,"Илья","DEV");

    private Ticket bug() {
        Ticket ticket = new Ticket();
        ticket.authorId = author.id();
        ticket.assigneeId = developer.id();
        return ticket;
    }

    @Test
    void revisionPreservesDeveloper() {
        var ticket = bug();
        Workflow.apply(ticket,developer,"IN_PROGRESS");
        Workflow.apply(ticket,developer,"RESOLVED");
        Workflow.apply(ticket,author,"ON_REVISION");
        assertEquals(developer.id(),ticket.assigneeId);
        Workflow.apply(ticket,developer,"IN_PROGRESS");
        Workflow.apply(ticket,developer,"RESOLVED");
        Workflow.apply(ticket,author,"CLOSED");
        assertEquals("CLOSED",ticket.status);
    }

    @Test
    void authorCannotStartOrSkipWork() {
        var ticket=bug();
        assertThrows(ResponseStatusException.class,()->Workflow.apply(ticket,author,"IN_PROGRESS"));
        assertThrows(ResponseStatusException.class,()->Workflow.apply(ticket,author,"CLOSED"));
        assertEquals("NEW",ticket.status);
    }
}
