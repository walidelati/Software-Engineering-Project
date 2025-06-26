package it.polimi.galaxy_trucker.model.enums;

public enum Orientation {
    UP, DOWN, LEFT, RIGHT;

    public static Orientation fromDirection(Direction dir) {
        return switch (dir) {
            case TOP -> Orientation.UP;
            case BOTTOM -> Orientation.DOWN;
            case LEFT -> Orientation.LEFT;
            case RIGHT -> Orientation.RIGHT;
            default -> throw new IllegalArgumentException("Unknown direction: " + dir);
        };
    }

    public Orientation rotate90() {
        return switch (this) {
            case UP -> RIGHT;
            case RIGHT -> DOWN;
            case DOWN -> LEFT;
            case LEFT -> UP;
        };
    }

    public Direction toDirection() {
        return switch (this) {
            case UP -> Direction.TOP;
            case DOWN -> Direction.BOTTOM;
            case LEFT -> Direction.LEFT;
            case RIGHT -> Direction.RIGHT;
        };
    }

    public Orientation getOpposite() {
        switch (this) {
            case UP:
                return DOWN;
            case DOWN:
                return UP;
            case LEFT:
                return RIGHT;
            case RIGHT:
                return LEFT;
            default:
                throw new IllegalStateException("Orientamento non valido: " + this);
        }
    }
}