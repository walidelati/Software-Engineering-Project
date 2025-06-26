package it.polimi.galaxy_trucker.model.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class OrientationTest {
    @Test
    void testRotate90() {
        assertEquals(Orientation.RIGHT, Orientation.UP.rotate90());
        assertEquals(Orientation.DOWN, Orientation.RIGHT.rotate90());
        assertEquals(Orientation.LEFT, Orientation.DOWN.rotate90());
        assertEquals(Orientation.UP, Orientation.LEFT.rotate90());
    }

    @Test
    void testToDirection() {
        assertEquals(Direction.TOP, Orientation.UP.toDirection());
        assertEquals(Direction.BOTTOM, Orientation.DOWN.toDirection());
        assertEquals(Direction.LEFT, Orientation.LEFT.toDirection());
        assertEquals(Direction.RIGHT, Orientation.RIGHT.toDirection());
    }

    @Test
    void testFromDirection() {
        assertEquals(Orientation.UP, Orientation.fromDirection(Direction.TOP));
        assertEquals(Orientation.DOWN, Orientation.fromDirection(Direction.BOTTOM));
        assertEquals(Orientation.LEFT, Orientation.fromDirection(Direction.LEFT));
        assertEquals(Orientation.RIGHT, Orientation.fromDirection(Direction.RIGHT));
    }

    @Test
    void testGetOpposite() {
        assertEquals(Orientation.DOWN, Orientation.UP.getOpposite());
        assertEquals(Orientation.UP, Orientation.DOWN.getOpposite());
        assertEquals(Orientation.RIGHT, Orientation.LEFT.getOpposite());
        assertEquals(Orientation.LEFT, Orientation.RIGHT.getOpposite());
    }

    @Test
    void testEnumValues() {
        assertEquals("UP", Orientation.UP.name());
        assertEquals(4, Orientation.values().length);
    }
}