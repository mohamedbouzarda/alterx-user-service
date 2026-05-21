package org.dxc.userservice.shared.adapter.out.persistence.jpa.writes;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.mapper.IUserMapper;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Infrastructure adapter — write side of {@link IUserRepository}.
 *
 * <p>Used exclusively by command handlers. Query handlers use
 * feature-specific read adapters for lightweight projections.
 *
 * <p>{@code @Repository} enables Spring's exception translation —
 * JDBC/JPA exceptions are wrapped into {@code DataAccessException}
 * so domain code never sees vendor-specific exceptions.
 *
 * <p>{@code @Transactional} at class level applies to all write methods.
 * Read methods declare {@code readOnly = true} to signal the DB that
 * no dirty-checking is needed — improves performance.
 */
@Repository
@Transactional
public class UserWriteJpaRepositoryAdapter implements IUserRepository {

    private final IUserJpaRepository jpaRepository;
    private final IUserMapper userMapper;

    public UserWriteJpaRepositoryAdapter(IUserJpaRepository jpaRepository,
                                         IUserMapper userMapper) {
        this.jpaRepository = jpaRepository;
        this.userMapper = userMapper;
    }

    /**
     * Persists the User aggregate — handles both INSERT and UPDATE.
     * JPA's {@code save()} delegates to {@code persist()} for new entities
     * and {@code merge()} for existing ones, determined by the ID presence.
     */
    @Override
    public void save(User user) {
        jpaRepository.save(userMapper.toJpaEntity(user));
    }

    /**
     * Loads the full User aggregate by internal UUID.
     * Used by command handlers that need to mutate the aggregate state.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(userMapper::toDomain);
    }

    /**
     * Loads the full User aggregate by email address.
     * Used during CreateUser to enforce email uniqueness before calling the IdP.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(Email email) {
        return jpaRepository.findByEmail(email.value())
                .map(userMapper::toDomain);
    }

    /**
     * Loads the full User aggregate by IdP subject UUID.
     * Used when correlating inbound IdP events or external system calls.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByExternalAuthId(ExternalAuthId externalAuthId) {
        return jpaRepository.findByExternalAuthId(externalAuthId.value())
                .map(userMapper::toDomain);
    }

    /**
     * Fast existence check by email — avoids loading the full aggregate.
     * Used by CreateUserHandler before calling the IdP.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(Email email) {
        return jpaRepository.existsByEmail(email.value());
    }
}