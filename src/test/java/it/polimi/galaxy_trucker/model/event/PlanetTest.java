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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlanetTest {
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
        Map<String, Object> cargoJson = new HashMap<>();
        cargoJson.put("1", List.of("RED", "BLUE"));
        cargoJson.put("2", List.of("GREEN"));
        Map<String, Object> data = Map.of("nameImage", "planet.png", "cargo", cargoJson, "daysLost", 2);
        Planet event = new Planet(data);
        assertEquals("planet.png", event.getNameImage());
    }

    @Test
    void constructor_HandlesMalformedPlanetDataGracefully() {
        Map<String, Object> cargoJson = new HashMap<>();
        cargoJson.put("one", List.of("RED"));
        cargoJson.put("2", "NOT_A_LIST");
        cargoJson.put("3", List.of("INVALID_CARGO_VALUE"));
        Map<String, Object> data = Map.of("nameImage", "planet_malformed.png", "cargo", cargoJson, "daysLost", 1);
        Planet event = new Planet(data);
        assertNotNull(event);
    }

    @Test
    void triggerEvent_PlayerLandsAndTakesCargo() {
        Map<String, Object> cargoJson = Map.of("1", List.of("RED", "BLUE"));
        Map<String, Object> data = Map.of("nameImage", "planet.png", "cargo", cargoJson, "daysLost", 2);
        Planet event = new Planet(data);
        List<CargoValue> expectedCargo = List.of(CargoValue.RED, CargoValue.BLUE);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        List<Integer> availablePlanetIds = new ArrayList<>(List.of(1));
        Map<Integer, List<CargoValue>> cargoOptions = Map.of(1, expectedCargo);
        when(mockPlayer.choosePlanetToLandOn(availablePlanetIds, cargoOptions)).thenReturn(1);
        when(mockShip.hasSpaceForCargo(expectedCargo)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).addCargo(CargoValue.RED);
        verify(mockShip).addCargo(CargoValue.BLUE);
        verify(mockPlayer).advancePosition(-2);
        verify(mockGameController, times(2)).broadcastPlayerState(mockPlayer);
    }

    @Test
    void triggerEvent_PlayerChoosesNotToLand() {
        Map<String, Object> cargoJson = Map.of("1", List.of("RED"));
        Map<String, Object> data = Map.of("nameImage", "planet.png", "cargo", cargoJson, "daysLost", 2);
        Planet event = new Planet(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockManager.getGameController()).thenReturn(mockGameController);
        List<Integer> availablePlanetIds = List.of(1);
        Map<Integer, List<CargoValue>> cargoOptions = Map.of(1, List.of(CargoValue.RED));
        when(mockPlayer.choosePlanetToLandOn(availablePlanetIds, cargoOptions)).thenReturn(-1);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).addCargo(any(CargoValue.class));
        verify(mockPlayer, never()).advancePosition(anyInt());
        verify(mockGameController).broadcastPlayerState(mockPlayer);
    }
}