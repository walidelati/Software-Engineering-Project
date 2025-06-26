package it.polimi.galaxy_trucker.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.ship.Cabin;
import it.polimi.galaxy_trucker.model.ship.Engine;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class PlayerControllerTest {
    @Captor
    ArgumentCaptor<String> stringCaptor;
    @Captor
    ArgumentCaptor<Map<Integer, List<CargoValue>>> mapCaptor;
    private PlayerController playerController;
    @Mock
    private ClientNotifier mockClientNotifier;
    @Mock
    private BoardTemplate mockBoardTemplate;

    @BeforeEach
    void setUp() {
        playerController = new PlayerController("TestPlayer");
        playerController.setClientNotifier(mockClientNotifier);
        lenient().when(mockBoardTemplate.getStarterCabinPosition()).thenReturn(new Coordinate(3, 2));
        lenient().when(mockBoardTemplate.getValidCells())
            .thenReturn(Set.of(new Coordinate(3, 2), new Coordinate(3, 1)));
        playerController.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.BLUE, mockBoardTemplate, 10);
    }

    @Test
    void testToNetworkStateWithShip_IncludesShipDetails() {
        playerController.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.YELLOW, mockBoardTemplate, 15);
        Ship realShip = playerController.getShip();
        Tile testTile = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, "cabin.png");
        boolean placed = realShip.placeTileIfValid(testTile, new Coordinate(3, 1), Orientation.DOWN);
        assertTrue(placed, "The test tile should have been placed successfully for toNetworkStateWithShip test.");
        playerController.setTileInHand(new Engine(0, 0, Orientation.DOWN, Connector.SINGLE, Connector.NONE,
            Connector.NONE, Connector.NONE, false, "engine.png"));
        JsonObject stateWithShip = playerController.toNetworkStateWithShip();
        assertTrue(stateWithShip.has("shipLayoutDetailed"));
        JsonArray shipLayout = stateWithShip.getAsJsonArray("shipLayoutDetailed");
        assertNotNull(shipLayout);
        assertEquals(2, shipLayout.size(), "Should have starter cabin + one placed tile");
        assertTrue(stateWithShip.has("tileInHandDetailed"));
        JsonObject tileInHandJson = stateWithShip.getAsJsonObject("tileInHandDetailed");
        assertNotNull(tileInHandJson);
        assertFalse(tileInHandJson.isJsonNull(), "Tile in hand should not be JSON null");
        assertEquals("ENGINE", tileInHandJson.get("type").getAsString());
        assertTrue(stateWithShip.has("reservedTilesDetailed"));
        assertTrue(stateWithShip.get("reservedTilesDetailed").isJsonArray());
        assertEquals(0, stateWithShip.get("reservedTilesDetailed").getAsJsonArray().size());
    }

    @Test
    void testToNetworkState_BasicInfo() {
        playerController.initializeForNewFlight(GameMode.TEST_FLIGHT, PlayerColor.RED, mockBoardTemplate, 10);
        assertNull(playerController.getTileInHand(), "Player should have no tile in hand after initialization.");
        JsonObject state = playerController.toNetworkState();
        assertEquals("TestPlayer", state.get("name").getAsString());
        assertEquals("RED", state.get("color").getAsString());
        assertEquals(0, state.get("flightPosition").getAsInt());
        assertEquals(10, state.get("credits").getAsInt());
        assertTrue(state.has("tileInHandType"), "state should have tileInHandType field");
        JsonElement tileInHandTypeElement = state.get("tileInHandType");
        assertNotNull(tileInHandTypeElement, "tileInHandType element should exist.");
        assertTrue(tileInHandTypeElement.isJsonNull(), "tileInHandType should be JsonNull when no tile is in hand");
    }

    @Test
    void testChooseToUseBattery_ClientRespondsTrue() {
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveBooleanChoice(contextId, true);
            return null;
        }).when(mockClientNotifier).requestBooleanChoice(eq("TestPlayer"), anyString(), anyString(), anyString());
        Tile mockTile = mock(Tile.class);
        when(mockTile.getType()).thenReturn(TileType.ENGINE);
        when(mockTile.getImage()).thenReturn("some_image.png");
        boolean result = playerController.chooseToUseBattery("Use battery?", mockTile);
        assertTrue(result);
        verify(mockClientNotifier).requestBooleanChoice(eq("TestPlayer"), anyString(), eq("Use battery?"),
            eq(TileType.ENGINE.toString() + "_some_image.png"));
    }

    @Test
    void testChooseToUseBattery_ClientRespondsFalse() {
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveBooleanChoice(contextId, false);
            return null;
        }).when(mockClientNotifier).requestBooleanChoice(eq("TestPlayer"), anyString(), anyString(), anyString());
        Tile mockTile = mock(Tile.class);
        when(mockTile.getType()).thenReturn(TileType.CANNON);
        when(mockTile.getImage()).thenReturn("cannon.png");
        boolean result = playerController.chooseToUseBattery("Use battery for cannon?", mockTile);
        assertFalse(result);
        verify(mockClientNotifier).requestBooleanChoice(eq("TestPlayer"), anyString(), eq("Use battery for cannon?"),
            eq(TileType.CANNON.toString() + "_cannon.png"));
    }

    @Test
    void testChooseToUseBattery_TimeoutDefaultsToTrue_WhenNotifierDoesNotRespond() {
        Tile mockTile = mock(Tile.class);
        when(mockTile.getType()).thenReturn(TileType.SHIELD);
        when(mockTile.getImage()).thenReturn("shield.png");
        ClientNotifier nonResponsiveNotifier = new ClientNotifier() {
            @Override
            public void requestBooleanChoice(String p, String c, String pr, String t) {
            }

            @Override
            public void requestAlienChoice(String p, String c, String pr, List<String> a, String tc) {
            }

            @Override
            public void requestPlanetChoice(String p, String c, String pr, Map<Integer, List<CargoValue>> po) {
            }

            @Override
            public void requestCargoChoice(String p, String c, String pr, List<CargoValue> ac, int m) {
            }
        };
        playerController.setClientNotifier(nonResponsiveNotifier);
        boolean result = playerController.chooseToUseBattery("Use battery for shield (timeout test)?", mockTile);
        assertTrue(result, "Should default to true on simulated timeout/no response.");
    }

    @Test
    void testInitializeForNewFlight() {
        playerController.initializeForNewFlight(GameMode.LEVEL_2, PlayerColor.GREEN, mockBoardTemplate, 5);
        assertEquals("TestPlayer", playerController.getName());
        assertEquals(PlayerColor.GREEN, playerController.getPlayerColor());
        assertEquals(GameMode.LEVEL_2, playerController.getGameMode());
        assertNotNull(playerController.getShip());
        assertEquals(5, playerController.getCurrentFlightScore().getInitialCredits());
        assertEquals(5, playerController.getShip().getCredits());
        assertFalse(playerController.isConstructionFinished());
        assertFalse(playerController.isEliminated());
        assertFalse(playerController.hasRetiredEarly());
        assertEquals(0, playerController.getFlightPosition());
        assertNull(playerController.getTileInHand());
        assertTrue(playerController.getReservedTiles().isEmpty());
    }

    @Test
    void testChooseAlienToPlace_ClientSelectsAlien() {
        Cabin mockCabin = mock(Cabin.class);
        List<AlienColor> availableAliens = List.of(AlienColor.PURPLE, AlienColor.BROWN);
        List<String> alienNames = List.of("PURPLE", "BROWN");
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveAlienChoice(contextId, "PURPLE");
            return null;
        }).when(mockClientNotifier).requestAlienChoice(eq("TestPlayer"), anyString(), anyString(), eq(alienNames),
            anyString());
        AlienColor chosen = playerController.chooseAlienToPlace(availableAliens, mockCabin);
        assertEquals(AlienColor.PURPLE, chosen);
        verify(mockClientNotifier).requestAlienChoice(eq("TestPlayer"), anyString(), anyString(), eq(alienNames),
            anyString());
    }

    @Test
    void testChooseAlienToPlace_ClientSelectsNull() {
        Cabin mockCabin = mock(Cabin.class);
        List<AlienColor> availableAliens = List.of(AlienColor.PURPLE);
        List<String> alienNames = List.of("PURPLE");
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveAlienChoice(contextId, null);
            return null;
        }).when(mockClientNotifier).requestAlienChoice(eq("TestPlayer"), anyString(), anyString(), eq(alienNames),
            anyString());
        AlienColor chosen = playerController.chooseAlienToPlace(availableAliens, mockCabin);
        assertNull(chosen);
    }

    @Test
    void testChoosePlanetToLandOn_ClientSelectsPlanet() {
        Map<Integer, List<CargoValue>> planetOptions = Map.of(1, List.of(CargoValue.RED), 2, List.of(CargoValue.BLUE));
        List<Integer> availablePlanetIds = List.of(1, 2);
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolvePlanetChoice(contextId, 1);
            return null;
        }).when(mockClientNotifier).requestPlanetChoice(eq("TestPlayer"), anyString(), anyString(), eq(planetOptions));
        int chosenPlanet = playerController.choosePlanetToLandOn(availablePlanetIds, planetOptions);
        assertEquals(1, chosenPlanet);
        verify(mockClientNotifier).requestPlanetChoice(eq("TestPlayer"), anyString(), anyString(), mapCaptor.capture());
        assertEquals(planetOptions, mapCaptor.getValue());
    }

    @Test
    void testChooseCargoToLoad_ClientSelectsCargo() {
        List<CargoValue> availableCargo = List.of(CargoValue.RED, CargoValue.BLUE, CargoValue.GREEN);
        int maxCanLoad = 2;
        List<String> expectedCargoChoiceStr = List.of("RED", "BLUE");
        List<CargoValue> expectedCargoChoiceEnum = List.of(CargoValue.RED, CargoValue.BLUE);
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveCargoChoice(contextId, expectedCargoChoiceStr);
            return null;
        }).when(mockClientNotifier).requestCargoChoice(eq("TestPlayer"), anyString(), anyString(), eq(availableCargo),
            eq(maxCanLoad));
        List<CargoValue> chosenCargo = playerController.chooseCargoToLoad(availableCargo, maxCanLoad);
        assertEquals(expectedCargoChoiceEnum, chosenCargo);
        verify(mockClientNotifier).requestCargoChoice(eq("TestPlayer"), anyString(), anyString(), eq(availableCargo),
            eq(maxCanLoad));
    }

    @Test
    void testChooseCargoToLoad_ClientSelectsTooMany_IsTruncated() {
        List<CargoValue> availableCargo = List.of(CargoValue.RED, CargoValue.BLUE, CargoValue.GREEN);
        int maxCanLoad = 1;
        List<String> clientAttemptedChoiceStr = List.of("RED", "BLUE");
        List<CargoValue> expectedTruncatedChoiceEnum = List.of(CargoValue.RED);
        doAnswer(invocation -> {
            String contextId = invocation.getArgument(1);
            playerController.resolveCargoChoice(contextId, clientAttemptedChoiceStr);
            return null;
        }).when(mockClientNotifier).requestCargoChoice(eq("TestPlayer"), anyString(), anyString(), eq(availableCargo),
            eq(maxCanLoad));
        List<CargoValue> chosenCargo = playerController.chooseCargoToLoad(availableCargo, maxCanLoad);
        assertEquals(expectedTruncatedChoiceEnum, chosenCargo, "Chosen cargo should be truncated to maxCanLoad");
    }

    @Test
    void testAdvancePosition() {
        assertEquals(0, playerController.getFlightPosition());
        playerController.advancePosition(5);
        assertEquals(5, playerController.getFlightPosition());
        playerController.advancePosition(-2);
        assertEquals(3, playerController.getFlightPosition());
    }

    @Test
    void testSetEliminated() {
        assertFalse(playerController.isEliminated());
        assertFalse(playerController.hasRetiredEarly());
        playerController.setEliminated(true);
        assertTrue(playerController.isEliminated());
        assertTrue(playerController.hasRetiredEarly(), "Retiring early should be true if eliminated");
        assertTrue(playerController.getCurrentFlightScore().isShipDestroyedOrRetired());
        assertTrue(playerController.getCurrentFlightScore().didRetireEarly());
    }
}