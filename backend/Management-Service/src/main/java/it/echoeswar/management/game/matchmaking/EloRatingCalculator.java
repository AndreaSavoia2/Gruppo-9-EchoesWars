package it.echoeswar.management.game.matchmaking;

/**
 * Applies the Elo calculation without Spring or database dependencies.
 */
public final class EloRatingCalculator {

    private static final double RATING_DIVISOR = 400.0;

    private EloRatingCalculator() {
    }

    /**
     * Calculates the expected score according to the standard Elo formula.
     *
     * @param playerRating the player's current rating
     * @param opponentRating the opponent's current rating
     * @return the player's expected probability of winning
     */
    public static double calculateExpectedScore(int playerRating, int opponentRating) {
        validateRating(playerRating, "player");
        validateRating(opponentRating, "opponent");

        return 1.0 / (1.0 + Math.pow(
                10.0,
                (opponentRating - playerRating) / RATING_DIVISOR
        ));
    }

    /**
     * Returns the new rating rounded to the nearest integer.
     *
     * @param playerRating the player's current rating
     * @param opponentRating the opponent's current rating
     * @param actualScore 1.0 for a win, 0.5 for a draw, or 0.0 for a loss
     * @param kFactor the Elo adjustment intensity
     * @return the new rating, never negative
     */
    public static int calculateNewRating(
            int playerRating,
            int opponentRating,
            double actualScore,
            int kFactor
    ) {
        validateRating(playerRating, "player");
        validateRating(opponentRating, "opponent");
        if (kFactor <= 0) {
            throw new IllegalArgumentException("The K-factor must be greater than zero.");
        }
        if (!Double.isFinite(actualScore) || actualScore < 0.0 || actualScore > 1.0) {
            throw new IllegalArgumentException("The actual score must be between 0 and 1.");
        }

        double newRating = playerRating + kFactor * (
                actualScore - calculateExpectedScore(playerRating, opponentRating)
        );
        long roundedRating = Math.round(newRating);

        if (roundedRating <= 0) {
            return 0;
        }
        return roundedRating >= Integer.MAX_VALUE
                ? Integer.MAX_VALUE
                : (int) roundedRating;
    }

    private static void validateRating(int rating, String subject) {
        if (rating < 0) {
            throw new IllegalArgumentException("The " + subject + " rating cannot be negative.");
        }
    }
}
