package org.dxc.userservice.user.adapter.out.persistance.jpa.mapper;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.mapstruct.*;

/**
 * MapStruct mapper — converts between the {@link User} domain aggregate
 * and the {@link UserJpaEntity} JPA entity.
 *
 * <p>This is the ONLY class allowed to cross the domain ↔ infrastructure boundary
 * for the User aggregate. No other class may directly construct a {@link UserJpaEntity}
 * from a {@link User} or vice versa.
 *
 * <h3>Why BaseJpaEntity fields are not declared here</h3>
 * <p>Lombok {@code @Builder} does not include inherited fields from {@code BaseJpaEntity}
 * in the generated builder. Those fields ({@code createdAt}, {@code updatedAt},
 * {@code createdBy}, {@code updatedBy}) are populated automatically by Spring Data JPA
 * Auditing — they must never be set manually via the mapper.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    // =========================================================================
    // Domain → JPA  (write adapter — save)
    // =========================================================================

    @Mapping(target = "id", source = "id")
    @Mapping(target = "externalAuthId", source = "externalAuthId", qualifiedByName = "externalAuthIdToString")
    @Mapping(target = "firstName", source = "firstName", qualifiedByName = "firstNameToString")
    @Mapping(target = "lastName", source = "lastName", qualifiedByName = "lastNameToString")
    @Mapping(target = "email", source = "email", qualifiedByName = "emailToString")
    @Mapping(target = "phone", source = "phone", qualifiedByName = "phoneToString")
    @Mapping(target = "birthday", source = "birthday", qualifiedByName = "birthdayToLocalDate")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "roles", source = "roles")
    @Mapping(target = "domainCreatedAt", source = "createdAt")
    @Mapping(target = "teamId", source = "teamId", qualifiedByName = "teamIdToUuid")
    @Mapping(target = "deletedAt", source = "deletedAt")
    @Mapping(target = "profilePicturePath", source = "profilePicturePath")
    UserJpaEntity toJpaEntity(User user);

    // =========================================================================
    // JPA → Domain  (read adapter — load)
    // =========================================================================

    /**
     * Reconstitutes a {@link User} aggregate from a {@link UserJpaEntity}.
     * Delegates to {@code User.reconstitute(...)} — never uses reflection
     * or bypasses the aggregate's factory method.
     * No domain events are raised during reconstitution.
     */
    default User toDomain(UserJpaEntity entity) {
        return User.reconstitute(
                entity.getId(),
                ExternalAuthId.of(entity.getExternalAuthId()),
                FirstName.of(entity.getFirstName()),
                LastName.of(entity.getLastName()),
                Email.of(entity.getEmail()),
                PhoneNumber.of(entity.getPhone()),
                Birthday.of(entity.getBirthday()),
                entity.getStatus(),
                entity.getRoles(),
                entity.getDomainCreatedAt(),
                entity.getTeamId() != null ? TeamId.of(entity.getTeamId()) : null,
                entity.getDeletedAt(),
                entity.getProfilePicturePath()
        );
    }

    // =========================================================================
    // Value Object unwrappers — Domain → String / primitive
    // =========================================================================

    @Named("externalAuthIdToString")
    default String externalAuthIdToString(ExternalAuthId id) {
        return id != null ? id.value() : null;
    }

    @Named("firstNameToString")
    default String firstNameToString(FirstName firstName) {
        return firstName != null ? firstName.value() : null;
    }

    @Named("lastNameToString")
    default String lastNameToString(LastName lastName) {
        return lastName != null ? lastName.value() : null;
    }

    @Named("emailToString")
    default String emailToString(Email email) {
        return email != null ? email.value() : null;
    }

    @Named("phoneToString")
    default String phoneToString(PhoneNumber phone) {
        return phone != null ? phone.value() : null;
    }

    @Named("birthdayToLocalDate")
    default java.time.LocalDate birthdayToLocalDate(Birthday birthday) {
        return birthday != null ? birthday.value() : null;
    }

    @Named("teamIdToUuid")
    default java.util.UUID teamIdToUuid(TeamId teamId) {
        return teamId != null ? teamId.value() : null;
    }
}