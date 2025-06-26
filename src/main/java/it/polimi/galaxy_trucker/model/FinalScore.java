package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.PlayerColor;

/**
 * The FinalScore class represents the final result for a player at the end of the game.
 * It provides information about the player's name, assigned color, overall earned credits,
 * flight order ranking, and other game outcomes.
 *
 * This class is immutable and is used to encapsulate all relevant details related to
 * an individual player's performance in the game.
 */
public class FinalScore {
    private final String playerName;
    private final PlayerColor playerColor;
    private final int totalCredits;
    private final int flightOrder;
    private final boolean isWinner;
    private final boolean completedFlight;

    public FinalScore(String playerName, PlayerColor playerColor, int totalCredits, int flightOrder,
                      boolean completedFlight, boolean isWinner) {
        this.playerName = playerName;
        this.playerColor = playerColor;
        this.totalCredits = totalCredits;
        this.flightOrder = flightOrder;
        this.completedFlight = completedFlight;
        this.isWinner = isWinner;
    }

    public String getPlayerName() {
        return playerName;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public int getTotalCredits() {
        return totalCredits;
    }

    public int getFlightOrder() {
        return flightOrder;
    }

    public boolean isWinner() {
        return isWinner;
    }

    public boolean didCompleteFlight() {
        return completedFlight;
    }

    @Override
    public String toString() {
        return String.format("Player: %s (%s), Final Credits: %d, Flight Order: %s, Completed: %s, Winner: %s",
            playerName, playerColor, totalCredits, (flightOrder > 0 ? String.valueOf(flightOrder) : "N/A"),
            completedFlight, isWinner);
    }
}