package com.tpsd.taskmanager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpsd.taskmanager.support.PostgresTestcontainersConfig;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end through the whole stack (filter chain, controllers, services, JPA, Flyway, PostgreSQL).
 * Requires Docker. Skip with {@code -DexcludedGroups=docker}.
 */
@Tag("docker")
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfig.class)
class TaskApiIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** Registers a fresh user and returns the "Bearer ..." header value. */
    private String registerAndGetBearer() throws Exception {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", username, "password", "correct-horse")))
                .andExpect(status().isCreated());

        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", username, "password", "correct-horse")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.username").value(username))
                .andReturn();
        return "Bearer " + read(login).get("token").asText();
    }

    private long createTask(String bearer, String body) throws Exception {
        MvcResult result = mvc.perform(post("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long id = read(result).get("id").asLong();
        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo("/api/tasks/" + id);
        return id;
    }

    @Test
    @DisplayName("US-1..US-6: register, log in, create, list, update, summarize and delete")
    void fullTaskLifecycle() throws Exception {
        String bearer = registerAndGetBearer();
        LocalDate today = LocalDate.now(java.time.ZoneOffset.UTC);

        long overdue = createTask(bearer,
                "{\"title\":\"Pay invoice\",\"dueDate\":\"" + today.minusDays(2) + "\"}");
        long soon = createTask(bearer,
                "{\"title\":\"Book flights\",\"dueDate\":\"" + today.plusDays(3) + "\"}");
        createTask(bearer, "{\"title\":\"Someday\",\"status\":\"IN_PROGRESS\"}");

        mvc.perform(get("/api/tasks").param("status", "TODO").param("sort", "dueDate,asc")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(overdue))
                .andExpect(jsonPath("$[0].overdue").value(true))
                .andExpect(jsonPath("$[0].status").value("TODO"))
                .andExpect(jsonPath("$[1].id").value(soon))
                .andExpect(jsonPath("$[1].overdue").value(false));

        mvc.perform(get("/api/tasks/summary").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todo").value(2))
                .andExpect(jsonPath("$.inProgress").value(1))
                .andExpect(jsonPath("$.done").value(0))
                .andExpect(jsonPath("$.overdue").value(1));

        mvc.perform(put("/api/tasks/" + overdue).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Pay invoice\",\"status\":\"DONE\",\"dueDate\":\""
                                + today.minusDays(2) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.overdue").value(false));

        mvc.perform(delete("/api/tasks/" + soon).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/tasks/" + soon).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FR-6 / US-5: another user's task is 404 for GET, PUT and DELETE, and is left untouched")
    void cannotAccessAnotherUsersTask() throws Exception {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        long alicesTask = createTask(alice, "{\"title\":\"Alice's secret\"}");

        mvc.perform(get("/api/tasks/" + alicesTask).header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(put("/api/tasks/" + alicesTask).header(HttpHeaders.AUTHORIZATION, bob)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"hacked\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/tasks/" + alicesTask).header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/tasks").header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/api/tasks/" + alicesTask).header(HttpHeaders.AUTHORIZATION, alice))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alice's secret"));
    }

    @Test
    @DisplayName("US-1 / US-2: duplicate username is 409 and wrong password is 401")
    void authErrors() throws Exception {
        String body = json("username", "dup-user", "password", "correct-horse");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", "dup-user", "password", "wrong-horse")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", "nobody-here", "password", "whatever1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("NFR-4: /actuator/health is public and UP")
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("NFR-1: task endpoints require a token")
    void tasksRequireAuthentication() throws Exception {
        mvc.perform(get("/api/tasks/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE));
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(String k1, String v1, String k2, String v2) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of(k1, v1, k2, v2));
    }
}
