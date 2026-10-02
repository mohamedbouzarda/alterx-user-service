package org.dxc.userservice.user.features.queries.get_current_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_current_user.application.dto.CurrentUserResponse;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.out.IGetCurrentUserReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GetCurrentUserHandler")
class GetCurrentUserHandlerTest {

    private static final String EXTERNAL_AUTH_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";

    private IGetCurrentUserReadModel readModel;
    private GetCurrentUserHandler    sut;

    @BeforeEach
    void setUp() {
        readModel = mock(IGetCurrentUserReadModel.class);
        sut = new GetCurrentUserHandler(readModel);
    }

    @Test
    @DisplayName("given a matching Keycloak subject when handled then returns the profile and token roles")
    void given_matching_subject_when_handled_then_returns_profile_and_token_roles() {
        UserSummaryResponse profile = new UserSummaryResponse(
                UUID.randomUUID(), "kc-alice", "Alice", "Durand", "alice@example.com",
                "+33612345678", UserStatus.ACTIVE, Instant.EPOCH, UUID.randomUUID(),
                "https://storage.example/alice.png", Set.of());
        when(readModel.findByExternalAuthId(EXTERNAL_AUTH_ID)).thenReturn(Optional.of(profile));

        CurrentUserResponse actual = sut.handle(new GetCurrentUserQuery(
                EXTERNAL_AUTH_ID,
                Set.of(UserRole.CHANGE_MANAGER, UserRole.CHANGE_LEAD)
        ));

        assertThat(actual.id()).isEqualTo(profile.id());
        assertThat(actual.email()).isEqualTo(profile.email());
        assertThat(actual.imageUrl()).isEqualTo(profile.imageUrl());
        assertThat(actual.roles()).containsExactly(UserRole.CHANGE_LEAD, UserRole.CHANGE_MANAGER);
    }

    @Test
    @DisplayName("given no matching Keycloak subject when handled then throws not found")
    void given_missing_subject_when_handled_then_throws_not_found() {
        when(readModel.findByExternalAuthId(EXTERNAL_AUTH_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.handle(new GetCurrentUserQuery(EXTERNAL_AUTH_ID, Set.of())))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
