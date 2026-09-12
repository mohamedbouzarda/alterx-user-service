package org.dxc.userservice.user.features.commands.remove_profile_picture.application;

import org.dxc.userservice.shared.application.exceptions.ForbiddenAccessException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IFileStorage;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("RemoveProfilePictureHandler")
class RemoveProfilePictureHandlerTest {

    private IUserRepository            userRepository;
    private IFileStorage               fileStorage;
    private RemoveProfilePictureHandler sut;

    private static final UUID   USER_ID       = UUID.randomUUID();
    private static final String OWNER_SUBJECT = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        userRepository = mock(IUserRepository.class);
        fileStorage    = mock(IFileStorage.class);
        sut = new RemoveProfilePictureHandler(userRepository, fileStorage);
    }

    private RemoveProfilePictureCommand command(String callerSubject) {
        return new RemoveProfilePictureCommand(USER_ID, callerSubject);
    }

    private User reconstituteUser(String externalAuthId, String picturePath) {
        return User.reconstitute(
                USER_ID,
                ExternalAuthId.of(externalAuthId),
                FirstName.of("Fatima"), LastName.of("Zahrae"), Email.of("fatima@dxc.com"),
                PhoneNumber.of("+212600000000"), Birthday.of(LocalDate.of(1995, 6, 15)),
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, picturePath
        );
    }

    @Nested
    @DisplayName("When the owner has a picture")
    class WhenOwnerHasPicture {

        private static final String PATH = "some-uuid/avatar.png";

        @BeforeEach
        void stub() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, PATH)));
        }

        @Test
        @DisplayName("should clear the path and save before deleting from storage")
        void should_save_before_delete() {
            sut.handle(command(OWNER_SUBJECT));

            InOrder order = inOrder(userRepository, fileStorage);
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            order.verify(userRepository).save(captor.capture());
            order.verify(fileStorage).delete(PATH);
            assertThat(captor.getValue().getProfilePicturePath()).isNull();
        }
    }

    @Nested
    @DisplayName("When the owner has no picture")
    class WhenOwnerHasNoPicture {

        @Test
        @DisplayName("should be a no-op")
        void should_be_noop() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, null)));

            sut.handle(command(OWNER_SUBJECT));

            verify(userRepository, never()).save(any());
            verify(fileStorage, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("Authorization")
    class Authorization {

        @Test
        @DisplayName("non-owner → ForbiddenAccessException")
        void non_owner_forbidden() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, "p")));

            assertThatThrownBy(() -> sut.handle(command("other-subject")))
                    .isInstanceOf(ForbiddenAccessException.class);

            verify(fileStorage, never()).delete(any());
        }

        @Test
        @DisplayName("missing user → ResourceNotFoundException")
        void missing_user_not_found() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sut.handle(command(OWNER_SUBJECT)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
