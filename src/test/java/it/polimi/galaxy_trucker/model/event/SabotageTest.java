package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.stubbing.Answer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SabotageTest {
    @Mock
    PlayerController mockPlayer1;
    @Mock
    PlayerController mockPlayer2;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip1;
    @Mock
    Tile mockTileToSabotage;
    @Mock
    GameController mockGameController;

    @Test
    void constructor_ParsesNameImage() {
        Map<String, Object> data = Map.of("nameImage", "sabotage.png");
        Sabotage event = new Sabotage(data);
        assertEquals("sabotage.png", event.getNameImage());
    }

    @Test
    void triggerEvent_TargetsPlayerWithLeastCrewAndMostAdvanced() {
        Map<String, Object> data = Map.of("nameImage", "sabotage.png");
        Sabotage event = new Sabotage(data);
        when(mockPlayer1.isEliminated()).thenReturn(false);
        when(mockPlayer1.getShip()).thenReturn(mockShip1);
        when(mockShip1.getTotalCrew()).thenReturn(2);
        when(mockPlayer1.getFlightPosition()).thenReturn(10);
        when(mockPlayer1.getName()).thenReturn("Player1Target");
        when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        Ship mockShip2 = mock(Ship.class);
        when(mockPlayer2.isEliminated()).thenReturn(false);
        when(mockPlayer2.getShip()).thenReturn(mockShip2);
        when(mockShip2.getTotalCrew()).thenReturn(5);
        when(mockPlayer2.getFlightPosition()).thenReturn(5);
        when(mockPlayer2.getName()).thenReturn("Player2Other");
        when(mockPlayer2.getGameController()).thenReturn(mockGameController);
        when(mockTileToSabotage.getType()).thenReturn(TileType.ENGINE);
        final AtomicInteger getTileAtCallCounter = new AtomicInteger(0);
        final AtomicReference<Coordinate> hitCoordinate = new AtomicReference<>();
        when(mockShip1.getTileAt(any(Coordinate.class))).thenAnswer((Answer<Tile>) invocation -> {
            int callCount = getTileAtCallCounter.incrementAndGet();
            Coordinate currentCoord = invocation.getArgument(0);
            if (callCount == 3) {
                hitCoordinate.set(currentCoord);
                return mockTileToSabotage;
            }
            return null;
        });
        event.triggerEvent(List.of(mockPlayer1, mockPlayer2), mockManager);
        ArgumentCaptor<Coordinate> destroyedCoordCaptor = ArgumentCaptor.forClass(Coordinate.class);
        verify(mockShip1).destroyTile(destroyedCoordCaptor.capture());
        assertNotNull(hitCoordinate.get(), "A tile should have been hit to trigger destroyTile");
        assertEquals(hitCoordinate.get(), destroyedCoordCaptor.getValue(),
            "Destroyed tile coordinate should match the hit coordinate");
    }

    @Test
    void triggerEvent_NoActivePlayers() {
        Map<String, Object> data = Map.of("nameImage", "sabotage.png");
        Sabotage event = new Sabotage(data);
        when(mockPlayer1.isEliminated()).thenReturn(true);
        when(mockPlayer1.getName()).thenReturn("EliminatedPlayer");
        when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        event.triggerEvent(List.of(mockPlayer1), mockManager);
        verify(mockShip1, never()).destroyTile(any(Coordinate.class));
    }
}