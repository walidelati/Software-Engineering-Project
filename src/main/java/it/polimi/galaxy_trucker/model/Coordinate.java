package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a two-dimensional coordinate with x and y values.
 *
 * This class is immutable, meaning instances of Coordinate cannot be modified
 * after creation. Coordinates provide functionality to access their components,
 * compare equality, and derive adjacent coordinates based on various directions
 * or orientations.
 */
public class Coordinate {
    private final int x;
    private final int y;

    public Coordinate(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Coordinate getStarterCabinPosition() {
        return new Coordinate(3, 2);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null || getClass() != obj.getClass())
            return false;
        Coordinate that = (Coordinate) obj;
        return x == that.x && y == that.y;
    }

    public Coordinate getAdjacent(Direction direction) {
        return switch (direction) {
            case TOP -> new Coordinate(x, y - 1);
            case BOTTOM -> new Coordinate(x, y + 1);
            case LEFT -> new Coordinate(x - 1, y);
            case RIGHT -> new Coordinate(x + 1, y);
            default -> throw new IllegalArgumentException("Unknown direction: " + direction);
        };
    }

    public List<Coordinate> getAdjacentCoordinates() {
        List<Coordinate> adjacent = new ArrayList<>();
        adjacent.add(new Coordinate(x + 1, y));
        adjacent.add(new Coordinate(x - 1, y));
        adjacent.add(new Coordinate(x, y + 1));
        adjacent.add(new Coordinate(x, y - 1));
        return adjacent;
    }

    public Coordinate getAdjacent(Orientation orientation) {
        return switch (orientation) {
            case UP -> new Coordinate(x, y - 1);
            case DOWN -> new Coordinate(x, y + 1);
            case LEFT -> new Coordinate(x - 1, y);
            case RIGHT -> new Coordinate(x + 1, y);
        };
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}