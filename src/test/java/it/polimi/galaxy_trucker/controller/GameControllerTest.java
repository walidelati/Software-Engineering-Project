package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import it.polimi.galaxy_trucker.model.event.EventFactory;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.network.ServerBroadcaster;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.anyBoolean;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class GameControllerTest {
    private GameController gameController;
    @Mock
    private ConstructionPhaseManager mockConstructionManager;
    @Spy
    private PlayerController mockPlayer1 = new PlayerController("Player1");
    @Spy
    private PlayerController mockPlayer2 = new PlayerController("Player2");
    @Spy
    private PlayerController mockPlayer3 = new PlayerController("Player3");
    @Mock
    private Ship mockShipP1;
    @Mock
    private Ship mockShipP2;
    @Mock
    private Ship mockShipP3;
    @Mock
    private BoardTemplate mockBoardTemplate;
    private MockedStatic<BoardTemplate> mockedStaticBoardTemplate;
    private MockedStatic<TileLoader> mockedStaticTileLoader;
    private MockedStatic<EventFactory> mockedStaticEventFactory;
    private MockedStatic<ServerBroadcaster> mockedStaticServerBroadcaster;

    @BeforeEach
    void setUp() {
        gameController = new GameController();
        Whitebox.setInternalState(gameController, "constructionManager", mockConstructionManager);
        mockedStaticBoardTemplate = Mockito.mockStatic(BoardTemplate.class);
        mockedStaticTileLoader = Mockito.mockStatic(TileLoader.class);
        mockedStaticEventFactory = Mockito.mockStatic(EventFactory.class);
        mockedStaticServerBroadcaster = Mockito.mockStatic(ServerBroadcaster.class);
        lenient().when(mockPlayer1.getName()).thenReturn("Player1");
        lenient().when(mockPlayer1.getPlayerColor()).thenReturn(PlayerColor.RED);
        lenient().when(mockShipP1.getBoard()).thenReturn(mockBoardTemplate);
        lenient().when(mockPlayer2.getName()).thenReturn("Player2");
        lenient().when(mockPlayer2.getPlayerColor()).thenReturn(PlayerColor.BLUE);
        lenient().when(mockShipP2.getBoard()).thenReturn(mockBoardTemplate);
        lenient().when(mockPlayer3.getName()).thenReturn("Player3");
        lenient().when(mockPlayer3.getPlayerColor()).thenReturn(PlayerColor.GREEN);
        lenient().when(mockShipP3.getBoard()).thenReturn(mockBoardTemplate);
        lenient().when(mockBoardTemplate.getStarterCabinPosition()).thenReturn(new Coordinate(3, 2));
        mockedStaticBoardTemplate
            .when(() -> BoardTemplate.getTemplate(any(BoardLevel.class), any(PlayerColor.class)))
            .thenReturn(mockBoardTemplate);
        mockedStaticTileLoader.when(() -> TileLoader.loadTilesForLevel(any(BoardLevel.class)))
            .thenReturn(new ArrayList<>());
        mockedStaticEventFactory.when(() -> EventFactory.loadEventsForLevel(any(GameMode.class)))
            .thenReturn(new ArrayList<>());
        mockedStaticServerBroadcaster.when(() -> ServerBroadcaster.broadcast(anyString()))
            .thenAnswer(invocation -> null);
        doCallRealMethod().when(mockPlayer1).initializeForNewFlight(any(GameMode.class), any(PlayerColor.class),
            any(BoardTemplate.class), anyInt());
        doCallRealMethod().when(mockPlayer1).setGameController(any(GameController.class));
        doCallRealMethod().when(mockPlayer1).setConstructionFinished(anyBoolean());
        doCallRealMethod().when(mockPlayer1).isConstructionFinished();
        doCallRealMethod().when(mockPlayer1).getPlayerColor();
        doCallRealMethod().when(mockPlayer2).initializeForNewFlight(any(GameMode.class), any(PlayerColor.class),
            any(BoardTemplate.class), anyInt());
        doCallRealMethod().when(mockPlayer2).setGameController(any(GameController.class));
        doCallRealMethod().when(mockPlayer2).setConstructionFinished(anyBoolean());
        doCallRealMethod().when(mockPlayer2).isConstructionFinished();
        doCallRealMethod().when(mockPlayer2).getPlayerColor();
    }

    @AfterEach
    void tearDown() {
        mockedStaticBoardTemplate.close();
        mockedStaticTileLoader.close();
        mockedStaticEventFactory.close();
        mockedStaticServerBroadcaster.close();
    }

    @Test
    void testPlayerDisconnected_DuringFlight_AbortsGameAndScores() {
        gameController.setInitialGameParameters(GameMode.LEVEL_2, 2, "P1_Creator");
        gameController.addPlayer(mockPlayer1, PlayerColor.RED, 0);
        gameController.addPlayer(mockPlayer2, PlayerColor.BLUE, 0);
        assertTrue(gameController.isConstructionPhaseActive());
        when(mockConstructionManager.getFinishOrder()).thenReturn(List.of(mockPlayer1, mockPlayer2));
        doCallRealMethod().when(mockPlayer1).isConstructionFinished();
        doNothing().when(mockConstructionManager).finishConstruction(mockPlayer1);
        gameController.playerFinishedConstruction(mockPlayer1);
        when(mockConstructionManager.allPlayersFinished(2)).thenReturn(false);
        gameController.playerFinishedConstruction(mockPlayer1);
        when(mockConstructionManager.allPlayersFinished(2)).thenReturn(true);
        doCallRealMethod().when(mockPlayer2).isConstructionFinished();
        doNothing().when(mockConstructionManager).finishConstruction(mockPlayer2);
        gameController.playerFinishedConstruction(mockPlayer2);
        assertTrue(gameController.isFlightPhaseActive(), "Game should be in flight phase now.");
        FlightPhaseManager realFpm = gameController.getFlightManager();
        assertNotNull(realFpm, "FlightPhaseManager should be created.");
        FlightPhaseManager spiedFpm = spy(realFpm);
        Whitebox.setInternalState(gameController, "flightPhaseManager", spiedFpm);
        gameController.playerDisconnected(mockPlayer1);
        ArgumentCaptor<String> broadcastCaptor = ArgumentCaptor.forClass(String.class);
        mockedStaticServerBroadcaster.verify(() -> ServerBroadcaster.broadcast(broadcastCaptor.capture()),
            atLeastOnce());
        assertFalse(gameController.isGameModeSet(), "Game mode should be reset after abort");
        assertTrue(gameController.getPlayers().isEmpty(), "All players should be cleared after abort");
        assertFalse(gameController.isFlightPhaseActive(),
            "Flight phase should not be active after abort and reset");
    }

    static class Whitebox {
        public static void setInternalState(Object target, String field, Object value) {
            try {
                java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
                f.setAccessible(true);
                f.set(target, value);
            } catch (Exception e) {
                throw new RuntimeException(
                    "Unable to set internal state on " + target.getClass().getName(), e);
            }
        }

        public static Object getInternalState(Object target, String field) {
            try {
                java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
                f.setAccessible(true);
                return f.get(target);
            } catch (Exception e) {
                throw new RuntimeException(
                    "Unable to get internal state from " + target.getClass().getName(), e);
            }
        }
    }
}