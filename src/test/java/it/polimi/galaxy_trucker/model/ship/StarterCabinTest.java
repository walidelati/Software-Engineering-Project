package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class StarterCabinTest {
    @Test
    void testStarterCabinProperties() {
        StarterCabin sc = new StarterCabin(3, 2, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, PlayerColor.BLUE, "starter_blue.png");
        assertEquals(3, sc.getX());
        assertEquals(2, sc.getY());
        assertEquals(PlayerColor.BLUE, sc.getPlayerColor());
        assertEquals(TileType.STARTERCABIN, sc.getType());
        assertEquals("starter_blue.png", sc.getImage());
        assertEquals(2, sc.getHumanCrewMembers());
        assertTrue(sc.isFull());
        assertTrue(sc.isOccupied());
    }

    @Test
    void testInitCrew() {
        StarterCabin sc = new StarterCabin(3, 2, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, PlayerColor.RED, "s.png");
        sc.removeHumanCrew(1);
        assertEquals(1, sc.getHumanCrewMembers());
        sc.initCrew();
        assertEquals(2, sc.getHumanCrewMembers());
    }

    @Test
    void testAssignAlien_IsAlwaysFalseForStarterCabin() {
        StarterCabin sc = new StarterCabin(3, 2, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, PlayerColor.GREEN, "s.png");
        sc.updateConnectedLifeSupport(AlienColor.BROWN, true);
        assertFalse(sc.assignAlien(AlienColor.BROWN));
        assertFalse(sc.hasAlien());
    }

    @Test
    void testCanSupportAlien_IsAlwaysFalseForStarterCabin() {
        StarterCabin sc = new StarterCabin(3, 2, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, PlayerColor.YELLOW, "s.png");
        sc.updateConnectedLifeSupport(AlienColor.PURPLE, true);
        assertFalse(sc.canSupportAlien(AlienColor.PURPLE),
            "StarterCabin should not be able to support aliens as per its canSupportAlien method.");
    }
}