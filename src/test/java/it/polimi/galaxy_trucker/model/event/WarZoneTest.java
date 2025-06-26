package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.ship.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.anyList;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class WarZoneTest {
    @Mock
    private FlightPhaseManager mockManager;
    @Mock
    private GameController mockGameController;
    @Spy
    private PlayerController mockP1 = new PlayerController("P1");
    @Spy
    private PlayerController mockP2 = new PlayerController("P2");
    @Spy
    private PlayerController mockP3 = new PlayerController("P3");
    @Mock
    private Ship mockShipP1;
    @Mock
    private Ship mockShipP2;
    @Mock
    private Ship mockShipP3;
    @Mock
    private BoardTemplate mockBoard;
    private List<PlayerController> players;
    private WarZone event;
    private Map<String, Object> defaultWarZoneData;
    private MockedStatic<FlightPhaseManager> mockedStaticFPM;

    @BeforeEach
    void setUp() {
        players = new ArrayList<>(List.of(mockP1, mockP2, mockP3));
        lenient().when(mockP1.getShip()).thenReturn(mockShipP1);
        lenient().when(mockP1.isEliminated()).thenReturn(false);
        lenient().when(mockP1.getName()).thenReturn("P1");
        lenient().when(mockP1.getGameController()).thenReturn(mockGameController);
        lenient().when(mockShipP1.getBoard()).thenReturn(mockBoard);
        lenient().when(mockP2.getShip()).thenReturn(mockShipP2);
        lenient().when(mockP2.isEliminated()).thenReturn(false);
        lenient().when(mockP2.getName()).thenReturn("P2");
        lenient().when(mockP2.getGameController()).thenReturn(mockGameController);
        lenient().when(mockShipP2.getBoard()).thenReturn(mockBoard);
        lenient().when(mockP3.getShip()).thenReturn(mockShipP3);
        lenient().when(mockP3.isEliminated()).thenReturn(false);
        lenient().when(mockP3.getName()).thenReturn("P3");
        lenient().when(mockP3.getGameController()).thenReturn(mockGameController);
        lenient().when(mockShipP3.getBoard()).thenReturn(mockBoard);
        Map<String, Object> cannonadeLight = Map.of("type", "light", "direction", "TOP");
        Map<String, Object> cannonadeHeavy = Map.of("type", "heavy", "direction", "BOTTOM");
        List<Map<String, Object>> cannonadesList = List.of(cannonadeLight, cannonadeHeavy);
        defaultWarZoneData = new HashMap<>(Map.of("nameImage", "warzone_default.png", "leastCrewLosesDays", 3,
            "leastEnginePowerLosesCrew", 2, "leastFirepowerSuffersCannonades", cannonadesList));
        event = new WarZone(defaultWarZoneData);
        lenient().when(mockManager.getMode()).thenReturn(GameMode.LEVEL_2);
        lenient().when(mockManager.getGameController()).thenReturn(mockGameController);
        lenient().when(mockManager.getPlayersByFlightOrder()).thenReturn(players);
        lenient().when(mockManager.getPlayersByFlightOrder(anyList())).thenAnswer(invocation -> {
            List<PlayerController> list = new ArrayList<>(invocation.getArgument(0));
            list.sort(Comparator.comparingInt(PlayerController::getFlightPosition).reversed()
                .thenComparing(p -> players.indexOf(p)));
            return list;
        });
        lenient().when(mockManager.rollForCombatImpact(anyInt())).thenReturn(0);
        lenient().doReturn(true).when(mockP1).chooseToUseBattery(anyString(), any(Tile.class));
        lenient().doReturn(true).when(mockP2).chooseToUseBattery(anyString(), any(Tile.class));
        lenient().doReturn(true).when(mockP3).chooseToUseBattery(anyString(), any(Tile.class));
        lenient().when(mockShipP1.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        lenient().when(mockShipP2.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        lenient().when(mockShipP3.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        mockedStaticFPM = mockStatic(FlightPhaseManager.class);
        mockedStaticFPM.when(() -> FlightPhaseManager.checkPlayerShipIntegrity(any(PlayerController.class)))
            .thenAnswer(invocation -> null);
    }

    @AfterEach
    void tearDown() {
        if (mockedStaticFPM != null) {
            mockedStaticFPM.close();
        }
    }

    @Test
    void constructor_ParsesDataCorrectly() {
        assertEquals("warzone_default.png", event.getNameImage());
    }

    @Test
    void constructor_HandlesMissingCannonadeData_UsesDefaults() {
        Map<String, Object> data = new HashMap<>(Map.of("nameImage", "warzone_no_cannonades.png", "leastCrewLosesDays",
            1, "leastEnginePowerLosesCrew", 1));
        WarZone warzoneNoCannonades = new WarZone(data);
        assertNotNull(warzoneNoCannonades);
    }

    @Test
    void triggerEvent_NoActivePlayers_DoesNothing() {
        when(mockP1.isEliminated()).thenReturn(true);
        when(mockP2.isEliminated()).thenReturn(true);
        when(mockP3.isEliminated()).thenReturn(true);
        event.triggerEvent(players, mockManager);
        verify(mockP1, never()).advancePosition(anyInt());
        verify(mockShipP1, never()).tryRemoveCrew(anyInt(), any());
    }

    @Test
    void triggerEvent_LeastCrewPenalty_SinglePlayerAffected() {
        when(mockShipP1.getTotalCrew()).thenReturn(2);
        when(mockShipP2.getTotalCrew()).thenReturn(5);
        when(mockShipP3.getTotalCrew()).thenReturn(5);
        when(mockManager.getPlayersByFlightOrder(anyList())).thenReturn(List.of(mockP1, mockP2, mockP3));
        when(mockShipP1.getEngines()).thenReturn(Collections.emptyList());
        when(mockShipP1.getCannons()).thenReturn(Collections.emptyList());
        Engine engineP2 = mock(Engine.class);
        when(mockShipP2.getEngines()).thenReturn(List.of(engineP2));
        when(engineP2.getActualThrust(anyBoolean())).thenReturn(1);
        Cannon cannonP2 = mock(Cannon.class);
        when(mockShipP2.getCannons()).thenReturn(List.of(cannonP2));
        when(cannonP2.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(1.0);
        event.triggerEvent(players, mockManager);
        verify(mockP1).advancePosition(-3);
        verify(mockGameController, times(3)).broadcastPlayerState(mockP1);
    }

    @Test
    void triggerEvent_LeastCrewPenalty_TieResolvedByFlightOrder() {
        when(mockP1.getFlightPosition()).thenReturn(10);
        when(mockP2.getFlightPosition()).thenReturn(5);
        when(mockShipP1.getTotalCrew()).thenReturn(3);
        when(mockShipP2.getTotalCrew()).thenReturn(3);
        when(mockShipP3.getTotalCrew()).thenReturn(5);
        when(mockManager.getPlayersByFlightOrder(anyList())).thenReturn(List.of(mockP1, mockP2, mockP3));
        when(mockShipP1.getEngines()).thenReturn(Collections.emptyList());
        when(mockShipP1.getCannons()).thenReturn(Collections.emptyList());
        Engine engineP2 = mock(Engine.class);
        when(mockShipP2.getEngines()).thenReturn(List.of(engineP2));
        when(engineP2.getActualThrust(anyBoolean())).thenReturn(1);
        Cannon cannonP2 = mock(Cannon.class);
        when(mockShipP2.getCannons()).thenReturn(List.of(cannonP2));
        when(cannonP2.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(1.0);
        event.triggerEvent(players, mockManager);
        verify(mockP1).advancePosition(-3);
        verify(mockGameController, times(3)).broadcastPlayerState(mockP1);
    }

    @Test
    void triggerEvent_LeastEnginePowerPenalty_SinglePlayerAffected() {
        when(mockShipP3.getEngines()).thenReturn(Collections.emptyList());
        when(mockShipP3.hasAlienBoostingThrust()).thenReturn(false);
        Engine engineP1 = mock(Engine.class);
        when(mockShipP1.getEngines()).thenReturn(List.of(engineP1));
        when(engineP1.getActualThrust(anyBoolean())).thenReturn(1);
        when(mockShipP3.getTotalCrew()).thenReturn(10);
        when(mockShipP1.getTotalCrew()).thenReturn(10);
        when(mockShipP2.getTotalCrew()).thenReturn(10);
        Cannon cannonP3 = mock(Cannon.class);
        when(mockShipP3.getCannons()).thenReturn(List.of(cannonP3));
        when(cannonP3.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(1.0);
        event.triggerEvent(players, mockManager);
    }

    @Test
    void triggerEvent_LeastFirepowerPenalty_SinglePlayerAffected_NoShields() {
        when(mockShipP1.getTotalCrew()).thenReturn(0);
        when(mockShipP1.getEngines()).thenReturn(Collections.emptyList());
        when(mockShipP1.getCannons()).thenReturn(Collections.emptyList());
        when(mockShipP1.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockShipP1.getShields()).thenReturn(Collections.emptyList());
        when(mockShipP2.getTotalCrew()).thenReturn(5);
        Engine engineP2 = mock(Engine.class);
        when(mockShipP2.getEngines()).thenReturn(List.of(engineP2));
        when(engineP2.getActualThrust(anyBoolean())).thenReturn(1);
        Cannon cannonP2 = mock(Cannon.class);
        when(mockShipP2.getCannons()).thenReturn(List.of(cannonP2));
        doReturn(true).when(mockP2).chooseToUseBattery(anyString(), eq(cannonP2));
        when(mockShipP2.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        when(cannonP2.getActualFirepower(true, Direction.TOP)).thenReturn(5.0);
        when(mockShipP2.hasAlienBoostingFirepower()).thenReturn(false);
        Tile mockHitTile = mock(Tile.class);
        when(mockHitTile.getType()).thenReturn(TileType.CABIN);
        Coordinate impactCoordTop = new Coordinate(0, 0);
        Coordinate impactCoordBottom = new Coordinate(0, Ship.GRID_HEIGHT - 1);
        when(mockShipP1.getTileAt(impactCoordTop)).thenReturn(mockHitTile);
        when(mockShipP1.getTileAt(impactCoordBottom)).thenReturn(mockHitTile);
        when(mockManager.getPlayersByFlightOrder(anyList())).thenReturn(List.of(mockP1, mockP2, mockP3));
        event.triggerEvent(players, mockManager);
        verify(mockP1).advancePosition(-3);
        verify(mockShipP1).tryRemoveCrew(2, mockP1);
        verify(mockShipP1, times(1)).destroyTile(impactCoordTop);
        verify(mockShipP1, times(1)).destroyTile(impactCoordBottom);
        verify(mockGameController, times(3)).broadcastPlayerState(mockP1);
    }

    @Test
    void triggerEvent_LeastFirepowerPenalty_LightCannonade_DefendedByShield() {
        when(mockShipP1.getCannons()).thenReturn(Collections.emptyList());
        Shield mockShield = mock(Shield.class);
        when(mockShipP1.getShields()).thenReturn(List.of(mockShield));
        when(mockShield.getProtectedSides()).thenReturn(Set.of(Direction.TOP));
        when(mockShipP1.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        Cannon cannonP2 = mock(Cannon.class);
        when(mockShipP2.getCannons()).thenReturn(List.of(cannonP2));
        when(cannonP2.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(5.0);
        Tile mockHitTileTop = mock(Tile.class);
        when(mockHitTileTop.getType()).thenReturn(TileType.ENGINE);
        Tile mockHitTileBottom = mock(Tile.class);
        when(mockHitTileBottom.getType()).thenReturn(TileType.ENGINE);
        Coordinate impactCoordTop = new Coordinate(0, 0);
        Coordinate impactCoordBottom = new Coordinate(0, Ship.GRID_HEIGHT - 1);
        when(mockShipP1.getTileAt(impactCoordTop)).thenReturn(mockHitTileTop);
        when(mockShipP1.getTileAt(impactCoordBottom)).thenReturn(mockHitTileBottom);
        event.triggerEvent(players, mockManager);
        verify(mockShipP1, never()).destroyTile(impactCoordTop);
    }

    @Test
    void triggerEvent_PlayerEliminatedMidEvent_StopsPenaltiesForThatPlayer() {
        when(mockShipP1.getTotalCrew()).thenReturn(1);
        when(mockShipP2.getTotalCrew()).thenReturn(5);
        when(mockShipP3.getTotalCrew()).thenReturn(5);
        when(mockShipP1.getEngines()).thenReturn(Collections.emptyList());
        when(mockShipP1.getCannons()).thenReturn(Collections.emptyList());
        Engine engineP2 = mock(Engine.class);
        when(mockShipP2.getEngines()).thenReturn(List.of(engineP2));
        when(engineP2.getActualThrust(anyBoolean())).thenReturn(1);
        Cannon cannonP2 = mock(Cannon.class);
        when(mockShipP2.getCannons()).thenReturn(List.of(cannonP2));
        when(cannonP2.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(1.0);
        when(mockP1.isEliminated()).thenReturn(false).thenReturn(true);
        event.triggerEvent(players, mockManager);
        verify(mockShipP1, never()).tryRemoveCrew(anyInt(), eq(mockP1));
        verify(mockShipP1, never()).destroyTile(any(Coordinate.class));
    }
}