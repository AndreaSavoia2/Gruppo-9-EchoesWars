package it.echoeswar.management.credit.service;

import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Applies the credit rewards earned from completed matches.
 *
 * <p>The caller holds the match lock. Wallets are locked in a deterministic order so simultaneous
 * match completions cannot deadlock while updating the two participating accounts.</p>
 */
@Service
@RequiredArgsConstructor
public class MatchCreditRewardService {

    @Value("${app.match.rewards.win}")
    private long winReward;
    @Value("${app.match.rewards.draw}")
    private long drawReward;
    @Value("${app.match.rewards.loss}")
    private long lossReward;

    private final CreditWalletRepository creditWalletRepository;
    private final CreditTransactionRepository creditTransactionRepository;

    /**
     * Records the rewards for a completed match exactly once.
     *
     * <p>The method participates in the match-completion transaction. Therefore balances, ledger
     * movements, match result, and rating changes are all committed or rolled back together.</p>
     *
     * @param match completed match whose participants must be rewarded
     * @throws IllegalArgumentException if the match is incomplete or has invalid participants
     * @throws ResourceNotFoundException if a participant has no credit wallet
     */
    @Transactional
    public void awardCreditsOnce(Match match) {
        validateCompletedMatch(match);
        if (match.getCreditRewardsAppliedAt() != null) {
            return;
        }

        Challenge challenge = match.getChallenge();
        UUID playerOneId = challenge.getChallengerUser().getId();
        UUID playerTwoId = challenge.getChallengedUser().getId();
        if (playerOneId.equals(playerTwoId)) {
            throw new IllegalArgumentException("A match must have two distinct players.");
        }

        List<UUID> orderedPlayerIds = List.of(playerOneId, playerTwoId).stream()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();
        CreditWallet firstLockedWallet = lockedWallet(orderedPlayerIds.getFirst());
        CreditWallet secondLockedWallet = lockedWallet(orderedPlayerIds.getLast());

        CreditWallet playerOneWallet = playerOneId.equals(orderedPlayerIds.getFirst())
                ? firstLockedWallet
                : secondLockedWallet;
        CreditWallet playerTwoWallet = playerTwoId.equals(orderedPlayerIds.getFirst())
                ? firstLockedWallet
                : secondLockedWallet;
        MatchRewards rewards = rewardsFor(match.getResult());

        applyReward(match, playerOneWallet, rewards.playerOneReward());
        applyReward(match, playerTwoWallet, rewards.playerTwoReward());
        match.setCreditRewardsAppliedAt(LocalDateTime.now());
    }

    private void validateCompletedMatch(Match match) {
        if (match == null || match.getId() == null) {
            throw new IllegalArgumentException("A persisted match is required.");
        }
        if (match.getStatus() != MatchStatus.COMPLETED || match.getResult() == null) {
            throw new IllegalArgumentException("Credit rewards require a completed match with a result.");
        }
        if (match.getChallenge() == null
                || match.getChallenge().getChallengerUser() == null
                || match.getChallenge().getChallengedUser() == null
                || match.getChallenge().getChallengerUser().getId() == null
                || match.getChallenge().getChallengedUser().getId() == null) {
            throw new IllegalArgumentException("The match participants are required.");
        }
    }

    private CreditWallet lockedWallet(UUID userId) {
        return creditWalletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet", "user id", userId));
    }

    private void applyReward(Match match, CreditWallet wallet, long reward) {
        wallet.setBalance(Math.addExact(wallet.getBalance(), reward));
        creditTransactionRepository.saveAndFlush(
                CreditTransaction.builder()
                        .wallet(wallet)
                        .match(match)
                        .amount(reward)
                        .transactionType(TransactionType.MATCH_REWARD)
                        .description("Match reward for match " + match.getId() + ".")
                        .build()
        );
    }

    private MatchRewards rewardsFor(MatchResult result) {
        return switch (result) {
            case PLAYER_ONE_WIN -> new MatchRewards(winReward, lossReward);
            case PLAYER_TWO_WIN -> new MatchRewards(lossReward, winReward);
            case DRAW -> new MatchRewards(drawReward, drawReward);
        };
    }

    private record MatchRewards(long playerOneReward, long playerTwoReward) {
    }
}
