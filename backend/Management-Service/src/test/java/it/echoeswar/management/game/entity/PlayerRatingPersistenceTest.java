package it.echoeswar.management.game.entity;

import it.echoeswar.management.catalog.entity.Avatar;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.RoleName;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlayerRatingPersistenceTest {

    @Test
    void repositoryPersistsNewRatingWithIdentifierDerivedFromUser() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:player_rating_test")
                .applySetting("hibernate.connection.username", "sa")
                .applySetting("hibernate.hbm2ddl.auto", "create-drop")
                .build();
        try {
            EntityManagerFactory factory = new MetadataSources(registry)
                    .addAnnotatedClass(Avatar.class)
                    .addAnnotatedClass(Role.class)
                    .addAnnotatedClass(User.class)
                    .addAnnotatedClass(PlayerRating.class)
                    .buildMetadata()
                    .buildSessionFactory();
            try {
                EntityManager entityManager = factory.createEntityManager();
                try {
                    entityManager.getTransaction().begin();
                    Role role = Role.builder().id(1).roleName(RoleName.ROLE_USER).build();
                    entityManager.persist(role);
                    User user = User.builder()
                            .username("rating-owner")
                            .email("rating-owner@example.test")
                            .password("test-hash")
                            .role(role)
                            .build();
                    entityManager.persist(user);
                    entityManager.flush();

                    PlayerRating newRating = PlayerRating.builder().user(user).mmr(1250).build();
                    assertNull(newRating.getUserId());

                    SimpleJpaRepository<PlayerRating, UUID> repository =
                            new SimpleJpaRepository<>(PlayerRating.class, entityManager);
                    PlayerRating savedRating = repository.saveAndFlush(newRating);
                    assertNotNull(savedRating.getUserId());
                    assertEquals(user.getId(), savedRating.getUserId());

                    entityManager.clear();
                    assertEquals(1250, repository.findById(user.getId()).orElseThrow().getMmr());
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
