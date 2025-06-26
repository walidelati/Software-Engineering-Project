package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.FinalScore;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import it.polimi.galaxy_trucker.model.event.EventDeckManager;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class FlightPhaseManagerTest {
    @Mock
    private GameController mockGameController;
    @Mock
    private EventDeckManager mockEventDeckManager;
    @Spy
    private PlayerController player1 = new PlayerController("P1");
    @Spy
    private PlayerController player2 = new PlayerController("P2");
    private FlightPhaseManager flightPhaseManager;
    private BoardTemplate testBoardTemplate;

    @BeforeEach
    void setUp() {
        testBoardTemplate = BoardTemplate.TestFlightBoardTemplate();
        player1.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.RED, testBoardTemplate, 10);
        player2.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.BLUE, testBoardTemplate, 10);
        doReturn(mockGameController).when(player1).getGameController();
        doReturn(mockGameController).when(player2).getGameController();
        Mockito.lenient().doNothing().when(mockGameController).broadcastPlayerState(any(PlayerController.class));
        List<PlayerController> finishOrder = List.of(player1, player2);
        flightPhaseManager = new FlightPhaseManager(finishOrder, mockEventDeckManager, GameMode.TEST_FLIGHT);
        flightPhaseManager.setGameController(mockGameController);
        assertNotNull(player1.getShip(), "Player 1 ship is null after init");
        assertNotNull(player2.getShip(), "Player 2 ship is null after init");
        Mockito.when(mockEventDeckManager.isFinalized()).thenReturn(true);
    }

    @Test
    void testCheckPlayerShipIntegrity_NoStarterCabin_EliminatesPlayer() throws Exception {
        Ship p1RealShip = player1.getShip();
        Field componentsField = Ship.class.getDeclaredField("components");
        componentsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<Coordinate, Tile> internalComponents = (Map<Coordinate, Tile>) componentsField.get(p1RealShip);
        internalComponents.clear();
        assertFalse(p1RealShip.hasStarterCabin(), "Ship should not have starter cabin after clearing components map.");
        assertFalse(player1.isEliminated(), "Player should not be eliminated initially.");
        FlightPhaseManager.checkPlayerShipIntegrity(player1);
        assertTrue(player1.isEliminated(), "Player should be eliminated if starter cabin is missing.");
        assertTrue(player1.getCurrentFlightScore().isShipDestroyedOrRetired());
    }

    @Test
    void testCalculateAndAnnounceFinalScores_TestFlightMode() {
        player1.setFlightPosition(10);
        player1.setEliminated(false);
        player1.setRetiredEarly(false);
        player2.setFlightPosition(5);
        player2.setEliminated(true);
        Ship p1RealShip = player1.getShip();
        Ship p2RealShip = player2.getShip();
        p1RealShip.addLostComponent(mock(Tile.class));
        for (int i = 0; i < 5; i++) {
            p2RealShip.addLostComponent(mock(Tile.class));
        }
        Mockito.when(mockEventDeckManager.hasNext()).thenReturn(false);
        flightPhaseManager.startFlight();
        Mockito.verify(mockGameController).notifyGameOver(Mockito.anyList());
        FinalScore p1ScoreData = player1.getOverallFinalScore();
        FinalScore p2ScoreData = player2.getOverallFinalScore();
        assertNotNull(p1ScoreData, "Player 1 final score should not be null");
        assertNotNull(p2ScoreData, "Player 2 final score should not be null");
        assertEquals(15, p1ScoreData.getTotalCredits(),
            "P1 Final Credits calculation. Actual exposed for starter is 4.");
        assertTrue(p1ScoreData.didCompleteFlight());
        assertEquals(5, p2ScoreData.getTotalCredits(), "P2 Final Credits calculation");
        assertFalse(p2ScoreData.didCompleteFlight());
        assertTrue(player2.getCurrentFlightScore().didRetireEarly(),
            "P2 should be marked as retired early because eliminated.");
    }
}