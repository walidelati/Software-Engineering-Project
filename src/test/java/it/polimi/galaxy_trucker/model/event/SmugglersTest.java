package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SmugglersTest {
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
        Map<String, Object> data = Map.of("nameImage", "smugglers.png", "requiredFirepower", 4, "cargoLostOnDefeat", 2,
            "cargoRewardOnWin", List.of("RED", "YELLOW"), "daysLostOnWin", 1);
        Smugglers event = new Smugglers(data);
        assertEquals("smugglers.png", event.getNameImage());
    }

    @Test
    void constructor_ParsesCargoRewardFallback() {
        Map<String, Object> data = Map.of("nameImage", "smugglers_fallback.png", "requiredFirepower", 3,
            "cargoLostOnDefeat", 1, "cargoReward", List.of("BLUE"), "daysLost", 1);
        Smugglers event = new Smugglers(data);
        assertEquals("smugglers_fallback.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayerWins_TakesCargoReward() {
        List<String> rewardStrings = List.of("GREEN");
        List<CargoValue> rewardValues = List.of(CargoValue.GREEN);
        Map<String, Object> data = Map.of("nameImage", "smugglers.png", "requiredFirepower", 3, "cargoLostOnDefeat", 1,
            "cargoRewardOnWin", rewardStrings, "daysLostOnWin", 1);
        Smugglers event = new Smugglers(data);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockManager.getMode()).thenReturn(GameMode.TEST_FLIGHT);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        Cannon mockCannon = mock(Cannon.class);
        when(mockShip.getCannons()).thenReturn(List.of(mockCannon));
        when(mockCannon.getActualFirepower(anyBoolean(), any(Direction.class))).thenReturn(4.0);
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockPlayer.chooseToTakeSmugglerReward(anyString())).thenReturn(true);
        when(mockShip.hasSpaceForCargo(rewardValues)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).addCargo(CargoValue.GREEN);
        verify(mockPlayer).advancePosition(-1);
        verify(mockManager, times(2)).getGameController();
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }

    @Test
    void triggerEvent_PlayerLoses_LosesCargoAndBattery() {
        Map<String, Object> data = Map.of("nameImage", "smugglers_lose.png", "requiredFirepower", 5,
            "cargoLostOnDefeat", 2, "cargoRewardOnWin", List.of("BLUE"), "daysLostOnWin", 1);
        Smugglers event = new Smugglers(data);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockManager.getMode()).thenReturn(GameMode.TEST_FLIGHT);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        when(mockShip.getCannons()).thenReturn(Collections.emptyList());
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockShip.removeHighestValueCargo(2)).thenReturn(1);
        when(mockShip.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).removeHighestValueCargo(2);
        verify(mockShip).tryConsumeBatteryFromShipWidePool();
        verify(mockManager, times(2)).getGameController();
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }
}