package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FinalScoreTest {
    @Test
    void testConstructorAndGetters() {
        FinalScore fs = new FinalScore("Player A", PlayerColor.GREEN, 100, 1, true, true);
        assertEquals("Player A", fs.getPlayerName());
        assertEquals(PlayerColor.GREEN, fs.getPlayerColor());
        assertEquals(100, fs.getTotalCredits());
        assertEquals(1, fs.getFlightOrder());
        assertTrue(fs.didCompleteFlight());
        assertTrue(fs.isWinner());
    }

    @Test
    void testToString_CompletedWinner() {
        FinalScore fs = new FinalScore("Winner", PlayerColor.BLUE, 150, 1, true, true);
        String expected = "Player: Winner (BLUE), Final Credits: 150, Flight Order: 1, Completed: true, Winner: true";
        assertEquals(expected, fs.toString());
    }

    @Test
    void testToString_NotCompletedNotWinner() {
        FinalScore fs = new FinalScore("Loser", PlayerColor.YELLOW, -10, 0, false, false);
        String expected = "Player: Loser (YELLOW), Final Credits: -10, Flight Order: N/A, Completed: false, Winner: false";
        assertEquals(expected, fs.toString());
    }
}