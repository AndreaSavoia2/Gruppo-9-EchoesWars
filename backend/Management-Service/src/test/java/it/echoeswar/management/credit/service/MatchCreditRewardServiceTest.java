package it.echoeswar.management.credit.service;

import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchCreditRewardServiceTest {

    private static final UUID PLAYER_ONE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID PLAYER_TWO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final long MATCH_ID = 42L;

    @Mock
    private CreditWalletRepository creditWalletRepository;
    @Mock
    private CreditTransactionRepository creditTransactionRepository;
    @Captor
    private ArgumentCaptor<CreditTransaction> transactionCaptor;

    private MatchCreditRewardService matchCreditRewardService;
    private CreditWallet playerOneWallet;
    private CreditWallet playerTwoWallet;

    @BeforeEach
    void setUp() {
        matchCreditRewardService = new MatchCreditRewardService(
                creditWalletRepository,
                creditTransactionRepository
        );
        ReflectionTestUtils.setField(matchCreditRewardService, "winReward", 10L);
        ReflectionTestUtils.setField(matchCreditRewardService, "drawReward", 5L);
        ReflectionTestUtils.setField(matchCreditRewardService, "lossReward", 2L);

        User playerOne = User.builder().id(PLAYER_ONE_ID).username("player-one").build();
        User playerTwo = User.builder().id(PLAYER_TWO_ID).username("player-two").build();
        playerOneWallet = CreditWallet.builder().id(1L).user(playerOne).balance(100L).build();
        playerTwoWallet = CreditWallet.builder().id(2L).user(playerTwo).balance(100L).build();

        when(creditWalletRepository.findByUserIdForUpdate(PLAYER_ONE_ID))
                .thenReturn(Optional.of(playerOneWallet));
        when(creditWalletRepository.findByUserIdForUpdate(PLAYER_TWO_ID))
                .thenReturn(Optional.of(playerTwoWallet));
    }

    @Test
    void awardCreditsOnceRewardsWinnerAndLoser() {
        Match match = completedMatch(MatchResult.PLAYER_ONE_WIN);

        matchCreditRewardService.awardCreditsOnce(match);

        assertEquals(110L, playerOneWallet.getBalance());
        assertEquals(102L, playerTwoWallet.getBalance());
        assertRewardsRecorded(match, 10L, 2L);
    }

    @Test
    void awardCreditsOnceRewardsSecondPlayerWhenTheyWin() {
        Match match = completedMatch(MatchResult.PLAYER_TWO_WIN);

        matchCreditRewardService.awardCreditsOnce(match);

        assertEquals(102L, playerOneWallet.getBalance());
        assertEquals(110L, playerTwoWallet.getBalance());
        assertRewardsRecorded(match, 2L, 10L);
    }

    @Test
    void awardCreditsOnceRewardsBothPlayersForDraw() {
        Match match = completedMatch(MatchResult.DRAW);

        matchCreditRewardService.awardCreditsOnce(match);

        assertEquals(105L, playerOneWallet.getBalance());
        assertEquals(105L, playerTwoWallet.getBalance());
        assertRewardsRecorded(match, 5L, 5L);
    }

    @Test
    void awardCreditsOnceDoesNotRewardTheSameMatchTwice() {
        Match match = completedMatch(MatchResult.PLAYER_ONE_WIN);

        matchCreditRewardService.awardCreditsOnce(match);
        matchCreditRewardService.awardCreditsOnce(match);

        assertEquals(110L, playerOneWallet.getBalance());
        assertEquals(102L, playerTwoWallet.getBalance());
        verify(creditTransactionRepository, times(2)).saveAndFlush(any(CreditTransaction.class));
        verify(creditWalletRepository, times(1)).findByUserIdForUpdate(PLAYER_ONE_ID);
        verify(creditWalletRepository, times(1)).findByUserIdForUpdate(PLAYER_TWO_ID);
    }

    private Match completedMatch(MatchResult result) {
        Challenge challenge = Challenge.builder()
                .challengerUser(playerOneWallet.getUser())
                .challengedUser(playerTwoWallet.getUser())
                .build();

        return Match.builder()
                .id(MATCH_ID)
                .challenge(challenge)
                .status(MatchStatus.COMPLETED)
                .result(result)
                .build();
    }

    private void assertRewardsRecorded(Match match, long playerOneReward, long playerTwoReward) {
        verify(creditTransactionRepository, times(2)).saveAndFlush(transactionCaptor.capture());

        List<CreditTransaction> transactions = transactionCaptor.getAllValues();
        assertEquals(2, transactions.size());
        assertTransaction(transactions, PLAYER_ONE_ID, playerOneReward, match);
        assertTransaction(transactions, PLAYER_TWO_ID, playerTwoReward, match);
        assertNotNull(match.getCreditRewardsAppliedAt());
    }

    private void assertTransaction(List<CreditTransaction> transactions,
                                   UUID userId,
                                   long expectedAmount,
                                   Match match) {
        CreditTransaction transaction = transactions.stream()
                .filter(item -> item.getWallet().getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow();

        assertEquals(expectedAmount, transaction.getAmount());
        assertEquals(TransactionType.MATCH_REWARD, transaction.getTransactionType());
        assertEquals(match, transaction.getMatch());
    }
}
