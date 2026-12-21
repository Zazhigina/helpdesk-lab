package lab;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api")
@SecurityRequirement(name="jwt")
@Transactional
class TicketApi {
    static final Map<String,String> ROLES = Map.of(
        "BUG","DEV", "QUESTION","SUPPORT", "TEST","QA", "APPROVAL","MANAGER");
    private final Tickets tickets;
    private final JdbcTemplate db;
    private final Auth auth;
    private final HttpServletRequest request;

    TicketApi(Tickets tickets, JdbcTemplate db, Auth auth, HttpServletRequest request) {
        this.tickets=tickets;
        this.db=db;
        this.auth=auth;
        this.request=request;
    }

    private Auth.Person user() { return auth.current(request.getHeader("Authorization")); }

    private Ticket accessible(long id, Auth.Person user) {
        return tickets.findById(id).filter(t -> t.visible(user))
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Обращение недоступно"));
    }

    @GetMapping("/tickets")
    List<Ticket> list() {
        var actor = user();
        return tickets.findAll().stream().filter(t -> t.visible(actor))
            .sorted(Comparator.comparing((Ticket t) -> t.id).reversed()).toList();
    }

    @GetMapping("/employees")
    List<Map<String,Object>> directory() {
        user();
        return db.queryForList("select id,name,role from employees where active order by id");
    }

    @GetMapping("/tickets/{id}")
    Map<String,Object> detail(@PathVariable long id) {
        Ticket ticket = accessible(id,user());
        var events = db.queryForList("""
            select e.kind,e.body,e.created_at,p.name from events e join employees p on e.actor_id=p.id
            where ticket_id=? order by e.id
            """,id);
        return Map.of("ticket",ticket,"events",events);
    }

    record Draft(@NotBlank @Size(max=120) String title, @NotBlank @Size(max=3000) String description,
                 @NotBlank String category) {}

    @PostMapping("/tickets")
    @ResponseStatus(CREATED)
    Ticket create(@Valid @RequestBody Draft draft) {
        var actor = user();
        String role = ROLES.get(draft.category());
        if (role==null) throw new ResponseStatusException(BAD_REQUEST,"Неизвестная категория");
        Ticket ticket = new Ticket();
        ticket.title=draft.title().strip();
        ticket.description=draft.description().strip();
        ticket.authorId=actor.id();
        ticket.category=draft.category();
        ticket.assigneeId=db.queryForList("""
            select p.id from employees p left join tickets t on t.assignee_id=p.id
              and t.status in ('NEW','IN_PROGRESS','ON_REVISION')
            where p.active and p.role=? group by p.id order by count(t.id),p.id limit 1
            """, Long.class,role).stream().findFirst().orElse(null);
        tickets.save(ticket);
        event(ticket,actor,"NEW","",false);
        return ticket;
    }

    record Action(@NotBlank String action, @Size(max=2000) String text, Long employeeId) {}

    @PostMapping("/tickets/{id}/actions")
    Ticket change(@PathVariable long id,@Valid @RequestBody Action command) {
        var actor=user();
        var ticket=accessible(id,actor);
        if (ticket.status.equals("CLOSED")) throw new ResponseStatusException(CONFLICT,"Тикет закрыт");
        String text=Objects.toString(command.text(),"").strip();
        String action=command.action();
        if ((action.equals("COMMENT") || action.equals("ON_REVISION")) && text.isBlank())
            throw new ResponseStatusException(BAD_REQUEST,"Введите комментарий или причину возврата");
        if (action.equals("ASSIGN")) {
            if (!actor.manager()) throw new ResponseStatusException(FORBIDDEN);
            var names=db.queryForList("select name from employees where active and id=? and role=?",
                String.class, command.employeeId(),ROLES.get(ticket.category));
            if (names.isEmpty()) throw new ResponseStatusException(CONFLICT,"Проверьте роль и активность сотрудника");
            ticket.assigneeId=command.employeeId();
            text=names.getFirst();
        } else if (!action.equals("COMMENT")) {
            Workflow.apply(ticket,actor,action);
        }
        event(ticket,actor,action,text,action.equals("COMMENT") || action.equals("ON_REVISION"));
        return ticket;
    }

    private void event(Ticket ticket, Auth.Person actor, String kind, String text, boolean notify) {
        Long eventId=db.queryForObject("""
            insert into events(ticket_id,actor_id,kind,body) values (?,?,?,?) returning id
            """,Long.class,ticket.id,actor.id(),kind,text);
        if (notify) db.update("""
            insert into outbox(event_id,recipient)
            select ?,email from employees where id in (?,?) and id<>?
            """,eventId,ticket.authorId,ticket.assigneeId,actor.id());
    }
}
