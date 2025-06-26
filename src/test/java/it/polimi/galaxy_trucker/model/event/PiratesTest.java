package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.anyBoolean;

@ExtendWith(MockitoExtension.class)
public class PiratesTest {
    @Mock
    PlayerController mockPlayer;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip;
    @Mock
    BoardTemplate mockBoardTemplate;
    @Mock
    GameController mockGameController;

    @Test
    void constructor_ParsesDataCorrectly() {
        Map<String, Object> cannonadeData1 = new HashMap<>();
        cannonadeData1.put("damageValue", 4);
        cannonadeData1.put("direction", "TOP");
        Map<String, Object> cannonadeData2 = new HashMap<>();
        cannonadeData2.put("damageValue", 3);
        cannonadeData2.put("direction", "LEFT");
        List<Map<String, Object>> cannonades = List.of(cannonadeData1, cannonadeData2);
        Map<String, Object> data = Map.of("nameImage", "pirates.png", "requiredFirepower", 7, "creditRewardOnWin", 50,
            "daysLostOnWin", 3, "enemyCannonadesOnLoss", cannonades);
        Pirates event = new Pirates(data);
        assertEquals("pirates.png", event.getNameImage());
    }

    @Test
    void constructor_ParsesCreditRewardFallback() {
        Map<String, Object> data = Map.of("nameImage", "pirates_fallback.png", "requiredFirepower", 5, "creditReward",
            25, "daysLostOnWin", 1, "enemyCannonadesOnLoss", Collections.emptyList());
        Pirates event = new Pirates(data);
        assertEquals("pirates_fallback.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayerWins_TakesReward() {
        Map<String, Object> data = Map.of("nameImage", "pirates.png", "requiredFirepower", 5, "creditRewardOnWin", 50,
            "daysLostOnWin", 2, "enemyCannonadesOnLoss", Collections.emptyList());
        Pirates event = new Pirates(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockManager.getMode()).thenReturn(GameMode.TEST_FLIGHT);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        Cannon mockCannon = mock(Cannon.class);
        when(mockShip.getCannons()).thenReturn(List.of(mockCannon));
        when(mockCannon.isDouble()).thenReturn(false);
        when(mockCannon.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(6.0);
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockPlayer.chooseToTakePirateReward(anyString())).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).addCredits(50);
        verify(mockPlayer).advancePosition(-2);
        verify(mockManager).getGameController();
        verify(mockGameController).broadcastPlayerState(mockPlayer);
        verify(mockShip, never()).destroyTile(any(Coordinate.class));
    }

    @Test
    void triggerEvent_PlayerLoses_TakesDamage() {
        Map<String, Object> cannonadeData = Map.of("damageValue", 3, "direction", "TOP");
        List<Map<String, Object>> cannonades = List.of(cannonadeData);
        Map<String, Object> data = Map.of("nameImage", "pirates_lose.png", "requiredFirepower", 8, "creditRewardOnWin",
            50, "daysLostOnWin", 2, "enemyCannonadesOnLoss", cannonades);
        Pirates event = new Pirates(data);
        Tile mockHitTile = mock(Tile.class);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getBoard()).thenReturn(mockBoardTemplate);
        when(mockManager.getMode()).thenReturn(GameMode.TEST_FLIGHT);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        when(mockShip.getCannons()).thenReturn(Collections.emptyList());
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockManager.rollForCombatImpact(anyInt())).thenReturn(2);
        Coordinate expectedImpactCoord = new Coordinate(2, 0);
        when(mockShip.getTileAt(expectedImpactCoord)).thenReturn(mockHitTile);
        when(mockShip.getShields()).thenReturn(Collections.emptyList());
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).addCredits(anyInt());
        verify(mockShip).destroyTile(expectedImpactCoord);
        verify(mockManager).getGameController();
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }
}