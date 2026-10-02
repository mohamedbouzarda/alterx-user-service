package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserRole;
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
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

        @Test
        @DisplayName("should never query for role assignments")
        void should_never_query_role_assignments() {
            sut.handle(new GetDeletedUsersQuery());

            verify(jpaRepository, never()).findRoleAssignmentsByUserIdsIncludingDeleted(anyList());
        }
    }

    // =========================================================================
    // Roles attached alongside deleted users
    // =========================================================================

    @Nested
    @DisplayName("When a deleted user had roles assigned")
    class WhenDeletedUserHadRoles {

        private final UserJpaEntity entity = deletedEntity();

        @BeforeEach
        void stub() {
            List<Object[]> rows = List.<Object[]>of(new Object[] { entity.getId(), UserRole.INCIDENT_MANAGER.name() });

            when(jpaRepository.findAllDeleted()).thenReturn(List.of(entity));
            when(jpaRepository.findRoleAssignmentsByUserIdsIncludingDeleted(List.of(entity.getId()))).thenReturn(rows);
        }

        @Test
        @DisplayName("should include the roles the user held before being deleted")
        void should_include_roles() {
            List<DeletedUserResponse> result = sut.handle(new GetDeletedUsersQuery());

            assertThat(result.get(0).roles()).containsExactly(UserRole.INCIDENT_MANAGER);
        }
    }
}
