package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.*;

/**
 * Represents a specialized type of Cabin tile that serves as the starting cabin
 * for a player in the game. The StarterCabin is pre-configured to hold two initial
 * crew members and is associated with a distinct player color.
 *
 * Unlike other cabin types, the StarterCabin does not support assigning alien crew
 * members, and its crew capacity is fixed. This cabin also defines a specific
 * tile type.
 *
 * The StarterCabin inherits functionality for managing crew members, orientation,
 * and connectors from the Cabin class, while adding its unique behavior and constraints.
 */
public class StarterCabin extends Cabin {
    private final PlayerColor color;

    public StarterCabin(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                        Connector left, PlayerColor color, String image) {
        super(x, y, orientation, top, right, bottom, left, image);
        this.color = color;
        this.crewMembers = 2;
        this.setImage(image); // Add this line

    }

    public PlayerColor getPlayerColor() {
        return color;
    }

    @Override
    public TileType getType() {
        return TileType.STARTERCABIN;
    }

    @Override
    public boolean assignAlien(AlienColor alienColor) {
        return false;
    }

    @Override
    public boolean canSupportAlien(AlienColor alienColor) {
        return false;
    }

    public void initCrew() {
        this.crewMembers = 2;
    }
}