package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CabinTest {
    private Cabin cabin;

    @BeforeEach
    void setUp() {
        cabin = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.SINGLE, Connector.SINGLE, Connector.SINGLE,
            "cabin.png");
    }

    @Test
    void testInitialState() {
        assertEquals(0, cabin.getHumanCrewMembers());
        assertNull(cabin.getAlien());
        assertFalse(cabin.hasAlien());
        assertEquals(2, cabin.getCrewCapacity());
        assertFalse(cabin.isOccupied());
        assertFalse(cabin.isFull());
        assertEquals(TileType.CABIN, cabin.getType());
        assertTrue(cabin.supportedAlienLifeSupport.isEmpty());
    }

    @Test
    void testAddHumanCrew() {
        assertEquals(1, cabin.addHumanCrew(1));
        assertEquals(1, cabin.getHumanCrewMembers());
        assertTrue(cabin.isOccupied());
        assertFalse(cabin.isFull());
        assertEquals(1, cabin.addHumanCrew(1));
        assertEquals(2, cabin.getHumanCrewMembers());
        assertTrue(cabin.isFull());
        assertEquals(0, cabin.addHumanCrew(1));
        assertEquals(2, cabin.getHumanCrewMembers());
    }

    @Test
    void testRemoveHumanCrew() {
        cabin.addHumanCrew(2);
        assertEquals(1, cabin.removeHumanCrew(1));
        assertEquals(1, cabin.getHumanCrewMembers());
        assertEquals(1, cabin.removeHumanCrew(5));
        assertEquals(0, cabin.getHumanCrewMembers());
        assertFalse(cabin.isOccupied());
    }

    @Test
    void testAssignAndRemoveAlien_WithLifeSupport() {
        assertFalse(cabin.canSupportAlien(AlienColor.PURPLE));
        cabin.updateConnectedLifeSupport(AlienColor.PURPLE, true);
        assertTrue(cabin.canSupportAlien(AlienColor.PURPLE));
        assertTrue(cabin.assignAlien(AlienColor.PURPLE));
        assertTrue(cabin.hasAlien());
        assertEquals(AlienColor.PURPLE, cabin.getAlien());
        assertEquals(0, cabin.getHumanCrewMembers(), "Humans should be 0 if alien present");
        assertTrue(cabin.isOccupied());
        assertTrue(cabin.isFull(), "Cabin with alien is considered full");
        assertFalse(cabin.assignAlien(AlienColor.BROWN));
        assertEquals(0, cabin.addHumanCrew(1));
        cabin.removeAlien();
        assertFalse(cabin.hasAlien());
        assertNull(cabin.getAlien());
        assertFalse(cabin.isFull());
    }

    @Test
    void testAssignAlien_NoLifeSupport() {
        assertFalse(cabin.canSupportAlien(AlienColor.BROWN));
        assertFalse(cabin.assignAlien(AlienColor.BROWN));
        assertFalse(cabin.hasAlien());
    }

    @Test
    void testAssignAlien_ToStarterCabin_IsPreventedInStarterCabinClass() {
        StarterCabin starter = new StarterCabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, PlayerColor.BLUE, "s.png");
        assertFalse(starter.assignAlien(AlienColor.PURPLE));
    }

    @Test
    void testUpdateConnectedLifeSupport_AlienRemovedIfSupportLost() {
        cabin.updateConnectedLifeSupport(AlienColor.BROWN, true);
        cabin.assignAlien(AlienColor.BROWN);
        assertTrue(cabin.hasAlien());
        cabin.updateConnectedLifeSupport(AlienColor.BROWN, false);
        assertFalse(cabin.hasAlien(), "Alien should be removed if its life support is lost");
        assertFalse(cabin.canSupportAlien(AlienColor.BROWN));
    }

    @Test
    void testRemoveSingleCrewMember() {
        cabin.addHumanCrew(1);
        assertTrue(cabin.removeSingleCrewMember());
        assertEquals(0, cabin.getHumanCrewMembers());
        cabin.updateConnectedLifeSupport(AlienColor.PURPLE, true);
        cabin.assignAlien(AlienColor.PURPLE);
        assertTrue(cabin.removeSingleCrewMember());
        assertFalse(cabin.hasAlien());
        assertFalse(cabin.removeSingleCrewMember());
    }
}