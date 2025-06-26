package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.AlienColor;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a Cabin tile that can be part of a game structure.
 * The Cabin can host human crew members or an alien, depending on its configuration and state.
 * It also tracks supported alien life support systems, crew capacity, and its current occupants.
 *
 * The Cabin is a specialized type of {@link Tile}, with added functionality for managing occupants
 * and alien compatibility.
 */
public class Cabin extends Tile {
    public final Set<AlienColor> supportedAlienLifeSupport;
    private String image;
    protected int crewMembers;
    private AlienColor alien;

    public Cabin(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                 Connector left, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.image = image;
        this.crewMembers = 0;
        this.alien = null;
        this.supportedAlienLifeSupport = new HashSet<>();
        this.image = image; // Add this line

    }

    public void updateConnectedLifeSupport(AlienColor color, boolean isConnected) {
        if (isConnected) {
            supportedAlienLifeSupport.add(color);
        } else {
            supportedAlienLifeSupport.remove(color);
            if (this.alien == color) {
                removeAlien();
            }
        }
    }

    public boolean canSupportAlien(AlienColor alienColor) {
        return supportedAlienLifeSupport.contains(alienColor);
    }

    public int getCrewCapacity() {
        return 2;
    }

    public int getHumanCrewMembers() {
        return crewMembers;
    }

    public AlienColor getAlien() {
        return alien;
    }

    public boolean hasAlien() {
        return alien != null;
    }

    public boolean isOccupied() {
        return crewMembers > 0 || hasAlien();
    }

    public boolean isFull() {
        if (hasAlien())
            return true;
        return crewMembers >= getCrewCapacity();
    }

    public boolean assignAlien(AlienColor alienColor) {
        if (this instanceof StarterCabin)
            return false;
        if (canSupportAlien(alienColor) && !hasAlien()) {
            this.alien = alienColor;
            this.crewMembers = 0;
            return true;
        }
        return false;
    }

    public void removeAlien() {
        this.alien = null;
    }

    public int addHumanCrew(int number) {
        if (hasAlien())
            return 0;
        int canAdd = getCrewCapacity() - this.crewMembers;
        int actuallyAdded = Math.min(number, canAdd);
        this.crewMembers += actuallyAdded;
        return actuallyAdded;
    }

    public int removeHumanCrew(int number) {
        if (hasAlien())
            return 0;
        int actuallyRemoved = Math.min(number, this.crewMembers);
        this.crewMembers -= actuallyRemoved;
        return actuallyRemoved;
    }

    public boolean removeSingleCrewMember() {
        if (this.crewMembers > 0) {
            this.crewMembers--;
            return true;
        }
        if (this.alien != null) {
            this.alien = null;
            return true;
        }
        return false;
    }

    @Override
    public TileType getType() {
        if (this instanceof StarterCabin)
            return TileType.STARTERCABIN;
        return TileType.CABIN;
    }

    @Override
    public String getImage() {
        return image;
    }
}