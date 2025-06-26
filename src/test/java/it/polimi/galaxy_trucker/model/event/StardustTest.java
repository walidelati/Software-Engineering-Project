package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class StardustTest {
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
    void constructor_ParsesNameImage() {
        Map<String, Object> data = Map.of("nameImage", "stardust.png");
        Stardust event = new Stardust(data);
        assertEquals("stardust.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayersLoseDaysBasedOnExposedConnectors() {
        Map<String, Object> data = Map.of("nameImage", "stardust.png");
        Stardust event = new Stardust(data);
        when(mockPlayer1.isEliminated()).thenReturn(false);
        when(mockPlayer1.getShip()).thenReturn(mockShip1);
        when(mockShip1.calculateExposedConnectors()).thenReturn(3);
        when(mockPlayer1.getName()).thenReturn("Player1");
        when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        when(mockPlayer2.isEliminated()).thenReturn(false);
        when(mockPlayer2.getShip()).thenReturn(mockShip2);
        when(mockShip2.calculateExposedConnectors()).thenReturn(0);
        when(mockPlayer2.getName()).thenReturn("Player2");
        when(mockPlayer2.getGameController()).thenReturn(mockGameController);
        List<PlayerController> flightOrder = new ArrayList<>(List.of(mockPlayer1, mockPlayer2));
        when(mockManager.getPlayersByFlightOrder()).thenReturn(flightOrder);
        event.triggerEvent(List.of(mockPlayer1, mockPlayer2), mockManager);
        verify(mockPlayer1).advancePosition(-3);
        verify(mockPlayer2, never()).advancePosition(anyInt());
    }

    @Test
    void getDescription() {
        Stardust event = new Stardust(Collections.emptyMap());
        assertNotNull(event.getDescription());
        assertTrue(event.getDescription().contains("Polvere Stellare"));
    }
}