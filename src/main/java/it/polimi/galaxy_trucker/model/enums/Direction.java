package it.polimi.galaxy_trucker.model.enums;

import it.polimi.galaxy_trucker.model.Coordinate;

import java.util.Optional;

public enum Direction {
    TOP, BOTTOM, LEFT, RIGHT;

    public static Optional<Direction> fromCoordinates(Coordinate c1, Coordinate c2) {
        int dx = c2.getX() - c1.getX();
        int dy = c2.getY() - c1.getY();
        if (dx == 0 && dy == -1) {
            return Optional.of(TOP);
        } else if (dx == 0 && dy == 1) {
            return Optional.of(BOTTOM);
        } else if (dx == -1 && dy == 0) {
            return Optional.of(LEFT);
        } else if (dx == 1 && dy == 0) {
            return Optional.of(RIGHT);
        } else {
            return Optional.empty();
        }
    }

    public boolean isVertical() {
        return this == Direction.TOP || this == Direction.BOTTOM;
    }

    public boolean isHorizontal() {
        return this == Direction.LEFT || this == Direction.RIGHT;
    }

    public Direction rotate90() {
        return switch (this) {
            case TOP -> RIGHT;
            case RIGHT -> BOTTOM;
            case BOTTOM -> LEFT;
            case LEFT -> TOP;
        };
    }

    public Direction getOpposite() {
        switch (this) {
            case TOP:
                return BOTTOM;
            case BOTTOM:
                return TOP;
            case LEFT:
                return RIGHT;
            case RIGHT:
                return LEFT;
            default:
                throw new IllegalStateException("Unexpected value: " + this);
        }
    }

    public Orientation toOrientation() {
        return switch (this) {
            case TOP -> Orientation.UP;
            case BOTTOM -> Orientation.DOWN;
            case LEFT -> Orientation.LEFT;
            case RIGHT -> Orientation.RIGHT;
            default -> throw new IllegalStateException("Unknown direction: " + this);
        };
    }
}