package it.echoeswar.management.security.auth.password.repository;

import it.echoeswar.management.security.auth.password.entity.PasswordResetToken;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.enumerated.RoleName;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordResetTokenRepositoryPersistenceTest {

    @Test
    void lookupConsumptionExpiryAndInvalidationWorkAgainstTheDatabase() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:password_reset_token_test")
                .applySetting("hibernate.connection.username", "sa")
                .applySetting("hibernate.hbm2ddl.auto", "create-drop")
                .build();
        try {
            EntityManagerFactory factory = new MetadataSources(registry)
                    .addAnnotatedClass(Role.class)
                    .addAnnotatedClass(User.class)
                    .addAnnotatedClass(PasswordResetToken.class)
                    .buildMetadata()
                    .buildSessionFactory();
            try {
                EntityManager entityManager = factory.createEntityManager();
                try {
                    entityManager.getTransaction().begin();
                    Role role = Role.builder().id(1).roleName(RoleName.ROLE_USER).build();
                    entityManager.persist(role);
                    User user = User.builder()
                            .username("reset-owner")
                            .email("reset-owner@example.test")
                            .password("test-hash")
                            .accountStatus(AccountStatus.ACTIVE)
                            .role(role)
                            .build();
                    entityManager.persist(user);
                    entityManager.flush();

                    PasswordResetTokenRepository repository =
                            new JpaRepositoryFactory(entityManager)
                                    .getRepository(PasswordResetTokenRepository.class);
                    UUID userId = user.getId();
                    Instant now = Instant.now();
                    String validHash = "a".repeat(64);
                    repository.saveAndFlush(PasswordResetToken.builder()
                            .userId(userId)
                            .tokenHash(validHash)
                            .issuedAt(now.minus(Duration.ofMinutes(1)))
                            .expiresAt(now.plus(Duration.ofMinutes(30)))
                            .build());

                    entityManager.clear();
                    assertEquals(userId, repository.findByTokenHash(validHash).orElseThrow().getUserId());
                    assertTrue(repository.findByUserIdForUpdate(userId).isPresent());
                    assertEquals(1, repository.consumeIfValid(userId, validHash, now));
                    entityManager.clear();
                    assertFalse(repository.findByTokenHash(validHash).isPresent());

                    String expiredHash = "b".repeat(64);
                    repository.saveAndFlush(PasswordResetToken.builder()
                            .userId(userId)
                            .tokenHash(expiredHash)
                            .issuedAt(now.minus(Duration.ofHours(2)))
                            .expiresAt(now.minus(Duration.ofHours(1)))
                            .build());
                    entityManager.clear();
                    assertEquals(0, repository.consumeIfValid(userId, expiredHash, now));
                    assertTrue(repository.findByTokenHash(expiredHash).isPresent());
                    assertEquals(1, repository.deleteByUserId(userId));
                    entityManager.clear();
                    assertFalse(repository.findByTokenHash(expiredHash).isPresent());
                    entityManager.getTransaction().commit();
                } finally {
                    entityManager.close();
                }
            } finally {
                factory.close();
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
