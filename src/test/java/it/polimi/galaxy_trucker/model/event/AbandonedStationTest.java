package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AbandonedStationTest {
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
        Map<String, Object> data = Map.of("nameImage", "as.png", "requiredCrew", 5, "cargoReward",
            List.of("RED", "BLUE"), "daysLost", 1);
        AbandonedStation event = new AbandonedStation(data);
        assertEquals("as.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayerTakesOpportunity_HasSpace() {
        List<String> cargoRewardStrings = List.of("GREEN", "YELLOW");
        List<CargoValue> cargoRewardValues = List.of(CargoValue.GREEN, CargoValue.YELLOW);
        Map<String, Object> data = Map.of("nameImage", "as.png", "requiredCrew", 2, "cargoReward", cargoRewardStrings,
            "daysLost", 1);
        AbandonedStation event = new AbandonedStation(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getTotalCrew()).thenReturn(3);
        when(mockPlayer.chooseToUseAbandonedStationOpportunity(2, cargoRewardValues, 1)).thenReturn(true);
        when(mockShip.hasSpaceForCargo(cargoRewardValues)).thenReturn(true);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).addCargo(CargoValue.GREEN);
        verify(mockShip).addCargo(CargoValue.YELLOW);
        verify(mockPlayer).advancePosition(-1);
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }

    @Test
    void triggerEvent_PlayerTakesOpportunity_NoSpace() {
        List<String> cargoRewardStrings = List.of("RED");
        List<CargoValue> cargoRewardValues = List.of(CargoValue.RED);
        Map<String, Object> data = Map.of("requiredCrew", 2, "cargoReward", cargoRewardStrings, "daysLost", 1);
        AbandonedStation event = new AbandonedStation(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockShip.getTotalCrew()).thenReturn(3);
        when(mockPlayer.chooseToUseAbandonedStationOpportunity(2, cargoRewardValues, 1)).thenReturn(true);
        when(mockShip.hasSpaceForCargo(cargoRewardValues)).thenReturn(false);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).addCargo(any(CargoValue.class));
        verify(mockPlayer).advancePosition(-1);
    }
}