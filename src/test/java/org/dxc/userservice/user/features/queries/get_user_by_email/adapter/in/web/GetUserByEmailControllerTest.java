package org.dxc.userservice.user.features.queries.get_user_by_email.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link GetUserByEmailController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — user found, full profile returned</li>
 *   <li>400 — {@code email} param fails {@code @Email} constraint
 *             ({@code @Validated} + {@code ConstraintViolationException} → 400)</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(GetUserByEmailController.class)
@DisplayName("GET /api/v1/users/by-email")
class GetUserByEmailControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUserByEmailHandler handler;

    private static final String VALID_EMAIL = "alice.durand@example.com";

    private UserDetailResponse sampleResponse() {
        return new UserDetailResponse(
                UUID.randomUUID(),
                "kc-ext-id",
                "Alice",
                "Durand",
                VALID_EMAIL,
                "+33612345678",
                LocalDate.of(1990, 5, 15),
                UserStatus.ACTIVE,
                Set.of(UserRole.CHANGE_LEAD),
                Instant.parse("2024-03-01T08:00:00Z"),
                null,
                null
        );
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("returns full user profile for valid email")
        void should_return_200_with_user_detail() throws Exception {
            when(handler.handle(any())).thenReturn(sampleResponse());

            mockMvc.perform(get("/api/v1/users/by-email")
                            .with(adminJwt())
                            .param("email", VALID_EMAIL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value(VALID_EMAIL))
                    .andExpect(jsonPath("$.firstName").value("Alice"));

            verify(handler).handle(any());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — @Email constraint on @RequestParam")
    class ValidationErrors {

        @Test
        @DisplayName("malformed email param → 400 (ConstraintViolationException)")
        void should_return_400_when_email_param_is_invalid() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-email")
                            .with(adminJwt())
                            .param("email", "not-an-email"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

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
            when(handler.handle(any()))
                    .thenThrow(new ResourceNotFoundException(
                            "User with email=[ " + VALID_EMAIL + " ] was not found."));

            mockMvc.perform(get("/api/v1/users/by-email")
                            .with(adminJwt())
                            .param("email", VALID_EMAIL))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message", containsString(VALID_EMAIL)));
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
            mockMvc.perform(get("/api/v1/users/by-email")
                            .param("email", VALID_EMAIL))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-email")
                            .with(nonAdminJwt())
                            .param("email", VALID_EMAIL))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
