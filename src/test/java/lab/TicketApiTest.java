package lab;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketApiTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper mapper;

    private String login(String name) throws Exception {
        var result=api.perform(post("/api/login").contentType("application/json")
            .content("""
                {"email":"%s@lab.test","password":"demo1234"}
                """.formatted(name))).andExpect(status().isOk()).andReturn();
        return "Bearer "+mapper.readTree(result.getResponse().getContentAsByteArray()).get("token").asText();
    }

    @Test
    void onlyParticipantsAndManagerCanRead() throws Exception {
        api.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        String qa=login("qa");
        var created=api.perform(post("/api/tickets").header("Authorization",qa)
            .contentType("application/json").content("""
                {"title":"Export","description":"Missing row","category":"BUG"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.assigneeId").isNumber()).andReturn();
        long id=mapper.readTree(created.getResponse().getContentAsByteArray()).get("id").asLong();
        api.perform(get("/api/tickets/"+id).header("Authorization",login("support")))
            .andExpect(status().isNotFound());
        api.perform(get("/api/tickets/"+id).header("Authorization",login("lead")))
            .andExpect(status().isOk());
    }
}
