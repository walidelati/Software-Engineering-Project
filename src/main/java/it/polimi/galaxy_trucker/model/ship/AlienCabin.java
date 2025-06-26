package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.AlienColor;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * Represents an Alien Cabin tile in a game grid.
 * AlienCabin is a type of tile that provides support for a specific alien color
 * and has a designated image associated with it.
 */
public class AlienCabin extends Tile {
    private final AlienColor providesSupportForColor;
    private final String image;

    public AlienCabin(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                      Connector left, AlienColor color, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.providesSupportForColor = color;
        this.image = image;
    }

    public AlienColor getProvidesSupportForColor() {
        return providesSupportForColor;
    }

    @Override
    public TileType getType() {
        return TileType.ALIENCABIN;
    }

    @Override
    public String getImage() {
        return image;
    }
}