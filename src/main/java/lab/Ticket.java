package lab;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

@Entity
@Table(name="tickets")
public class Ticket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    public String title, description, category;
    public String status = "NEW";
    public Long authorId, assigneeId;
    @Version public Long version;

    boolean visible(Auth.Person user) {
        return user.manager() || authorId.equals(user.id()) || Objects.equals(assigneeId,user.id());
    }
}

interface Tickets extends JpaRepository<Ticket,Long> {}
