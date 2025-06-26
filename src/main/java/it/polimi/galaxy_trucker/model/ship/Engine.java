package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * The Engine class is a specific type of Tile representing an engine in a game or application.
 * It determines thrust, power configurations, and orientation-specific behaviors for the engine.
 */
public class Engine extends Tile {
    private final boolean isDouble;

    public Engine(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                  Connector left, boolean isDouble, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.isDouble = isDouble;
        this.image = image; // Add this line
    }

    public boolean isDouble() {
        return isDouble;
    }

    public int getBaseThrust() {
        return isDouble ? 2 : 1;
    }

    public int getActualThrust(boolean isPowered) {
        if (isDouble) {
            return isPowered ? 2 : 1;
        }
        return 1;
    }

    @Override
    public TileType getType() {
        return TileType.ENGINE;
    }

    public Direction getExhaustDirection() {
        return switch (this.orientation) {
            case UP -> Direction.BOTTOM;
            case DOWN -> Direction.TOP;
            case LEFT -> Direction.RIGHT;
            case RIGHT -> Direction.LEFT;
        };
    }

    @Override
    public void rotateClockwise() {
        super.rotateClockwise();
    }
}