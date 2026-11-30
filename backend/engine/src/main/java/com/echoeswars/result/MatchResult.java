package com.echoeswars.result;

import com.echoeswars.combat.PlayerLife;
import com.echoeswars.game.MatchStatus;
import com.echoeswars.game.MatchOutcome;
import com.echoeswars.game.MatchEndReason;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.echoeswars.replay.Replay;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({
        "challengeId",
        "rulesVersion",
        "status",
        "result",
        "endReason",
        "winnerUserId",
        "playerOneFinalLife",
        "playerTwoFinalLife",
        "totalRounds",
        "engineVersion",
        "replay"
})
public class MatchResult {

    private final String matchId;
    private final String rulesVersionId;
    private final String engineVersion;
    private final MatchStatus status;
    private final MatchOutcome result;
    private final String winnerId;
    private final int roundsPlayed;
    private final PlayerLife currentLife;
    private final Replay replay;
    private final MatchEndReason endReason;

    public MatchResult(
            String matchId,
            String rulesVersionId,
            String engineVersion,
            MatchStatus status,
            String winnerId,
            MatchOutcome result,
            MatchEndReason endReason,
            int roundsPlayed,
            PlayerLife currentLife,
            Replay replay) {

        // Store match metadata
        this.matchId = matchId;
        this.rulesVersionId = rulesVersionId;
        this.engineVersion = engineVersion;

        // Store the final match outcome
        this.status = status;
        this.result = result;
        this.winnerId = winnerId;
        this.roundsPlayed = roundsPlayed;
        this.endReason = endReason;

        // Store the final player health values
        this.currentLife = currentLife;

        // Store the match replay
        this.replay = replay;
    }

    public String getChallengeId() {
        return matchId;
    }

    public String getRulesVersion() {
        return rulesVersionId;
    }

    public String getEngineVersion() {
        return engineVersion;
    }

    public MatchStatus getStatus() {
        return status;
    }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    @JsonProperty("winnerUserId")
    public String getWinnerId() {
        return winnerId;
    }

    @JsonProperty("totalRounds")
    public int getRoundsPlayed() {
        return roundsPlayed;
    }

    public MatchOutcome getResult() {
        return result;
    }

    public int getPlayerOneFinalLife() {
        return Math.max(0, currentLife.getPlayerOne());
    }

    public int getPlayerTwoFinalLife() {
        return Math.max(0, currentLife.getPlayerTwo());
    }

    @JsonIgnore
    public PlayerLife getCurrentLife() {
        return currentLife;
    }

    public Replay getReplay() {
        return replay;
    }

    public MatchEndReason getEndReason() {
        return endReason;
    }

}
