package org.dxc.userservice.user.features.queries.get_current_user.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_current_user.application.GetCurrentUserQuery;
import org.dxc.userservice.user.features.queries.get_current_user.application.dto.CurrentUserResponse;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.in.IGetCurrentUserHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GetCurrentUserController.class)
@DisplayName("GET /api/v1/users/me")
class GetCurrentUserControllerTest extends AbstractControllerTest {

    private static final String EXTERNAL_AUTH_ID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";

    @MockitoBean
    private IGetCurrentUserHandler handler;

    @Test
    @DisplayName("given an authenticated caller when requested then returns the caller profile and roles")
    void given_authenticated_caller_when_requested_then_returns_caller_profile_and_roles() throws Exception {
        CurrentUserResponse response = new CurrentUserResponse(
                UUID.randomUUID(), "Alice", "Durand", "alice@example.com",
                "+33612345678", UserStatus.ACTIVE, Instant.EPOCH, UUID.randomUUID(),
                List.of(UserRole.CHANGE_LEAD), "https://storage.example/alice.png");
        when(handler.handle(new GetCurrentUserQuery(EXTERNAL_AUTH_ID, Set.of(UserRole.CHANGE_LEAD))))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/users/me").with(authenticatedUserJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.id().toString()))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("CHANGE_LEAD"));

        verify(handler).handle(new GetCurrentUserQuery(EXTERNAL_AUTH_ID, Set.of(UserRole.CHANGE_LEAD)));
    }

    @Test
    @DisplayName("given no bearer token when requested then returns unauthorized")
    void given_no_bearer_token_when_requested_then_returns_unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(handler);
    }

    @Test
    @DisplayName("given no matching local user when requested then returns not found")
    void given_missing_local_user_when_requested_then_returns_not_found() throws Exception {
        when(handler.handle(new GetCurrentUserQuery(EXTERNAL_AUTH_ID, Set.of(UserRole.CHANGE_LEAD))))
                .thenThrow(new ResourceNotFoundException("User", EXTERNAL_AUTH_ID));

        mockMvc.perform(get("/api/v1/users/me").with(authenticatedUserJwt()))
                .andExpect(status().isNotFound());
    }

    private JwtRequestPostProcessor authenticatedUserJwt() {
        return jwt()
                .jwt(builder -> builder
                        .subject(EXTERNAL_AUTH_ID)
                        .claim("realm_access", Map.of("roles", List.of("CHANGE_LEAD"))))
                .authorities(new SimpleGrantedAuthority("ROLE_CHANGE_LEAD"));
    }
}
