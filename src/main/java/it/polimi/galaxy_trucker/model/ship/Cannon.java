package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * Represents a Cannon tile in the game grid, which can have a fixed orientation
 * and associated connectors. The Cannon can have a single or double firing capability
 * based on its configuration.
 */
public class Cannon extends Tile {
    private final boolean isDouble;

    public Cannon(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                  Connector left, boolean isDouble, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.isDouble = isDouble;
        this.image = image; // Add this line

    }

    public boolean isDouble() {
        return isDouble;
    }

    public double getActualFirepower(boolean isPowered, Direction shipFacingDirection) {
        Direction currentFireDirection = getFireDirection();
        double basePower = 0;
        if (isDouble) {
            basePower = isPowered ? 2.0 : 1.0;
        } else {
            basePower = 1.0;
        }
        if (currentFireDirection == shipFacingDirection) {
            return basePower;
        } else if (currentFireDirection == shipFacingDirection.getOpposite()) {
            return basePower / 2.0;
        } else {
            return basePower / 2.0;
        }
    }

    public Direction getFireDirection() {
        return switch (this.orientation) {
            case UP -> Direction.TOP;
            case DOWN -> Direction.BOTTOM;
            case LEFT -> Direction.LEFT;
            case RIGHT -> Direction.RIGHT;
        };
    }

    @Override
    public void rotateClockwise() {
        super.rotateClockwise();
    }

    @Override
    public TileType getType() {
        return TileType.CANNON;
    }
}