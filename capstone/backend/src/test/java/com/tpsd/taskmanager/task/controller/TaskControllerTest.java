package com.tpsd.taskmanager.task.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tpsd.taskmanager.common.error.BadRequestException;
import com.tpsd.taskmanager.common.error.ResourceNotFoundException;
import com.tpsd.taskmanager.security.JwtService;
import com.tpsd.taskmanager.security.UserPrincipal;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.support.WebSecurityTestConfig;
import com.tpsd.taskmanager.task.dto.TaskRequest;
import com.tpsd.taskmanager.task.dto.TaskResponse;
import com.tpsd.taskmanager.task.dto.TaskSummaryResponse;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import com.tpsd.taskmanager.task.service.TaskService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer tests: real security (JWT filter, entry point, access rules) and real error handling,
 * with the service mocked.
 */
@WebMvcTest(TaskController.class)
@Import(WebSecurityTestConfig.class)
class TaskControllerTest {

    private static final long ALICE_ID = 1L;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private TaskService taskService;

    private String bearer;

    @BeforeEach
    void setUp() {
        bearer = "Bearer " + jwtService.generateToken(UserPrincipal.fromToken(ALICE_ID, "alice"));
    }

    private static TaskResponse sampleTask(long id) {
        return new TaskResponse(id, "Write tests", null, TaskStatus.TODO, LocalDate.of(2026, 3, 9), true,
                TestClocks.NOW, TestClocks.NOW);
    }

    @Nested
    class Security {

