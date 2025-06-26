package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

import java.util.EnumSet;
import java.util.Set;

/**
 * Represents a Shield tile that extends the functionality of the base {@link Tile} class.
 * The Shield tile introduces additional properties and behaviors specific to a shield,
 * such as protected sides and an active state.
 */
public class Shield extends Tile {
    private boolean active = true;

    public Shield(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                  Connector left, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.image = image; // Add this line

    }

    public Set<Direction> getProtectedSides() {
        return switch (super.getOrientation()) {
            case UP -> EnumSet.of(Direction.TOP, Direction.LEFT);
            case RIGHT -> EnumSet.of(Direction.RIGHT, Direction.TOP);
            case DOWN -> EnumSet.of(Direction.BOTTOM, Direction.RIGHT);
            case LEFT -> EnumSet.of(Direction.LEFT, Direction.BOTTOM);
        };
    }

    @Override
    public TileType getType() {
        return TileType.SHIELD;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public void rotateClockwise() {
        super.rotateClockwise();
    }
}