package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * Represents a LinkTile, a specific type of Tile that integrates connectivity-related properties
 * and includes an associated image for graphical representation.
 *
 * This class extends the Tile superclass and implements specific features relevant to
 * the LinkTile type. It overrides the getType method to return its specific TileType.
 */
public class LinkTile extends Tile {
    public LinkTile(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                    Connector left, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.image = image; // Add this line

    }

    @Override
    public TileType getType() {
        return TileType.LINKTILE;
    }
}