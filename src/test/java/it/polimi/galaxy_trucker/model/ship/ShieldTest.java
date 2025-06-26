package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ShieldTest {
    @Test
    void testShieldPropertiesAndActivation() {
        Shield shield = new Shield(0, 0, Orientation.UP, Connector.NONE, Connector.SINGLE, Connector.NONE,
            Connector.NONE, "shield.png");
        assertEquals(TileType.SHIELD, shield.getType());
        assertTrue(shield.isActive(), "Shield should be active by default");
        shield.setActive(false);
        assertFalse(shield.isActive());
        shield.setActive(true);
        assertTrue(shield.isActive());
    }

    @Test
    void testGetProtectedSides() {
        Shield shield = new Shield(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE, Connector.NONE,
            "s.png");
        shield.setOrientation(Orientation.UP);
        Set<Direction> protectedUp = shield.getProtectedSides();
        assertTrue(protectedUp.contains(Direction.TOP));
        assertTrue(protectedUp.contains(Direction.LEFT));
        assertEquals(2, protectedUp.size());
        shield.setOrientation(Orientation.RIGHT);
        Set<Direction> protectedRight = shield.getProtectedSides();
        assertTrue(protectedRight.contains(Direction.RIGHT));
        assertTrue(protectedRight.contains(Direction.TOP));
        assertEquals(2, protectedRight.size());
        shield.setOrientation(Orientation.DOWN);
        Set<Direction> protectedDown = shield.getProtectedSides();
        assertTrue(protectedDown.contains(Direction.BOTTOM));
        assertTrue(protectedDown.contains(Direction.RIGHT));
        assertEquals(2, protectedDown.size());
        shield.setOrientation(Orientation.LEFT);
        Set<Direction> protectedLeft = shield.getProtectedSides();
        assertTrue(protectedLeft.contains(Direction.LEFT));
        assertTrue(protectedLeft.contains(Direction.BOTTOM));
        assertEquals(2, protectedLeft.size());
    }

    @Test
    void testRotateClockwise_UpdatesProtectedSides() {
        Shield shield = new Shield(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE, Connector.NONE,
            "s.png");
        shield.rotateClockwise();
        assertEquals(Orientation.RIGHT, shield.getOrientation());
        Set<Direction> protectedSides = shield.getProtectedSides();
        assertTrue(protectedSides.contains(Direction.RIGHT));
        assertTrue(protectedSides.contains(Direction.TOP));
        assertFalse(protectedSides.contains(Direction.LEFT));
        assertFalse(protectedSides.contains(Direction.BOTTOM));
    }
}