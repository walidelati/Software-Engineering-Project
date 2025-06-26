package it.polimi.galaxy_trucker.model.enums;

import it.polimi.galaxy_trucker.model.Coordinate;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class DirectionTest {
    @Test
    void testIsVertical() {
        assertTrue(Direction.TOP.isVertical());
        assertTrue(Direction.BOTTOM.isVertical());
        assertFalse(Direction.LEFT.isVertical());
        assertFalse(Direction.RIGHT.isVertical());
    }

    @Test
    void testIsHorizontal() {
        assertFalse(Direction.TOP.isHorizontal());
        assertFalse(Direction.BOTTOM.isHorizontal());
        assertTrue(Direction.LEFT.isHorizontal());
        assertTrue(Direction.RIGHT.isHorizontal());
    }

    @Test
    void testRotate90() {
        assertEquals(Direction.RIGHT, Direction.TOP.rotate90());
        assertEquals(Direction.BOTTOM, Direction.RIGHT.rotate90());
        assertEquals(Direction.LEFT, Direction.BOTTOM.rotate90());
        assertEquals(Direction.TOP, Direction.LEFT.rotate90());
    }

    @Test
    void testGetOpposite() {
        assertEquals(Direction.BOTTOM, Direction.TOP.getOpposite());
        assertEquals(Direction.TOP, Direction.BOTTOM.getOpposite());
        assertEquals(Direction.RIGHT, Direction.LEFT.getOpposite());
        assertEquals(Direction.LEFT, Direction.RIGHT.getOpposite());
    }

    @Test
    void testFromCoordinates() {
        Coordinate c1 = new Coordinate(1, 1);
        assertEquals(Optional.of(Direction.TOP), Direction.fromCoordinates(c1, new Coordinate(1, 0)));
        assertEquals(Optional.of(Direction.BOTTOM), Direction.fromCoordinates(c1, new Coordinate(1, 2)));
        assertEquals(Optional.of(Direction.LEFT), Direction.fromCoordinates(c1, new Coordinate(0, 1)));
        assertEquals(Optional.of(Direction.RIGHT), Direction.fromCoordinates(c1, new Coordinate(2, 1)));
        assertEquals(Optional.empty(), Direction.fromCoordinates(c1, new Coordinate(2, 2)));
        assertEquals(Optional.empty(), Direction.fromCoordinates(c1, c1));
    }

    @Test
    void testToOrientation() {
        assertEquals(Orientation.UP, Direction.TOP.toOrientation());
        assertEquals(Orientation.DOWN, Direction.BOTTOM.toOrientation());
        assertEquals(Orientation.LEFT, Direction.LEFT.toOrientation());
        assertEquals(Orientation.RIGHT, Direction.RIGHT.toOrientation());
    }

    @Test
    void testEnumValues() {
        assertEquals("TOP", Direction.TOP.name());
        assertEquals(4, Direction.values().length);
    }
}