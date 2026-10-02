package org.dxc.userservice.user.features.queries.get_deleted_users.adapter.in.web;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.DeletedUserResponse;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in.IGetDeletedUsersHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GetDeletedUsersController.class)
@DisplayName("GET /api/v1/users/deleted")
class GetDeletedUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetDeletedUsersHandler handler;

    private DeletedUserResponse deletedUser() {
        return new DeletedUserResponse(
                UUID.randomUUID(), "kc-fatima", "Fatima", "Zahrae",
                "fatima@dxc.com", "+212600000000",
                UserStatus.INACTIVE, Instant.now(), null, Instant.now(), null,
                Set.of(UserRole.INCIDENT_MANAGER));
    }

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("returns the list of deleted users")
        void should_return_200_with_deleted_users() throws Exception {
            when(handler.handle(any())).thenReturn(List.of(deletedUser()));

            mockMvc.perform(get("/api/v1/users/deleted")
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].firstName").value("Fatima"))
                    .andExpect(jsonPath("$[0].email").value("fatima@dxc.com"))
                    .andExpect(jsonPath("$[0].roles", org.hamcrest.Matchers.contains("INCIDENT_MANAGER")));
        }

        @Test
        @DisplayName("returns an empty list when there are no deleted users")
        void should_return_200_with_empty_list() throws Exception {
            when(handler.handle(any())).thenReturn(List.of());

            mockMvc.perform(get("/api/v1/users/deleted")
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(get("/api/v1/users/deleted"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(get("/api/v1/users/deleted")
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
