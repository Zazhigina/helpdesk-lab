package lab;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class Delivery {
    private final JdbcTemplate db;
    private final MailSender mail;

    Delivery(JdbcTemplate db, MailSender mail) {
        this.db=db;
        this.mail=mail;
    }

    @Scheduled(fixedDelay=5000)
    void pending() {
        var batch=db.queryForList("""
            select o.id,o.recipient,e.kind,e.ticket_id,e.body from outbox o
            join events e on o.event_id=e.id where sent_at is null order by attempts,o.id limit 20
            """);
        for (var row : batch) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(row.get("recipient").toString());
            message.setFrom("helpdesk@lab.test");
            String subject = "Тикет №"+row.get("ticket_id")+
                ("COMMENT".equals(row.get("kind")) ? " — комментарий" : " — на доработку");
            message.setSubject(subject);
            message.setText(subject+"\n"+row.get("body"));
            try {
                mail.send(message);
                db.update("update outbox set sent_at=now() where id=?",row.get("id"));
            } catch (MailException e) {
                db.update("update outbox set attempts=attempts+1 where id=?",row.get("id"));
            }
        }
    }
}
