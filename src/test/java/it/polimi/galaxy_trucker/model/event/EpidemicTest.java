package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.ship.Cabin;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EpidemicTest {
    @Mock
    PlayerController mockPlayer;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip;
    @Mock
    GameController mockGameController;

    @Test
    void constructor_ParsesNameImage() {
        Map<String, Object> data = Map.of("nameImage", "epidemic.png");
        Epidemic event = new Epidemic(data);
        assertEquals("epidemic.png", event.getNameImage());
    }

    @Test
    void triggerEvent_AffectsInterconnectedOccupiedCabins() {
        Map<String, Object> data = Map.of("nameImage", "epidemic.png");
        Epidemic event = new Epidemic(data);
        Cabin cabin1 = mock(Cabin.class);
        Cabin cabin2 = mock(Cabin.class);
        Cabin cabin3Isolated = mock(Cabin.class);
        Coordinate coord1 = new Coordinate(0, 0);
        Coordinate coord2 = new Coordinate(0, 1);
        Coordinate coord3 = new Coordinate(2, 2);
        Map<Coordinate, Tile> components = new HashMap<>();
        components.put(coord1, cabin1);
        components.put(coord2, cabin2);
        components.put(coord3, cabin3Isolated);
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getName()).thenReturn("TestPlayer");
        lenient().when(mockPlayer.getGameController()).thenReturn(mockGameController);
        when(mockShip.getComponentMap()).thenReturn(components);
        when(cabin1.isOccupied()).thenReturn(true);
        when(cabin2.isOccupied()).thenReturn(true);
        lenient().when(mockShip.getTileAt(coord1.getAdjacent(Direction.TOP))).thenReturn(null);
        lenient().when(mockShip.getTileAt(coord1.getAdjacent(Direction.RIGHT))).thenReturn(null);
        when(mockShip.getTileAt(coord1.getAdjacent(Direction.BOTTOM))).thenReturn(cabin2);
        lenient().when(mockShip.getTileAt(coord1.getAdjacent(Direction.LEFT))).thenReturn(null);
        when(mockShip.getTileAt(coord2.getAdjacent(Direction.TOP))).thenReturn(cabin1);
        lenient().when(mockShip.getTileAt(coord2.getAdjacent(Direction.RIGHT))).thenReturn(null);
        lenient().when(mockShip.getTileAt(coord2.getAdjacent(Direction.BOTTOM))).thenReturn(null);
        lenient().when(mockShip.getTileAt(coord2.getAdjacent(Direction.LEFT))).thenReturn(null);
        when(mockShip.areConnectorsCompatible(cabin1, cabin2, coord1, coord2)).thenReturn(true);
        when(mockShip.areConnectorsCompatible(cabin2, cabin1, coord2, coord1)).thenReturn(true);
        when(cabin3Isolated.isOccupied()).thenReturn(true);
        for (Coordinate adj : coord3.getAdjacentCoordinates()) {
            when(mockShip.getTileAt(adj)).thenReturn(null);
        }
        when(mockShip.removeOneCrewMemberFromCabin(cabin1, mockPlayer)).thenReturn(true);
        when(mockShip.removeOneCrewMemberFromCabin(cabin2, mockPlayer)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).removeOneCrewMemberFromCabin(cabin1, mockPlayer);
        verify(mockShip).removeOneCrewMemberFromCabin(cabin2, mockPlayer);
        verify(mockShip, never()).removeOneCrewMemberFromCabin(cabin3Isolated, mockPlayer);
    }
}