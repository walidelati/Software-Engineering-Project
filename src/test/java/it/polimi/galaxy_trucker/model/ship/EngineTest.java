package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EngineTest {
    @Test
    void testSingleEngine() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "eng_s.png");
        assertFalse(engine.isDouble());
        assertEquals(1, engine.getBaseThrust());
        assertEquals(1, engine.getActualThrust(false));
        assertEquals(1, engine.getActualThrust(true));
        assertEquals(TileType.ENGINE, engine.getType());
    }

    @Test
    void testDoubleEngine() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.DOUBLE,
            Connector.NONE, true, "eng_d.png");
        assertTrue(engine.isDouble());
        assertEquals(2, engine.getBaseThrust());
        assertEquals(1, engine.getActualThrust(false));
        assertEquals(2, engine.getActualThrust(true));
    }

    @Test
    void testGetExhaustDirection() {
        Engine engineUp = new Engine(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "e.png");
        assertEquals(Direction.BOTTOM, engineUp.getExhaustDirection());
        Engine engineRight = new Engine(0, 0, Orientation.RIGHT, Connector.NONE, Connector.NONE,
            Connector.SINGLE, Connector.NONE, false, "e.png");
        assertEquals(Direction.LEFT, engineRight.getExhaustDirection());
        Engine engineDown = new Engine(0, 0, Orientation.DOWN, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "e.png");
        assertEquals(Direction.TOP, engineDown.getExhaustDirection());
        Engine engineLeft = new Engine(0, 0, Orientation.LEFT, Connector.NONE, Connector.NONE, Connector.SINGLE,
            Connector.NONE, false, "e.png");
        assertEquals(Direction.RIGHT, engineLeft.getExhaustDirection());
    }

    @Test
    void testRotateClockwise_ChangesExhaustDirection() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, false, "e.png");
        assertEquals(Direction.BOTTOM, engine.getExhaustDirection());
        engine.rotateClockwise();
        assertEquals(Orientation.RIGHT, engine.getOrientation());
        assertEquals(Direction.LEFT, engine.getExhaustDirection());
        engine.rotateClockwise();
        assertEquals(Orientation.DOWN, engine.getOrientation());
        assertEquals(Direction.TOP, engine.getExhaustDirection());
    }
}