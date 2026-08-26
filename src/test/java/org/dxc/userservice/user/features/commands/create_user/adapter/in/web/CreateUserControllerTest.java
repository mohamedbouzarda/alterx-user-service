package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * MockMvc slice tests for {@link CreateUserController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>201 — happy path, Location header points to the new resource</li>
 *   <li>400 — Bean Validation failures on every required field</li>
 *   <li>400 — birthday in the future (@Past)</li>
 *   <li>422 — domain VO rejects a syntactically invalid email</li>
 *   <li>409 — handler throws {@link DuplicateResourceException}</li>
 *   <li>401 — request carries no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(CreateUserController.class)
@DisplayName("POST /api/v1/users")
class CreateUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private ICreateUserHandler handler;

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static final UUID CREATED_ID =
            UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    /** A fully valid request body — all assertions start from this baseline. */
    private CreateUserRequest validRequest() {
        return new CreateUserRequest(
                "Alice",
                "Durand",
                "alice.durand@example.com",
                "+33612345678",
                LocalDate.of(1990, 5, 15),
                null
        );
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    // =========================================================================
    // Happy path
    // =========================================================================

    @Nested
    @DisplayName("201 Created")
    class Created {

        @Test
        @DisplayName("returns 201, a Location header, and the userId as a UUID string in the body")
        void should_return_201_with_location_header_and_user_id_in_body() throws Exception {
            when(handler.handle(any())).thenReturn(CREATED_ID);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(validRequest())))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location",
                            containsString("/api/v1/users/" + CREATED_ID)))
                    .andExpect(jsonPath("$.userId").value(CREATED_ID.toString()));

            verify(handler).handle(any());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — Bean Validation")
    class ValidationErrors {

        @Test
        @DisplayName("firstName blank → 400 with field error")
        void should_return_400_when_first_name_is_blank() throws Exception {
            var body = new CreateUserRequest(
                    "",
                    "Durand",
                    "alice@example.com",
                    "+33612345678",
                    LocalDate.of(1990, 5, 15), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors", hasItem(containsString("firstName"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("lastName blank → 400 with field error")
        void should_return_400_when_last_name_is_blank() throws Exception {
            var body = new CreateUserRequest(
                    "Alice",
                    "  ",
                    "alice@example.com",
                    "+33612345678",
                    LocalDate.of(1990, 5, 15), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasItem(containsString("lastName"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("email blank → 400 with field error")
        void should_return_400_when_email_is_blank() throws Exception {
            var body = new CreateUserRequest(
                    "Alice",
                    "Durand",
                    "",
                    "+33612345678",
                    LocalDate.of(1990, 5, 15), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasItem(containsString("email"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("phone blank → 400 with field error")
        void should_return_400_when_phone_is_blank() throws Exception {
            var body = new CreateUserRequest(
                    "Alice",
                    "Durand",
                    "alice@example.com",
                    "",
                    LocalDate.of(1990, 5, 15), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasItem(containsString("phone"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("birthday null → 400 with field error")
        void should_return_400_when_birthday_is_null() throws Exception {
            // Manually craft JSON — record constructor would NPE otherwise
            String body = """
                    {
                      "firstName": "Alice",
                      "lastName":  "Durand",
                      "email":     "alice@example.com",
                      "phone":     "+33612345678",
                      "birthday":  null
                    }
                    """;

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasItem(containsString("birthday"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("birthday in the future (@Past) → 400 with field error")
        void should_return_400_when_birthday_is_in_the_future() throws Exception {
            var body = new CreateUserRequest(
                    "Alice",
                    "Durand",
                    "alice@example.com",
                    "+33612345678",
                    LocalDate.now().plusDays(1), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasItem(containsString("birthday"))));

            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Domain validation — 422 Unprocessable Entity
    // =========================================================================

    @Nested
    @DisplayName("422 Unprocessable Entity — domain VO violation")
    class DomainValidation {

        /**
         * "not-an-email" passes Bean Validation (@NotBlank + @Size) but fails
         * Email.of() RFC-5322 pattern check → InvalidValueObjectException → 422.
         * This validates that domain VO exceptions thrown in the controller
         * are properly mapped by GlobalExceptionHandler.
         */
        @Test
        @DisplayName("invalid email format rejected by domain Email VO → 422")
        void should_return_422_when_email_fails_domain_validation() throws Exception {
            var body = new CreateUserRequest(
                    "Alice",
                    "Durand",
                    "not-an-email",       // passes @NotBlank/@Size, fails Email.of()
                    "+33612345678",
                    LocalDate.of(1990, 5, 15), null);

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(body)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message").value("Email format is invalid."));

            // handler.handle() is never reached — VO construction throws first
            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Business rule violation — 409 Conflict
    // =========================================================================

    @Nested
    @DisplayName("409 Conflict — duplicate email")
    class DuplicateEmail {

        @Test
        @DisplayName("handler throws DuplicateResourceException → 409")
        void should_return_409_when_email_already_exists() throws Exception {
            when(handler.handle(any()))
                    .thenThrow(new DuplicateResourceException(
                            "User", "alice.durand@example.com"));

            mockMvc.perform(post("/api/v1/users")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(validRequest())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message", containsString("already exists")));
        }
    }

    // =========================================================================
    // Security — 401 Unauthorized / 403 Forbidden
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401 Unauthorized")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(validRequest())))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("authenticated but non-ADMIN role → 403 Forbidden")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(post("/api/v1/users")
                            .with(nonAdminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(validRequest())))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
