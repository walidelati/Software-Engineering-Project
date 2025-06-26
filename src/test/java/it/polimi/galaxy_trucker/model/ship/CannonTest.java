package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CannonTest {
    @Test
    void testSingleCannon_Properties() {
        Cannon cannon = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "cannon_s.png");
        assertFalse(cannon.isDouble());
        assertEquals(TileType.CANNON, cannon.getType());
    }

    @Test
    void testDoubleCannon_Properties() {
        Cannon cannon = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.DOUBLE,
            Connector.NONE, true, "cannon_d.png");
        assertTrue(cannon.isDouble());
    }

    @Test
    void testGetFireDirection() {
        Cannon cannonUp = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "c.png");
        assertEquals(Direction.TOP, cannonUp.getFireDirection());
        Cannon cannonRight = new Cannon(0, 0, Orientation.RIGHT, Connector.NONE, Connector.NONE,
            Connector.SINGLE, Connector.NONE, false, "c.png");
        assertEquals(Direction.RIGHT, cannonRight.getFireDirection());
        Cannon cannonDown = new Cannon(0, 0, Orientation.DOWN, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "c.png");
        assertEquals(Direction.BOTTOM, cannonDown.getFireDirection());
        Cannon cannonLeft = new Cannon(0, 0, Orientation.LEFT, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "c.png");
        assertEquals(Direction.LEFT, cannonLeft.getFireDirection());
    }

    @Test
    void testRotateClockwise_ChangesFireDirection() {
        Cannon cannon = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "c.png");
        assertEquals(Direction.TOP, cannon.getFireDirection());
        cannon.rotateClockwise();
        assertEquals(Orientation.RIGHT, cannon.getOrientation());
        assertEquals(Direction.RIGHT, cannon.getFireDirection());
    }

    @Test
    void testGetActualFirepower_SingleCannon() {
        Cannon cannon = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "c.png");
        assertEquals(1.0, cannon.getActualFirepower(false, Direction.TOP));
        assertEquals(1.0, cannon.getActualFirepower(true, Direction.TOP));
        assertEquals(0.5, cannon.getActualFirepower(true, Direction.BOTTOM));
        assertEquals(0.5, cannon.getActualFirepower(true, Direction.LEFT));
    }

    @Test
    void testGetActualFirepower_DoubleCannon() {
        Cannon cannon = new Cannon(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, true, "c_double.png");
        assertEquals(1.0, cannon.getActualFirepower(false, Direction.TOP));
        assertEquals(2.0, cannon.getActualFirepower(true, Direction.TOP));
        assertEquals(0.5, cannon.getActualFirepower(false, Direction.BOTTOM));
        assertEquals(1.0, cannon.getActualFirepower(true, Direction.BOTTOM));
        assertEquals(0.5, cannon.getActualFirepower(false, Direction.RIGHT));
        assertEquals(1.0, cannon.getActualFirepower(true, Direction.RIGHT));
    }
}