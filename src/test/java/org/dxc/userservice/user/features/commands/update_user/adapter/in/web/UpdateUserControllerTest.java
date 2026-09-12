package org.dxc.userservice.user.features.commands.update_user.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link UpdateUserController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path (full update)</li>
 *   <li>204 — partial update (only firstName provided, others null)</li>
 *   <li>400 — firstName exceeds max length (@Size)</li>
 *   <li>400 — birthday in the future (@Past)</li>
 *   <li>422 — domain VO rejects invalid phone format</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(UpdateUserController.class)
@DisplayName("PUT /api/v1/users/{id}")
class UpdateUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IUpdateUserHandler handler;

    private static final UUID USER_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("full update → 204")
        void should_return_204_on_full_update() throws Exception {
            doNothing().when(handler).handle(any());

            String body = """
                    {
                      "firstName": "Alice",
                      "lastName":  "Dupont",
                      "phone":     "+33612345678",
                      "birthday":  "1990-05-15"
                    }
                    """;

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isNoContent());

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("partial update (firstName only) → 204")
        void should_return_204_on_partial_update() throws Exception {
            doNothing().when(handler).handle(any());

            String body = """
                    { "firstName": "Alice" }
                    """;

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("email update → 204")
        void should_return_204_on_email_update() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"email\": \"new.address@dxc.com\" }"))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    @DisplayName("Email conflicts and validation")
    class Email {

        @Test
        @DisplayName("malformed email → 400")
        void malformed_email_400() throws Exception {
            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"email\": \"not-an-email\" }"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("handler throws DuplicateResourceException → 409")
        void email_taken_409() throws Exception {
            doThrow(new org.dxc.userservice.shared.application.exceptions.DuplicateResourceException(
                    "User", "taken@dxc.com"))
                    .when(handler).handle(any());

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"email\": \"taken@dxc.com\" }"))
                    .andExpect(status().isConflict());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — Bean Validation")
    class ValidationErrors {

        @Test
        @DisplayName("firstName exceeds 100 chars → 400")
        void should_return_400_when_first_name_too_long() throws Exception {
            String tooLong = "A".repeat(101);
            String body = String.format("""
                    { "firstName": "%s" }
                    """, tooLong);

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors[0]", containsString("firstName")));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("birthday in the future (@Past) → 400")
        void should_return_400_when_birthday_is_in_the_future() throws Exception {
            String futureDate = LocalDate.now().plusDays(1).toString();
            String body = String.format("""
                    { "birthday": "%s" }
                    """, futureDate);

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0]", containsString("birthday")));

            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Domain validation — 422 Unprocessable Entity
    // =========================================================================

    @Nested
    @DisplayName("422 Unprocessable Entity — domain VO violation")
    class DomainValidation {

        @Test
        @DisplayName("invalid phone format rejected by domain PhoneNumber VO → 422")
        void should_return_422_when_phone_fails_domain_validation() throws Exception {
            // "12345" passes @Size(max=20) but fails PhoneNumber.of() E.164 check
            String body = """
                    { "phone": "12345" }
                    """;

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422));

            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Not found — 404
    // =========================================================================

    @Nested
    @DisplayName("404 Not Found")
    class NotFound {

        @Test
        @DisplayName("handler throws ResourceNotFoundException → 404")
        void should_return_404_when_user_does_not_exist() throws Exception {
            doThrow(new ResourceNotFoundException("User", USER_ID))
                    .when(handler).handle(any());

            String body = """
                    { "firstName": "Alice" }
                    """;

            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message", containsString(USER_ID.toString())));
        }
    }

    // =========================================================================
    // Security — 401 / 403
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"firstName\": \"Alice\" }"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(put("/api/v1/users/{id}", USER_ID)
                            .with(nonAdminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"firstName\": \"Alice\" }"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
