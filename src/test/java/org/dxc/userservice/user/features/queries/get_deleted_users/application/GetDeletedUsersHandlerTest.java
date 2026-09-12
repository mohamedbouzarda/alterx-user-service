package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GetDeletedUsersHandler")
class GetDeletedUsersHandlerTest {

    private IUserJpaRepository    jpaRepository;
    private GetDeletedUsersHandler sut;

    @BeforeEach
    void setUp() {
        jpaRepository = mock(IUserJpaRepository.class);
        sut = new GetDeletedUsersHandler(jpaRepository, mock(ProfilePictureUrlResolver.class));
    }

    private UserJpaEntity deletedEntity() {
        return UserJpaEntity.builder()
                .id(UUID.randomUUID())
                .externalAuthId(UUID.randomUUID().toString())
                .firstName("Fatima")
                .lastName("Zahrae")
                .email("fatima@dxc.com")
                .phone("+212600000000")
                .birthday(LocalDate.of(1995, 6, 15))
                .status(UserStatus.INACTIVE)
                .domainCreatedAt(Instant.now())
                .teamId(null)
                .deletedAt(Instant.now())
                .profilePicturePath(null)
                .build();
    }

    @Nested
    @DisplayName("When deleted users exist")
    class WhenDeletedUsersExist {

        @BeforeEach
        void stubFindAllDeleted() {
            when(jpaRepository.findAllDeleted()).thenReturn(List.of(deletedEntity()));
        }

        @Test
        @DisplayName("should return a non-empty list when deleted users exist")
        void should_return_non_empty_list() {
            List<DeletedUserResponse> result = sut.handle(new GetDeletedUsersQuery());

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("should map entity fields to DeletedUserResponse correctly")
        void should_map_entity_fields_correctly() {
            List<DeletedUserResponse> result = sut.handle(new GetDeletedUsersQuery());

            DeletedUserResponse dto = result.get(0);
            assertThat(dto.firstName()).isEqualTo("Fatima");
            assertThat(dto.email()).isEqualTo("fatima@dxc.com");
            assertThat(dto.status()).isEqualTo(UserStatus.INACTIVE);
            assertThat(dto.deletedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("When no deleted users exist")
    class WhenNoDeletedUsersExist {

        @BeforeEach
        void stubFindAllDeletedEmpty() {
            when(jpaRepository.findAllDeleted()).thenReturn(List.of());
        }

        @Test
        @DisplayName("should return an empty list")
        void should_return_empty_list() {
            List<DeletedUserResponse> result = sut.handle(new GetDeletedUsersQuery());

            assertThat(result).isEmpty();
        }
    }
}
