package lab;

import io.jsonwebtoken.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;

@Configuration
class Security {
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        // The API uses explicit Bearer tokens only, without cookies.
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
    }
}

@RestController
@SecurityScheme(name="jwt", type=SecuritySchemeType.HTTP, scheme="bearer")
class Auth {
    record Credentials(String email, String password) {}
    record Person(long id, String name, String role) {
        boolean manager() { return role.equals("MANAGER"); }
    }
    private final SecretKey key = Jwts.SIG.HS256.key().build();
    private final JdbcTemplate db;

    Auth(JdbcTemplate db) { this.db = db; }

    @PostMapping("/api/login")
    Map<String,Object> login(@RequestBody Credentials input) {
        var rows = db.queryForList("select * from employees where active and email=?", input.email());
        if (rows.isEmpty() || input.password()==null ||
            !new BCryptPasswordEncoder().matches(input.password(), (String) rows.getFirst().get("password_hash"))) {
            throw unauthorized();
        }
        var row = rows.getFirst();
        String token = Jwts.builder().subject(row.get("id").toString())
            .expiration(new Date(System.currentTimeMillis()+3600000)).signWith(key).compact();
        return Map.of("token",token,"id",row.get("id"),"role",row.get("role"),"name",row.get("name"));
    }

    Person current(String header) {
        if (header == null || !header.startsWith("Bearer ")) throw unauthorized();
        try {
            String subject = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(header.substring(7)).getPayload().getSubject();
            return db.query("select * from employees where active and id=?",
                (r,i) -> new Person(r.getLong("id"),r.getString("name"),r.getString("role")),
                Long.valueOf(subject)).stream().findFirst().orElseThrow(this::unauthorized);
        } catch (JwtException | IllegalArgumentException e) {
            throw unauthorized();
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Войдите в систему повторно");
    }
}
