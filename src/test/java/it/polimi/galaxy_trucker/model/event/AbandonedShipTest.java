package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AbandonedShipTest {
    @Mock
    PlayerController mockPlayer;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip;
    @Mock
    GameController mockGameController;

    @Test
    void constructor_ParsesDataCorrectly() {
        Map<String, Object> data = Map.of("nameImage", "abs.png", "requiredCrew", 3, "creditReward", 100, "daysLost",
            2);
        AbandonedShip event = new AbandonedShip(data);
        assertEquals("abs.png", event.getNameImage());
    }

    @Test
    void constructor_ParsesDataWithNumberWinFallback() {
        Map<String, Object> data = Map.of("nameImage", "abs2.png", "requiredCrew", 4, "numberWin", 50, "daysLost", 1);
        AbandonedShip event = new AbandonedShip(data);
        assertEquals("abs2.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayerTakesOpportunity() {
        Map<String, Object> data = Map.of("nameImage", "abs.png", "requiredCrew", 3, "creditReward", 100, "daysLost",
            2);
        AbandonedShip event = new AbandonedShip(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getTotalCrew()).thenReturn(4);
        when(mockPlayer.chooseToUseAbandonedShipOpportunity(3, 100, 2)).thenReturn(true);
        when(mockShip.tryRemoveCrew(3, mockPlayer)).thenReturn(true);
        lenient().when(mockManager.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).tryRemoveCrew(3, mockPlayer);
        verify(mockShip).addCredits(100);
        verify(mockPlayer).advancePosition(-2);
        verify(mockManager).getGameController();
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }

    @Test
    void triggerEvent_PlayerDeclinesOpportunity() {
        Map<String, Object> data = Map.of("requiredCrew", 3, "creditReward", 100, "daysLost", 2);
        AbandonedShip event = new AbandonedShip(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getTotalCrew()).thenReturn(4);
        when(mockPlayer.chooseToUseAbandonedShipOpportunity(3, 100, 2)).thenReturn(false);
        lenient().when(mockManager.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).tryRemoveCrew(anyInt(), any(PlayerController.class));
        verify(mockShip, never()).addCredits(anyInt());
        verify(mockPlayer, never()).advancePosition(anyInt());
        verify(mockManager, never()).getGameController();
    }

    @Test
    void triggerEvent_NotEnoughCrew() {
        Map<String, Object> data = Map.of("requiredCrew", 5, "creditReward", 100, "daysLost", 2);
        AbandonedShip event = new AbandonedShip(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getTotalCrew()).thenReturn(2);
        lenient().when(mockManager.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockPlayer, never()).chooseToUseAbandonedShipOpportunity(anyInt(), anyInt(), anyInt());
        verify(mockShip, never()).tryRemoveCrew(anyInt(), any(PlayerController.class));
        verify(mockManager, never()).getGameController();
    }
}