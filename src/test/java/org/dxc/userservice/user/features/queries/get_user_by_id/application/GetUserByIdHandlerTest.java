package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GetUserByIdHandler")
class GetUserByIdHandlerTest {

    private IGetUserByIdReadModel readModel;
    private ITeamService          teamService;
    private GetUserByIdHandler    sut;

    private static final UUID USER_ID = UUID.randomUUID();

    private static final UserDetailResponse RESPONSE = new UserDetailResponse(
            USER_ID,
            UUID.randomUUID().toString(),
            "Fatima",
            "Zahrae",
            "fatima@dxc.com",
            "+212600000000",
            LocalDate.of(1995, 6, 15),
            UserStatus.ACTIVE,
            Set.of(),
            Instant.EPOCH,
            null,
            null
    );

    @BeforeEach
    void setUp() {
        readModel   = mock(IGetUserByIdReadModel.class);
        teamService = mock(ITeamService.class);
        sut = new GetUserByIdHandler(readModel, teamService);
    }

    @Nested
    @DisplayName("When the user exists")
    class WhenUserExists {

        @BeforeEach
        void stubFindById() {
            when(readModel.findById(USER_ID)).thenReturn(Optional.of(RESPONSE));
        }

        @Test
        @DisplayName("should return the UserDetailResponse from the read model")
        void should_return_response_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByIdQuery(USER_ID));

            assertThat(result).isEqualTo(RESPONSE);
        }

        @Test
        @DisplayName("should return a response with the correct user ID")
        void should_return_response_with_correct_id_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByIdQuery(USER_ID));

            assertThat(result.id()).isEqualTo(USER_ID);
        }
    }

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserIsNotFound {

        @BeforeEach
        void stubFindByIdEmpty() {
            when(readModel.findById(USER_ID)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when the user does not exist")
        void should_throw_resource_not_found_exception_when_user_does_not_exist() {
            assertThatThrownBy(() -> sut.handle(new GetUserByIdQuery(USER_ID)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
