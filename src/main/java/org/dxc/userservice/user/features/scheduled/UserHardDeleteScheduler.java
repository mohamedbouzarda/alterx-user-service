package org.dxc.userservice.user.features.scheduled;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserHardDeleteScheduler {

    private static final Logger log = LoggerFactory.getLogger(UserHardDeleteScheduler.class);

    private final IUserJpaRepository jpaRepository;

    @Value("${app.soft-delete.retention-days:30}")
    private int retentionDays;

    public UserHardDeleteScheduler(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void purgeExpiredDeletedUsers() {
        log.info("Running hard delete purge — removing users deleted more than {} days ago", retentionDays);
        jpaRepository.hardDeleteOlderThan(retentionDays);
        log.info("Hard delete purge complete");
    }
}
