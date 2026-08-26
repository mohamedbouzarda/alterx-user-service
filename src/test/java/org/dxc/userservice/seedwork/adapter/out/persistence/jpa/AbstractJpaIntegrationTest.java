package org.dxc.userservice.seedwork.adapter.out.persistence.jpa;

import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnectionAutoConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Shared base for all JPA integration tests.
 *
 * <p>ALL slice annotations live here — @DataJpaTest, @AutoConfigureTestDatabase,
 * @TestPropertySource — so subclasses inherit them automatically.
 * Putting them here (not on the subclass) avoids two common traps:
 *
 * <ul>
 *   <li><b>@Nested isolation</b>: @Nested inner classes in @DataJpaTest are
 *       treated as independent test classes by Spring. They do NOT inherit
 *       annotations from the outer class. Solution: no @Nested in integration
 *       tests — flat @Test methods only.</li>
 *   <li><b>Spring Cloud Config crash</b>: spring-cloud-starter-config tries
 *       to connect to localhost:8888 at context startup. Without the
 *       properties below, SnakeYAML throws "while constructing a mapping"
 *       and the context crashes before any test runs.</li>
 * </ul>
 *
 * <p>The PostgreSQL container is static — started once and reused across
 * all subclasses that share the same Spring context fingerprint.
 * Flyway runs migrations automatically on first context load.
 */
@DataJpaTest(excludeAutoConfiguration = {ServiceConnectionAutoConfiguration.class})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.config.import=optional:configserver:"
})
public abstract class AbstractJpaIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("userservice_test")
                    .withUsername("test")
                    .withPassword("test");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}