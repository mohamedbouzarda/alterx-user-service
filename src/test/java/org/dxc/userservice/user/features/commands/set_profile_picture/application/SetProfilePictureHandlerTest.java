package org.dxc.userservice.user.features.commands.set_profile_picture.application;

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

@DisplayName("SetProfilePictureHandler")
class SetProfilePictureHandlerTest {

    private IUserRepository         userRepository;
    private IFileStorage            fileStorage;
    private SetProfilePictureHandler sut;

    private static final UUID   USER_ID       = UUID.randomUUID();
    private static final String OWNER_SUBJECT = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        userRepository = mock(IUserRepository.class);
        fileStorage    = mock(IFileStorage.class);
        sut = new SetProfilePictureHandler(userRepository, fileStorage);
    }

    private SetProfilePictureCommand command(String callerSubject) {
        return new SetProfilePictureCommand(USER_ID, callerSubject, "avatar.png", new byte[]{1, 2, 3});
    }

    private User reconstituteUser(String externalAuthId, String existingPicturePath) {
        return User.reconstitute(
                USER_ID,
                ExternalAuthId.of(externalAuthId),
                FirstName.of("Fatima"), LastName.of("Zahrae"), Email.of("fatima@dxc.com"),
                PhoneNumber.of("+212600000000"), Birthday.of(LocalDate.of(1995, 6, 15)),
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, existingPicturePath
        );
    }

    @Nested
    @DisplayName("When the caller is the owner")
    class WhenCallerIsOwner {

        @BeforeEach
        void stub() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, null)));
            when(fileStorage.upload(any(), any())).thenReturn("new-uuid/avatar.png");
        }

        @Test
        @DisplayName("should upload before saving and store the new path")
        void should_upload_then_save() {
            sut.handle(command(OWNER_SUBJECT));

            InOrder order = inOrder(fileStorage, userRepository);
            order.verify(fileStorage).upload(any(), any());
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            order.verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getProfilePicturePath()).isEqualTo("new-uuid/avatar.png");
        }

        @Test
        @DisplayName("should not delete anything when there was no previous picture")
        void should_not_delete_when_no_previous_picture() {
            sut.handle(command(OWNER_SUBJECT));

            verify(fileStorage, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("When the owner already has a picture")
    class WhenOwnerHasExistingPicture {

        private static final String OLD_PATH = "old-uuid/old.png";

        @BeforeEach
        void stub() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, OLD_PATH)));
            when(fileStorage.upload(any(), any())).thenReturn("new-uuid/avatar.png");
        }

        @Test
        @DisplayName("should delete the previous object only after the new one is saved")
        void should_delete_previous_after_save() {
            sut.handle(command(OWNER_SUBJECT));

            InOrder order = inOrder(userRepository, fileStorage);
            order.verify(userRepository).save(any(User.class));
            order.verify(fileStorage).delete(OLD_PATH);
        }
    }

    @Nested
    @DisplayName("When the caller is not the owner")
    class WhenCallerIsNotOwner {

        @BeforeEach
        void stub() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(OWNER_SUBJECT, null)));
        }

        @Test
        @DisplayName("should throw ForbiddenAccessException and never touch storage")
        void should_throw_forbidden() {
            assertThatThrownBy(() -> sut.handle(command("some-other-subject")))
                    .isInstanceOf(ForbiddenAccessException.class);

            verify(fileStorage, never()).upload(any(), any());
            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserNotFound {

        @Test
        @DisplayName("should throw ResourceNotFoundException")
        void should_throw_not_found() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sut.handle(command(OWNER_SUBJECT)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
