package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class ShipFactoryTest {
    @Test
    void testCreateStarterShip_TestFlight() {
        Ship ship = ShipFactory.createStarterShip(BoardLevel.TEST_FLIGHT, PlayerColor.RED);
        assertNotNull(ship);
        assertNotNull(ship.getBoard());
        assertEquals(PlayerColor.RED, ship.getPlayerColor());
        BoardTemplate expectedTemplate = BoardTemplate.getTemplate(BoardLevel.TEST_FLIGHT, PlayerColor.RED);
        assertNotNull(expectedTemplate);
        Tile starter = ship.getTileAt(expectedTemplate.getStarterCabinPosition());
        assertNotNull(starter);
        assertEquals(TileType.STARTERCABIN, starter.getType());
        assertEquals(PlayerColor.RED, ((StarterCabin) starter).getPlayerColor());
        assertEquals(1, ship.getComponentMap().size());
    }

    @Test
    void testCreateStarterShip_Level2() {
        Ship ship = ShipFactory.createStarterShip(BoardLevel.LEVEL_2, PlayerColor.GREEN);
        assertNotNull(ship);
        assertNotNull(ship.getBoard());
        assertEquals(PlayerColor.GREEN, ship.getPlayerColor());
        BoardTemplate expectedTemplate = BoardTemplate.getTemplate(BoardLevel.LEVEL_2, PlayerColor.GREEN);
        assertNotNull(expectedTemplate);
        Tile starter = ship.getTileAt(expectedTemplate.getStarterCabinPosition());
        assertNotNull(starter);
        assertEquals(TileType.STARTERCABIN, starter.getType());
        assertEquals(PlayerColor.GREEN, ((StarterCabin) starter).getPlayerColor());
    }
}