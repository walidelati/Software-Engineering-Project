package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.event.EventDeckManager;
import it.polimi.galaxy_trucker.model.ship.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ConstructionPhaseManagerTest {
    @Mock
    private GameController mockGameController;
    @Spy
    private PlayerController mockPlayer1 = new PlayerController("P1");
    @Spy
    private PlayerController mockPlayer2 = new PlayerController("P2");
    private ConstructionPhaseManager constructionManager;
    private Tile sampleTile1;
    private Tile sampleTile2;
    private Tile sampleTile3;
    private Tile sampleTile4;
    private BoardTemplate testBoardTemplateP1;
    private BoardTemplate testBoardTemplateP2;

    @BeforeEach
    void setUp() {
        constructionManager = new ConstructionPhaseManager(mockGameController);
        lenient().when(mockPlayer1.getName()).thenReturn("P1");
        lenient().when(mockPlayer2.getName()).thenReturn("P2");
        testBoardTemplateP1 = BoardTemplate.getTemplate(BoardLevel.TEST_FLIGHT, PlayerColor.RED);
        testBoardTemplateP2 = BoardTemplate.getTemplate(BoardLevel.TEST_FLIGHT, PlayerColor.BLUE);
        mockPlayer1.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.RED, testBoardTemplateP1, 0);
        mockPlayer2.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.BLUE, testBoardTemplateP2, 0);
        assertNotNull(mockPlayer1.getShip(), "Ship for P1 should be initialized");
        assertNotNull(mockPlayer2.getShip(), "Ship for P2 should be initialized");
        constructionManager.registerPlayer(mockPlayer1, mockPlayer1.getShip().getBoard());
        constructionManager.registerPlayer(mockPlayer2, mockPlayer2.getShip().getBoard());
        sampleTile1 = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, false, "engine1.png");
        sampleTile2 = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.SINGLE, Connector.NONE,
            Connector.NONE, "cabin1.png");
        sampleTile3 = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, true, "engine2_double.png");
        sampleTile4 = new Cabin(0, 0, Orientation.DOWN, Connector.UNIVERSAL, Connector.NONE, Connector.SINGLE,
            Connector.NONE, "cabin2.png");
        List<Tile> allTiles = new ArrayList<>(List.of(sampleTile1, sampleTile2, sampleTile3, sampleTile4));
        constructionManager.initializeTiles(allTiles);
    }

    @Test
    void testPlaceTile_ValidPlacement() {
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1, sampleTile2, sampleTile3)));
        Tile drawnTile = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(drawnTile, "A tile should be drawn.");
        Coordinate placementCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        boolean success = constructionManager.placeTile(mockPlayer1, placementCoord, Orientation.DOWN);
        assertTrue(success, "Placement should be successful with correct orientation.");
        assertFalse(constructionManager.hasTileInHand(mockPlayer1));
        assertNull(mockPlayer1.getTileInHand());
        Tile placedTile = mockPlayer1.getShip().getTileAt(placementCoord);
        assertNotNull(placedTile);
        assertEquals(drawnTile.getType(), placedTile.getType());
        assertEquals(drawnTile.getImage(), placedTile.getImage());
    }

    @Test
    void testPlaceReservedTile_Success() {
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1, sampleTile2)));
        Tile drawnAndReserved = constructionManager.drawRandomTile(mockPlayer1);
        Tile originalDrawnInstance = drawnAndReserved;
        assertTrue(constructionManager.reserveCurrentTile(mockPlayer1), "Reserving the tile should succeed.");
        assertFalse(constructionManager.hasTileInHand(mockPlayer1));
        assertEquals(1, constructionManager.getReservedTiles(mockPlayer1).size());
        assertEquals(originalDrawnInstance.getImage(),
            constructionManager.getReservedTiles(mockPlayer1).get(0).getImage());
    }

    @Test
    void testHandleDisconnectedPlayer_ClearsStateCorrectly() {
        constructionManager.initializeTiles(
            new ArrayList<>(List.of(sampleTile1, sampleTile2, sampleTile3, sampleTile4)));
        Tile tile1_P1_drawn = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(tile1_P1_drawn);
        assertTrue(constructionManager.reserveCurrentTile(mockPlayer1), "P1 should reserve tile1_P1");
        Tile tile2_P1_drawn = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(tile2_P1_drawn);
        assertTrue(constructionManager.reserveCurrentTile(mockPlayer1), "P1 should reserve tile2_P1");
        Tile tileInHandForP1_atFinish_drawn = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(tileInHandForP1_atFinish_drawn);
        constructionManager.discardCurrentTileToFaceUpPile(mockPlayer1);
        assertFalse(constructionManager.hasTileInHand(mockPlayer1));
        constructionManager.finishConstruction(mockPlayer1);
        assertTrue(mockPlayer1.isConstructionFinished());
        assertTrue(constructionManager.getFinishOrder().contains(mockPlayer1));
        assertEquals(2, mockPlayer1.getShip().getLostComponentsPile().size());
        assertTrue(constructionManager.getReservedTiles(mockPlayer1).isEmpty());
        constructionManager.handleDisconnectedPlayer(mockPlayer1);
        assertFalse(constructionManager.getReservedTilesByPlayer().containsKey(mockPlayer1));
        assertFalse(constructionManager.hasTileInHand(mockPlayer1));
        assertFalse(constructionManager.getFinishOrder().contains(mockPlayer1));
    }

    @Test
    void testPlaceTile_InvalidPlacement_Occupied() {
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1, sampleTile2, sampleTile3)));
        Coordinate placementCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        Tile firstTile = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(firstTile, "First draw should succeed");
        boolean firstPlaceSuccess = constructionManager.placeTile(mockPlayer1, placementCoord,
            Orientation.DOWN);
        assertTrue(firstPlaceSuccess, "First placement should succeed (sampleTile1 - Engine).");
        assertFalse(constructionManager.hasTileInHand(mockPlayer1),
            "Player should not have a tile after successful placement");
        Tile secondTile = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(secondTile, "Second draw should succeed");
        boolean secondPlaceSuccess = constructionManager.placeTile(mockPlayer1, placementCoord, Orientation.UP);
        assertFalse(secondPlaceSuccess, "Should not be able to place on an occupied spot");
        assertTrue(constructionManager.hasTileInHand(mockPlayer1),
            "Player should still have the second tile in hand");
        assertEquals(secondTile, mockPlayer1.getTileInHand(),
            "The tile in hand should be the second tile drawn");
    }

    @Test
    void testSetupInitialCrewAndAliens_NoAlienChoiceMadeByPlayer() {
        constructionManager.initializeTiles(List.of(sampleTile4));
        Tile drawnCabin = constructionManager.drawRandomTile(mockPlayer1);
        assertEquals(sampleTile4, drawnCabin);
        Coordinate cabinCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        boolean placed = constructionManager.placeTile(mockPlayer1, cabinCoord, Orientation.UP);
        assertTrue(placed, "Cabin tile should be placed successfully.");
        Cabin placedCabinOnShip = (Cabin) mockPlayer1.getShip().getTileAt(cabinCoord);
        assertNotNull(placedCabinOnShip, "Placed cabin should exist on ship after setup.");
        lenient().doReturn(null).when(mockPlayer1).chooseAlienToPlace(anyList(), any(Cabin.class));
        constructionManager.setupInitialCrewAndAliens(mockPlayer1);
        Ship p1Ship = mockPlayer1.getShip();
        StarterCabin starterCabin = (StarterCabin) p1Ship
            .getTileAt(mockPlayer1.getShip().getBoard().getStarterCabinPosition());
        assertEquals(2, starterCabin.getHumanCrewMembers(), "Starter cabin should have 2 humans");
        assertEquals(2, placedCabinOnShip.getHumanCrewMembers(),
            "Regular cabin should get 2 humans if no alien chosen");
        assertFalse(placedCabinOnShip.hasAlien(), "Regular cabin should not have an alien");
        assertEquals(4, p1Ship.getTotalHumanCrew(), "Total human crew should be 4");
        assertTrue(p1Ship.getAliensOnBoard().isEmpty(), "No aliens should be on board");
    }

    @Test
    void testPlayerPeeksEventPile_Success_Level2Mode() {
        EventDeckManager mockEdm = mock(EventDeckManager.class);
        constructionManager.setEventDeckManager(mockEdm);
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1)));
        Tile drawnEngine = constructionManager.drawRandomTile(mockPlayer1);
        assertEquals(sampleTile1, drawnEngine);
        Coordinate placeCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        boolean placed = constructionManager.placeTile(mockPlayer1, placeCoord, Orientation.DOWN);
        assertTrue(placed, "Tile placement must succeed for the test setup.");
        assertEquals(2, mockPlayer1.getShip().getComponentMap().size(),
            "Ship should have starter + 1 component.");
        List<Event> peekableEvents = List.of(mock(Event.class));
        when(mockEdm.getPredictablePilesCount()).thenReturn(3);
        when(mockEdm.getPredictablePile(0)).thenReturn(peekableEvents);
        List<Event> result = constructionManager.playerPeeksEventPile(mockPlayer1, 0);
        assertEquals(peekableEvents, result);
        verify(mockEdm).getPredictablePile(0);
    }

    @Test
    void testPlayerPeeksEventPile_InvalidIndex_ThrowsException() {
        EventDeckManager mockEdm = mock(EventDeckManager.class);
        constructionManager.setEventDeckManager(mockEdm);
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1)));
        Tile drawnEngine = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(drawnEngine);
        Coordinate placeCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        boolean placed = constructionManager.placeTile(mockPlayer1, placeCoord, Orientation.DOWN);
        assertTrue(placed, "Tile must be placed to allow peeking.");
        assertEquals(2, mockPlayer1.getShip().getComponentMap().size());
        when(mockEdm.getPredictablePilesCount()).thenReturn(1);
        assertThrows(IllegalArgumentException.class,
            () -> constructionManager.playerPeeksEventPile(mockPlayer1, 1),
            "Should throw IllegalArgumentException for invalid pile index.");
    }

    @Test
    void testDiscardCurrentTile_WhenPlayerFinishedAndConstructionTimeUp_ShouldNotActivelyDiscard() {
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1, sampleTile2)));
        Tile tileInHand = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(tileInHand);
        mockPlayer1.setConstructionFinished(true);
        TestUtils.setInternalState(constructionManager, "constructionTimeOfficiallyUp", true);
        TestUtils.setInternalStateMap(constructionManager.currentTileInHand, mockPlayer1, tileInHand);
        assertTrue(constructionManager.hasTileInHand(mockPlayer1));
        int discardedSizeBefore = constructionManager.getDiscardedFaceUpTiles().size();
        constructionManager.discardCurrentTileToFaceUpPile(mockPlayer1);
        assertEquals(discardedSizeBefore, constructionManager.getDiscardedFaceUpTiles().size(),
            "Discard pile should not change as player already finished and time is up.");
        assertTrue(constructionManager.hasTileInHand(mockPlayer1),
            "Tile should remain in manager's hand map if discard was prevented.");
    }

    @Test
    void testPlaceTile_PlayerFinishedConstruction_ThrowsException() {
        constructionManager.initializeTiles(new ArrayList<>(List.of(sampleTile1, sampleTile2)));
        Tile tileToDraw = constructionManager.drawRandomTile(mockPlayer1);
        assertNotNull(tileToDraw);
        constructionManager.discardCurrentTileToFaceUpPile(mockPlayer1);
        assertFalse(constructionManager.hasTileInHand(mockPlayer1));
        constructionManager.finishConstruction(mockPlayer1);
        assertTrue(mockPlayer1.isConstructionFinished());
        Tile anotherTile = sampleTile2;
        TestUtils.setInternalStateMap(constructionManager.currentTileInHand, mockPlayer1, anotherTile);
        Coordinate placementCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        assertThrows(IllegalStateException.class,
            () -> constructionManager.placeTile(mockPlayer1, placementCoord, Orientation.UP),
            "Should throw when trying to place a tile after finishing construction.");
    }

    @Test
    void testSetupInitialCrewAndAliens_PlayerChoosesAlien() {
        constructionManager.initializeTiles(List.of(sampleTile4));
        Tile drawnCabin = constructionManager.drawRandomTile(mockPlayer1);
        assertEquals(sampleTile4, drawnCabin);
        Coordinate cabinCoord = mockPlayer1.getShip().getBoard().getStarterCabinPosition()
            .getAdjacent(Direction.TOP);
        boolean placed = constructionManager.placeTile(mockPlayer1, cabinCoord, Orientation.UP);
        assertTrue(placed, "Cabin tile placement should succeed.");
        Cabin placedCabinOnShip = (Cabin) mockPlayer1.getShip().getTileAt(cabinCoord);
        assertNotNull(placedCabinOnShip, "Placed cabin should be on the ship.");
        placedCabinOnShip.supportedAlienLifeSupport.add(AlienColor.PURPLE);
        assertTrue(mockPlayer1.getShip().getAliensOnBoard().isEmpty(),
            "Ship should have no aliens initially for this test.");
        assertTrue(placedCabinOnShip.canSupportAlien(AlienColor.PURPLE),
            "Cabin should be able to support PURPLE alien now.");
        lenient().doReturn(AlienColor.PURPLE).when(mockPlayer1).chooseAlienToPlace(
            argThat(list -> list.contains(AlienColor.PURPLE)), eq(placedCabinOnShip));
        constructionManager.setupInitialCrewAndAliens(mockPlayer1);
        Ship p1Ship = mockPlayer1.getShip();
        StarterCabin starterCabin = (StarterCabin) p1Ship
            .getTileAt(mockPlayer1.getShip().getBoard().getStarterCabinPosition());
        assertNotNull(starterCabin);
        assertEquals(2, starterCabin.getHumanCrewMembers(), "Starter cabin humans");
        assertTrue(placedCabinOnShip.hasAlien(), "Placed cabin should have an alien");
        assertEquals(AlienColor.PURPLE, placedCabinOnShip.getAlien(),
            "Placed cabin should have a PURPLE alien");
        assertEquals(0, placedCabinOnShip.getHumanCrewMembers(), "Cabin with alien should have 0 humans");
        assertEquals(1, p1Ship.getAliensOnBoard().size());
        assertTrue(p1Ship.getAliensOnBoard().contains(AlienColor.PURPLE));
        assertEquals(2, p1Ship.getTotalHumanCrew());
    }

    static class TestUtils {
        public static void setInternalState(Object target, String fieldName, Object value) {
            try {
                Field field = target.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new RuntimeException("Failed to set internal state for field " + fieldName
                    + " on " + target.getClass().getName(), e);
            }
        }

        public static <K, V> void setInternalStateMap(Map<K, V> map, K key, V value) {
            map.put(key, value);
        }
    }
}