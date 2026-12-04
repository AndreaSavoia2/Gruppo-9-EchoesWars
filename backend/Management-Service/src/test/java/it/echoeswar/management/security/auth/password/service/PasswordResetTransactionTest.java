package it.echoeswar.management.security.auth.password.service;

import it.echoeswar.management.mail.MailToSend;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.security.auth.password.entity.PasswordResetToken;
import it.echoeswar.management.security.auth.password.repository.PasswordResetTokenRepository;
import it.echoeswar.management.security.session.service.AuthenticationSessionService;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.enumerated.RoleName;
import it.echoeswar.management.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PasswordResetTransactionTest {

    private static final String RAW_TOKEN = "A".repeat(43);
    private static final String SAME_PASSWORD = "Same-password-for-test1!";

    @Test
    void unchangedPasswordRollsBackTokenConsumption() throws Exception {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:password_reset_rollback_test")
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
                EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(factory);
                JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);
                UserRepository userRepository = repositoryFactory.getRepository(UserRepository.class);
                PasswordResetTokenRepository tokenRepository =
                        repositoryFactory.getRepository(PasswordResetTokenRepository.class);
                TransactionTemplate transactions =
                        new TransactionTemplate(new JpaTransactionManager(factory));
                String tokenHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(RAW_TOKEN.getBytes(StandardCharsets.US_ASCII)));
                UUID[] userId = new UUID[1];

                transactions.executeWithoutResult(status -> {
                    Role role = Role.builder().id(1).roleName(RoleName.ROLE_USER).build();
                    entityManager.persist(role);
                    User user = User.builder()
                            .username("reset-rollback-owner")
                            .email("reset-rollback-owner@example.test")
                            .password("old-bcrypt-hash")
                            .accountStatus(AccountStatus.ACTIVE)
                            .role(role)
                            .build();
                    entityManager.persist(user);
                    entityManager.flush();
                    userId[0] = user.getId();
                    Instant now = Instant.now();
                    tokenRepository.saveAndFlush(PasswordResetToken.builder()
                            .userId(userId[0])
                            .tokenHash(tokenHash)
                            .issuedAt(now)
                            .expiresAt(now.plus(Duration.ofMinutes(30)))
                            .build());
                });

                PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
                when(passwordEncoder.matches(SAME_PASSWORD, "old-bcrypt-hash")).thenReturn(true);
                AuthenticationSessionService sessions = mock(AuthenticationSessionService.class);
                PasswordResetService service = new PasswordResetService(
                        tokenRepository,
                        userRepository,
                        new PasswordPolicy(),
                        passwordEncoder,
                        sessions,
                        mock(MailToSend.class),
                        mock(ApplicationEventPublisher.class),
                        "http://localhost:5173/reset-password",
                        Duration.ofMinutes(30)
                );

                assertThrows(IllegalArgumentException.class,
                        () -> transactions.executeWithoutResult(status ->
                                service.confirmReset(RAW_TOKEN, SAME_PASSWORD)));

                transactions.executeWithoutResult(status -> {
                    assertTrue(tokenRepository.findByTokenHash(tokenHash).isPresent());
                    assertEquals("old-bcrypt-hash",
                            userRepository.findById(userId[0]).orElseThrow().getPassword());
                });
                verifyNoInteractions(sessions);
            } finally {
                factory.close();
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
