package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CoordinateTest {
    @Test
    void testConstructorAndGetters() {
        Coordinate c = new Coordinate(5, 10);
        assertEquals(5, c.getX());
        assertEquals(10, c.getY());
    }

    @Test
    void testEqualsAndHashCode() {
        Coordinate c1 = new Coordinate(1, 2);
        Coordinate c2 = new Coordinate(1, 2);
        Coordinate c3 = new Coordinate(2, 1);
        Coordinate c4 = new Coordinate(1, 3);
        assertEquals(c1, c2);
        assertNotEquals(c1, c3);
        assertNotEquals(c1, c4);
        assertNotEquals(c1, null);
        assertNotEquals(c1, new Object());
        assertEquals(c1.hashCode(), c2.hashCode());
        assertNotEquals(c1.hashCode(), c3.hashCode());
    }

    @Test
    void testGetAdjacent_Direction() {
        Coordinate center = new Coordinate(3, 3);
        assertEquals(new Coordinate(3, 2), center.getAdjacent(Direction.TOP));
        assertEquals(new Coordinate(3, 4), center.getAdjacent(Direction.BOTTOM));
        assertEquals(new Coordinate(2, 3), center.getAdjacent(Direction.LEFT));
        assertEquals(new Coordinate(4, 3), center.getAdjacent(Direction.RIGHT));
    }

    @Test
    void testGetAdjacent_Orientation() {
        Coordinate center = new Coordinate(3, 3);
        assertEquals(new Coordinate(3, 2), center.getAdjacent(Orientation.UP));
        assertEquals(new Coordinate(3, 4), center.getAdjacent(Orientation.DOWN));
        assertEquals(new Coordinate(2, 3), center.getAdjacent(Orientation.LEFT));
        assertEquals(new Coordinate(4, 3), center.getAdjacent(Orientation.RIGHT));
    }

    @Test
    void testGetAdjacentCoordinates() {
        Coordinate center = new Coordinate(2, 2);
        List<Coordinate> adjacent = center.getAdjacentCoordinates();
        assertEquals(4, adjacent.size());
        assertTrue(adjacent.contains(new Coordinate(3, 2)));
        assertTrue(adjacent.contains(new Coordinate(1, 2)));
        assertTrue(adjacent.contains(new Coordinate(2, 3)));
        assertTrue(adjacent.contains(new Coordinate(2, 1)));
    }

    @Test
    void testToString() {
        Coordinate c = new Coordinate(7, -1);
        assertEquals("(7, -1)", c.toString());
    }

    @Test
    void testGetStarterCabinPosition() {
        Coordinate c = new Coordinate(0, 0);
        assertEquals(new Coordinate(3, 2), c.getStarterCabinPosition());
    }
}