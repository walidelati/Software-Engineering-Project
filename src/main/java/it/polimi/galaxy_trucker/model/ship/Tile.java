package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * Represents an abstract tile on a grid with specified coordinates, orientation,
 * connectors on each side, and an associated image for graphical representation.
 * This class provides base functionality for all tile types, including rotation,
 * orientation management, and connector-related interactions.
 *
 * Subclasses should implement the abstract {@code getType()} method to specify
 * the type of the tile.
 */
public abstract class Tile {
    protected int x;
    protected int y;
    protected Orientation orientation;
    protected Connector topConnector;
    protected Connector rightConnector;
    protected Connector bottomConnector;
    protected Connector leftConnector;
    protected String image;
    private boolean destroyed = false;

    public Tile(int x, int y, Orientation initialOrientation, Connector top, Connector right, Connector bottom,
                Connector left) {
        this.x = x;
        this.y = y;
        this.topConnector = top;
        this.rightConnector = right;
        this.bottomConnector = bottom;
        this.leftConnector = left;
        this.orientation = Orientation.UP;
        if (initialOrientation != null && initialOrientation != Orientation.UP) {
            setOrientation(initialOrientation);
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public void setOrientation(Orientation newOrientation) {
        if (newOrientation == null) {
            return;
        }
        if (this.orientation == null) {
            this.orientation = Orientation.UP;
        }
        while (this.orientation != newOrientation) {
            rotateClockwise();
        }
    }

    public Connector getTopConnector() {
        return topConnector;
    }

    public Connector getRightConnector() {
        return rightConnector;
    }

    public Connector getBottomConnector() {
        return bottomConnector;
    }

    public Connector getLeftConnector() {
        return leftConnector;
    }

    public Connector getConnectorTowards(Tile adjacent) {
        if (adjacent == null)
            return Connector.NONE;
        int dx = adjacent.getX() - this.x;
        int dy = adjacent.getY() - this.y;
        if (dx == 0 && dy == -1) {
            return this.topConnector;
        } else if (dx == 0 && dy == 1) {
            return this.bottomConnector;
        } else if (dx == -1 && dy == 0) {
            return this.leftConnector;
        } else if (dx == 1 && dy == 0) {
            return this.rightConnector;
        } else {
            return Connector.NONE;
        }
    }

    public Connector getConnector(Orientation globalSide) {
        return switch (globalSide) {
            case UP -> topConnector;
            case DOWN -> bottomConnector;
            case LEFT -> leftConnector;
            case RIGHT -> rightConnector;
        };
    }

    public Connector getConnector(Direction direction) {
        return getConnector(Orientation.fromDirection(direction));
    }

    public void rotateClockwise() {
        this.orientation = this.orientation.rotate90();
        rotateConnectorsClockwise();
    }

    protected void rotateConnectorsClockwise() {
        Connector oldTop = this.topConnector;
        Connector oldRight = this.rightConnector;
        Connector oldBottom = this.bottomConnector;
        Connector oldLeft = this.leftConnector;
        this.topConnector = oldLeft;
        this.rightConnector = oldTop;
        this.bottomConnector = oldRight;
        this.leftConnector = oldBottom;
    }

    public String getImage() {
        return image;
    }

    protected void setImage(String image) {
        this.image = image;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    public void setDestroyed(boolean destroyed) {
        this.destroyed = destroyed;
    }

    public abstract TileType getType();

    public boolean isExposed() {
        return false;
    }
}