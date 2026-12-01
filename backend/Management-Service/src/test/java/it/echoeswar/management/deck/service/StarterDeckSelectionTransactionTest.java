package it.echoeswar.management.deck.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.entity.DeckFaction;
import it.echoeswar.management.deck.entity.DeckRule;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Exercises the Spring transactional proxy rather than invoking the service directly. It proves
 * that a write failure after the personal deck has been inserted marks the full starter choice
 * transaction for rollback.
 */
class StarterDeckSelectionTransactionTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000014");

    @Test
    void selectionRollsBackCompletelyWhenCopyingCardsFails() {
        DeckRepository deckRepository = mock(DeckRepository.class);
        DeckCardRepository deckCardRepository = mock(DeckCardRepository.class);
        DeckFactionRepository deckFactionRepository = mock(DeckFactionRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        User user = User.builder().id(USER_ID).username("rollback-player").build();

        DeckRule rule = DeckRule.builder()
                .id(1L)
                .code("1.0")
                .exactCardCount(30)
                .maxCopiesSameCard(30)
                .build();
        Deck template = Deck.builder()
                .id(700L)
                .deckRule(rule)
                .name("varkhun")
                .status(DeckStatus.READY)
                .deckType(DeckType.STARTER)
                .starterCode(StarterDeckCode.VARKHUN)
                .build();
        Faction oblivion = Faction.builder().id((byte) 3).build();
        Faction wisdom = Faction.builder().id((byte) 2).build();
        Card templateCard = Card.builder()
                .id(88L)
                .code("OBL10")
                .faction(oblivion)
                .maxCopyDeck(30)
                .build();
        DeckCard deckCard = DeckCard.builder().deck(template).card(templateCard).quantity(30).build();
        DeckFaction oblivionFaction = DeckFaction.builder()
                .deck(template)
                .faction(oblivion)
                .build();
        DeckFaction wisdomFaction = DeckFaction.builder()
                .deck(template)
                .faction(wisdom)
                .build();

        when(userDetails.getId()).thenReturn(USER_ID);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(deckRepository.existsByUserIdAndDeckType(USER_ID, DeckType.STARTER)).thenReturn(false);
        when(deckRepository.findByUserIsNullAndDeckTypeAndStarterCodeAndDeletedAtIsNull(
                DeckType.STARTER,
                StarterDeckCode.VARKHUN
        )).thenReturn(Optional.of(template));
        when(deckCardRepository.findAllByDeckIdWithCardDetails(700L)).thenReturn(List.of(deckCard));
        when(deckFactionRepository.findAllByDeckIdOrderByFactionId(700L))
                .thenReturn(List.of(wisdomFaction, oblivionFaction));
        when(deckRepository.saveAndFlush(any(Deck.class))).thenAnswer(invocation -> {
            Deck selected = invocation.getArgument(0);
            selected.setId(701L);
            return selected;
        });
        when(deckCardRepository.saveAll(any())).thenThrow(new IllegalStateException("simulated card-copy failure"));

        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(TransactionConfiguration.class);
            context.registerBean(
                    "transactionManager",
                    PlatformTransactionManager.class,
                    () -> transactionManager
            );
            context.registerBean(
                    StarterDeckService.class,
                    () -> new StarterDeckService(
                            deckRepository,
                            deckCardRepository,
                            deckFactionRepository,
                            userRepository
                    )
            );
            context.refresh();

            StarterDeckService proxiedService = context.getBean(StarterDeckService.class);
            assertThrows(
                    IllegalStateException.class,
                    () -> proxiedService.selectStarterDeck(userDetails, StarterDeckCode.VARKHUN)
            );
        }

        assertTrue(transactionManager.rolledBack);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TransactionConfiguration {
    }

    private static final class RecordingTransactionManager extends AbstractPlatformTransactionManager {

        private boolean rolledBack;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            // The test needs only the transaction boundary; persistence is supplied by mocks.
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            // A successful commit is not expected in this test.
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rolledBack = true;
        }
    }
}
