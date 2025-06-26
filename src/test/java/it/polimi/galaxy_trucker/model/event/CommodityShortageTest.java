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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CommodityShortageTest {
    @Mock
    PlayerController mockPlayer1;
    @Mock
    PlayerController mockPlayer2;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip1;
    @Mock
    Ship mockShip2;
    @Mock
    GameController mockGameController;

    @Test
    void constructor_ParsesDataCorrectly() {
        Map<String, Object> data = Map.of("nameImage", "cs.png", "cargo", List.of("RED", "BLUE"), "daysLost", 1);
        CommodityShortage event = new CommodityShortage(data);
        assertEquals("cs.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayersTakeAvailableCargo() {
        List<String> availableCargoStrings = List.of("GREEN", "YELLOW", "BLUE");
        Map<String, Object> data = Map.of("cargo", availableCargoStrings, "daysLost", 1);
        CommodityShortage event = new CommodityShortage(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer1, mockPlayer2));
        when(mockPlayer1.isEliminated()).thenReturn(false);
        when(mockPlayer1.getShip()).thenReturn(mockShip1);
        when(mockPlayer1.getName()).thenReturn("P1");
        lenient().when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        when(mockPlayer2.isEliminated()).thenReturn(false);
        when(mockPlayer2.getShip()).thenReturn(mockShip2);
        when(mockPlayer2.getName()).thenReturn("P2");
        lenient().when(mockPlayer2.getGameController()).thenReturn(mockGameController);
        when(mockShip1.canStoreCargo(CargoValue.GREEN)).thenReturn(true);
        when(mockShip1.canStoreCargo(CargoValue.YELLOW)).thenReturn(true);
        when(mockShip1.canStoreCargo(CargoValue.BLUE)).thenReturn(false);
        when(mockShip2.canStoreCargo(CargoValue.BLUE)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer1, mockPlayer2), mockManager);
        verify(mockShip1).addCargo(CargoValue.GREEN);
        verify(mockShip1).addCargo(CargoValue.YELLOW);
        verify(mockShip1, never()).addCargo(CargoValue.BLUE);
        verify(mockPlayer1).advancePosition(-1);
        verify(mockShip2).addCargo(CargoValue.BLUE);
        verify(mockShip2, never()).addCargo(CargoValue.GREEN);
        verify(mockShip2, never()).addCargo(CargoValue.YELLOW);
        verify(mockPlayer2).advancePosition(-1);
    }
}