package lab;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
@EnableScheduling
public class Helpdesk {
    public static void main(String[] args) {
        SpringApplication.run(Helpdesk.class, args);
    }

    @Bean
    ApplicationRunner demo(JdbcTemplate db) {
        return args -> {
            String hash = new BCryptPasswordEncoder().encode("demo1234");
            for (var person : new String[][] {
                {"Анна", "qa", "QA"}, {"Илья", "dev", "DEV"}, {"Лена", "dev2", "DEV"},
                {"Олег", "support", "SUPPORT"}, {"Мария", "lead", "MANAGER"}
            }) {
                db.update("""
                    insert into employees(name,email,role,password_hash) values (?,?,?,?)
                    on conflict(email) do nothing
                    """, person[0], person[1]+"@lab.test", person[2], hash);
            }
        };
    }
}