        @Test
        @DisplayName("NFR-1: no token gives 401 in the spec's error shape")
        void noTokenIs401() throws Exception {
            mvc.perform(get("/api/tasks"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("Unauthorized"))
                    .andExpect(jsonPath("$.message").value("Authentication required"))
                    .andExpect(jsonPath("$.path").value("/api/tasks"))
                    .andExpect(jsonPath("$.timestamp").exists())
                    .andExpect(jsonPath("$.fieldErrors").doesNotExist());
            verifyNoInteractions(taskService);
        }

        @Test
        @DisplayName("NFR-1: an invalid token gives 401")
        void invalidTokenIs401() throws Exception {
            mvc.perform(get("/api/tasks").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid or expired token"));
            verifyNoInteractions(taskService);
        }

        @Test
        @DisplayName("NFR-1: a non-Bearer Authorization header gives 401")
        void basicAuthHeaderIs401() throws Exception {
            mvc.perform(get("/api/tasks/summary").header(HttpHeaders.AUTHORIZATION, "Basic YWxpY2U6cGFzcw=="))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("A valid token authenticates the request and passes my user id to the service")
        void validTokenIsAccepted() throws Exception {
            when(taskService.list(ALICE_ID, null, null)).thenReturn(List.of());

            mvc.perform(get("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("FR-6: another user's task id gives 404, not 403")
        void otherUsersTaskIs404() throws Exception {
            when(taskService.get(ALICE_ID, 99L)).thenThrow(new ResourceNotFoundException("Task 99 not found"));

            mvc.perform(get("/api/tasks/99").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.error").value("Not Found"))
                    .andExpect(jsonPath("$.message").value("Task 99 not found"))
                    .andExpect(jsonPath("$.path").value("/api/tasks/99"));
        }

        @Test
        @DisplayName("NFR-1: CORS pre-flight from the configured origin is allowed")
        void corsPreflightFromAllowedOrigin() throws Exception {
            mvc.perform(options("/api/tasks")
                            .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
        }

        @Test
        @DisplayName("NFR-1: CORS pre-flight from an unknown origin is rejected")
        void corsPreflightFromUnknownOrigin() throws Exception {
            mvc.perform(options("/api/tasks")
                            .header(HttpHeaders.ORIGIN, "https://evil.example")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    class Endpoints {

        @Test
        @DisplayName("US-4: status and sort query parameters are passed through")
        void listWithFilterAndSort() throws Exception {
            when(taskService.list(ALICE_ID, TaskStatus.TODO, "dueDate,asc")).thenReturn(List.of(sampleTask(5L)));

            mvc.perform(get("/api/tasks").param("status", "TODO").param("sort", "dueDate,asc")
                            .header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(5))
                    .andExpect(jsonPath("$[0].title").value("Write tests"))
                    .andExpect(jsonPath("$[0].description").isEmpty())
                    .andExpect(jsonPath("$[0].status").value("TODO"))
                    .andExpect(jsonPath("$[0].dueDate").value("2026-03-09"))
                    .andExpect(jsonPath("$[0].overdue").value(true))
                    .andExpect(jsonPath("$[0].createdAt").value("2026-03-10T12:00:00Z"))
                    .andExpect(jsonPath("$[0].updatedAt").value("2026-03-10T12:00:00Z"));
        }

        @Test
        void unknownStatusIs400() throws Exception {
            mvc.perform(get("/api/tasks").param("status", "LATER").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Invalid value 'LATER' for parameter 'status'"));
        }

        @Test
        void invalidSortIs400() throws Exception {
            when(taskService.list(eq(ALICE_ID), isNull(), eq("title,asc")))
                    .thenThrow(new BadRequestException("Invalid sort 'title,asc'"));

            mvc.perform(get("/api/tasks").param("sort", "title,asc").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("US-3: create returns 201 with a Location header")
        void createReturns201WithLocation() throws Exception {
            when(taskService.create(eq(ALICE_ID), any(TaskRequest.class))).thenReturn(sampleTask(7L));

            mvc.perform(post("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Write tests","dueDate":"2026-03-09"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(header().string(HttpHeaders.LOCATION, "/api/tasks/7"))
                    .andExpect(jsonPath("$.id").value(7));
        }

        @Test
        @DisplayName("US-3: a missing title gives 400 with fieldErrors.title")
        void missingTitleIs400() throws Exception {
            mvc.perform(post("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"description\":\"no title\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"))
                    .andExpect(jsonPath("$.message").value("Validation failed"))
                    .andExpect(jsonPath("$.fieldErrors.title").exists());
            verifyNoInteractions(taskService);
        }

        @Test
        @DisplayName("FR-3: a title over 120 characters gives 400")
        void tooLongTitleIs400() throws Exception {
            String longTitle = "x".repeat(121);
            mvc.perform(post("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"" + longTitle + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.title").exists());
        }

        @Test
        void malformedJsonIs400() throws Exception {
            mvc.perform(post("/api/tasks").header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
        }

        @Test
        @DisplayName("US-5: PUT returns 200 with the updated task")
        void updateReturns200() throws Exception {
            when(taskService.update(eq(ALICE_ID), eq(7L), any(TaskRequest.class))).thenReturn(sampleTask(7L));

            mvc.perform(put("/api/tasks/7").header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"Write tests\",\"status\":\"IN_PROGRESS\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(7));
            verify(taskService).update(ALICE_ID, 7L,
                    new TaskRequest("Write tests", null, TaskStatus.IN_PROGRESS, null));
        }

        @Test
        @DisplayName("US-5: DELETE returns 204")
        void deleteReturns204() throws Exception {
            mvc.perform(delete("/api/tasks/7").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isNoContent());
            verify(taskService).delete(ALICE_ID, 7L);
        }

        @Test
        @DisplayName("US-5: deleting another user's task gives 404")
        void deleteOtherUsersTaskIs404() throws Exception {
            doThrow(new ResourceNotFoundException("Task 8 not found")).when(taskService).delete(ALICE_ID, 8L);

            mvc.perform(delete("/api/tasks/8").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("US-6: summary returns counts")
        void summary() throws Exception {
            when(taskService.summary(ALICE_ID)).thenReturn(new TaskSummaryResponse(3, 1, 2, 1));

            mvc.perform(get("/api/tasks/summary").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.todo").value(3))
                    .andExpect(jsonPath("$.inProgress").value(1))
                    .andExpect(jsonPath("$.done").value(2))
                    .andExpect(jsonPath("$.overdue").value(1));
        }

        @Test
        void unexpectedErrorIs500WithoutDetails() throws Exception {
            when(taskService.summary(ALICE_ID)).thenThrow(new IllegalStateException("db password is hunter2"));

            mvc.perform(get("/api/tasks/summary").header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
        }
    }
}
