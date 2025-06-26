package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Shield;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MeteorShowerTest {
    @Mock
    PlayerController mockPlayer;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip;
    @Mock
    Tile mockHitTile;
    @Mock
    BoardTemplate mockBoardTemplate;
    @Mock
    GameController mockGameControllerInstance;

    @Test
    void constructor_ParsesDirectionsAndSizes() {
        Map<String, Object> data = new HashMap<>();
        data.put("nameImage", "test_meteor.png");
        data.put("direction", List.of("TOP", "LEFT", "BOTTOM"));
        List<Object> sizesObj = new ArrayList<>();
        sizesObj.add(1);
        sizesObj.add("2");
        sizesObj.add(1.0);
        data.put("size", sizesObj);
        MeteorShower event = new MeteorShower(data);
        assertEquals("test_meteor.png", event.getNameImage());
        assertNotNull(event);
    }

    @Test
    void constructor_MismatchedDirectionsSizes_ParsesMinCount() {
        Map<String, Object> data = new HashMap<>();
        data.put("nameImage", "mismatch.png");
        data.put("direction", List.of("TOP", "LEFT", "RIGHT"));
        data.put("size", List.of(1, 2));
        MeteorShower event = new MeteorShower(data);
        assertNotNull(event);
    }

    @Test
    void constructor_InvalidSizeFormat_ThrowsException() {
        Map<String, Object> data = new HashMap<>();
        data.put("nameImage", "invalid_size.png");
        data.put("direction", List.of("TOP"));
        data.put("size", List.of("not_a_number"));
        assertThrows(IllegalArgumentException.class, () -> new MeteorShower(data));
    }

    @Test
    void triggerEvent_SmallMeteor_HitsExposed_NoShield_DestroysTile() {
        Map<String, Object> data = Map.of("nameImage", "small_meteor.png", "direction", List.of("TOP"), "size", List.of(1));
        MeteorShower event = new MeteorShower(data);
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockPlayer.getGameController()).thenReturn(mockGameControllerInstance);
        when(mockShip.getBoard()).thenReturn(mockBoardTemplate);
        when(mockManager.rollForMeteorImpact(anyInt())).thenReturn(3);
        Coordinate impactCoord = new Coordinate(3, 0);
        when(mockBoardTemplate.getWidth()).thenReturn(7);
        when(mockShip.getTileAt(impactCoord)).thenReturn(mockHitTile);
        when(mockHitTile.getType()).thenReturn(TileType.CABIN);
        when(mockShip.isConnectorExposedAt(impactCoord, Direction.BOTTOM)).thenReturn(true);
        when(mockShip.getShields()).thenReturn(new ArrayList<>());
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).destroyTile(impactCoord);
    }

    @Test
    void triggerEvent_SmallMeteor_HitsExposed_UsesShield_SavesTile() {
        Map<String, Object> data = Map.of("nameImage", "small_meteor_shield.png", "direction", List.of("TOP"), "size", List.of(1));
        MeteorShower event = new MeteorShower(data);
        Shield mockShield = mock(Shield.class);
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockPlayer.getGameController()).thenReturn(mockGameControllerInstance);
        when(mockShip.getBoard()).thenReturn(mockBoardTemplate);
        when(mockManager.rollForMeteorImpact(anyInt())).thenReturn(3);
        Coordinate impactCoord = new Coordinate(3, 0);
        when(mockShip.getTileAt(impactCoord)).thenReturn(mockHitTile);
        when(mockHitTile.getType()).thenReturn(TileType.ENGINE);
        when(mockShield.getImage()).thenReturn("shield_image.png");
        when(mockShip.isConnectorExposedAt(impactCoord, Direction.BOTTOM)).thenReturn(true);
        when(mockShip.getShields()).thenReturn(List.of(mockShield));
        when(mockShield.getProtectedSides()).thenReturn(Set.of(Direction.TOP));
        when(mockPlayer.chooseToUseBattery(anyString(), eq(mockShield))).thenReturn(true);
        when(mockShip.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).destroyTile(impactCoord);
        verify(mockShip).tryConsumeBatteryFromShipWidePool();
    }

    @Test
    void triggerEvent_LargeMeteor_NoCannon_DestroysTile() {
        Map<String, Object> data = Map.of("nameImage", "large_meteor.png", "direction", List.of("TOP"), "size", List.of(2));
        MeteorShower event = new MeteorShower(data);
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockPlayer.getGameController()).thenReturn(mockGameControllerInstance);
        when(mockShip.getBoard()).thenReturn(mockBoardTemplate);
        when(mockManager.rollForMeteorImpact(anyInt())).thenReturn(3);
        Coordinate impactCoord = new Coordinate(3, 0);
        when(mockShip.getTileAt(impactCoord)).thenReturn(mockHitTile);
        when(mockHitTile.getType()).thenReturn(TileType.CARGOHOLD);
        when(mockShip.getCannons()).thenReturn(new ArrayList<>());
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).destroyTile(impactCoord);
    }

    @Test
    void triggerEvent_LargeMeteor_ShotByCannon_SavesTile() {
        Map<String, Object> data = Map.of("nameImage", "large_meteor_cannon.png", "direction", List.of("TOP"), "size", List.of(2));
        MeteorShower event = new MeteorShower(data);
        Cannon mockCannon = mock(Cannon.class);
        Coordinate cannonCoord = new Coordinate(3, 2);
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockPlayer.getGameController()).thenReturn(mockGameControllerInstance);
        when(mockShip.getBoard()).thenReturn(mockBoardTemplate);
        when(mockManager.rollForMeteorImpact(anyInt())).thenReturn(3);
        Coordinate impactCoord = new Coordinate(3, 0);
        when(mockShip.getTileAt(impactCoord)).thenReturn(mockHitTile);
        when(mockHitTile.getType()).thenReturn(TileType.SHIELD);
        when(mockShip.getCannons()).thenReturn(List.of(mockCannon));
        when(mockCannon.getFireDirection()).thenReturn(Direction.TOP);
        when(mockShip.getCoordinateOf(mockCannon)).thenReturn(cannonCoord);
        when(mockShip.canActivateCannon(mockPlayer, mockCannon)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).destroyTile(impactCoord);
        verify(mockShip).canActivateCannon(mockPlayer, mockCannon);
    }
}