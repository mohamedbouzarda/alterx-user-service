package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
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
 * MockMvc slice tests for {@link GetUserByIdController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — user found, full {@link UserDetailResponse} body serialized</li>
 *   <li>200 — accessible to an authenticated non-ADMIN caller (no role restriction)</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>401 — no Bearer token</li>
 * </ul>
 */
@WebMvcTest(GetUserByIdController.class)
@DisplayName("GET /api/v1/users/{authId}")
class GetUserByIdControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUserByIdHandler handler;

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static final UUID   USER_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final String AUTH_ID = "kc-external-id";

    private UserDetailResponse sampleResponse() {
        return new UserDetailResponse(
                USER_ID,
                AUTH_ID,
                "Alice",
                "Durand",
                "alice.durand@example.com",
                "+33612345678",
                LocalDate.of(1990, 5, 15),
                UserStatus.ACTIVE,
                Set.of(UserRole.ADMIN),
                Instant.parse("2024-01-10T09:00:00Z"),
                null,
                "https://storage.example/alice.png"
        );
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("returns the full user profile as JSON")
        void should_return_200_with_user_detail() throws Exception {
            when(handler.handle(any())).thenReturn(sampleResponse());

            mockMvc.perform(get("/api/v1/users/{authId}", AUTH_ID)
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(USER_ID.toString()))
                    .andExpect(jsonPath("$.firstName").value("Alice"))
                    .andExpect(jsonPath("$.lastName").value("Durand"))
                    .andExpect(jsonPath("$.email").value("alice.durand@example.com"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.roles[0]").value("ADMIN"));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("accessible to an authenticated non-ADMIN caller")
        void should_return_200_for_non_admin_caller() throws Exception {
            when(handler.handle(any())).thenReturn(sampleResponse());

            mockMvc.perform(get("/api/v1/users/{authId}", AUTH_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isOk());
        }
    }

    // =========================================================================
    // Not found — 404
    // =========================================================================

    @Nested
    @DisplayName("404 Not Found")
    class NotFound {

        @Test
        @DisplayName("handler throws ResourceNotFoundException → 404 with message")
        void should_return_404_when_user_does_not_exist() throws Exception {
            when(handler.handle(any()))
                    .thenThrow(new ResourceNotFoundException("User", AUTH_ID));

            mockMvc.perform(get("/api/v1/users/{authId}", AUTH_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message",
                            containsString(AUTH_ID)));
        }
    }

    // =========================================================================
    // Security — 401
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401 Unauthorized")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(get("/api/v1/users/{authId}", AUTH_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }
    }
}
