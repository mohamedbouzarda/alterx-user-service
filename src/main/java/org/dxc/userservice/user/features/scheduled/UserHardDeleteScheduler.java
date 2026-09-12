package org.dxc.userservice.user.features.scheduled;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.dxc.userservice.shared.application.ports.out.IFileStorage;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Nightly purge of users that have been soft-deleted longer than the
 * configured retention period.
 * <p>
 * In a scaled deployment, every pod runs the scheduled job. The
 * {@link SchedulerLock} annotation prevents multiple pods from purging the
 * same candidates in the same cycle. {@code lockAtMostFor} is the
 * crash-safety timeout; {@code lockAtLeastFor} is the minimum hold time.
 * <p>
 * For each candidate, the corresponding Keycloak identity is deleted before
 * the row is purged from the database — a candidate whose Keycloak deletion
 * fails is skipped for this cycle (logged, retried on the next run) so one
 * IdP failure doesn't block the rest of the batch. The stored profile picture
 * is a best-effort cleanup afterward — the object is orphaned once the row is
 * gone, but a storage failure must not block the purge.
 */
@Component
public class UserHardDeleteScheduler {

    private static final Logger log = LoggerFactory.getLogger(UserHardDeleteScheduler.class);

    private final IUserJpaRepository jpaRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IFileStorage fileStorage;

    @Value("${app.soft-delete.retention-days:30}")
    private int retentionDays;

    public UserHardDeleteScheduler(IUserJpaRepository jpaRepository,
                                    IIdentityProviderPort identityProviderPort,
                                    IFileStorage fileStorage) {
        this.jpaRepository = jpaRepository;
        this.identityProviderPort = identityProviderPort;
        this.fileStorage = fileStorage;
    }

    @Scheduled(cron = "0 0 2 * * *")
    @SchedulerLock(name = "UserHardDeletePurge",
            lockAtMostFor = "PT10M",
            lockAtLeastFor = "PT30S")
    @Transactional
    public void purgeExpiredDeletedUsers() {
        log.info("Running hard delete purge — removing users deleted more than {} days ago", retentionDays);

        List<IUserPurgeCandidateProjection> candidates = jpaRepository.findPurgeCandidatesOlderThan(retentionDays);
        if (candidates.isEmpty()) {
            log.info("Hard delete purge complete — no candidates found");
            return;
        }

        List<IUserPurgeCandidateProjection> processed = candidates.stream()
                .filter(this::deleteFromIdentityProvider)
                .toList();

        if (!processed.isEmpty()) {
            jpaRepository.deleteAllByIdIn(processed.stream()
                    .map(IUserPurgeCandidateProjection::getId)
                    .collect(Collectors.toList()));
            processed.forEach(this::deleteProfilePicture);
        }

        log.info("Hard delete purge complete — {} of {} candidate(s) purged",
                processed.size(), candidates.size());
    }

    /**
     * Best-effort profile-picture cleanup — the object is orphaned once the row
     * is purged; a storage failure here is logged and swallowed.
     */
    private void deleteProfilePicture(IUserPurgeCandidateProjection candidate) {
        String path = candidate.getProfilePicturePath();
        if (path == null) {
            return;
        }
        try {
            fileStorage.delete(path);
        } catch (Exception e) {
            log.error("Hard delete purge: failed to delete profile picture object for user [{}]: {}",
                    candidate.getId(), e.getMessage(), e);
        }
    }

    /**
     * Best-effort Keycloak removal — a failure here must not stop the DB
     * purge of the other candidates in this batch; the row is simply left
     * for the next cycle to retry.
     */
    private boolean deleteFromIdentityProvider(IUserPurgeCandidateProjection candidate) {
        try {
            identityProviderPort.deleteUser(ExternalAuthId.of(candidate.getExternalAuthId()));
            return true;
        } catch (Exception e) {
            log.error("Hard delete purge: failed to delete Keycloak identity for user [{}] — " +
                            "skipping this cycle, will retry on next run: {}",
                    candidate.getId(), e.getMessage(), e);
            return false;
        }
    }
}
