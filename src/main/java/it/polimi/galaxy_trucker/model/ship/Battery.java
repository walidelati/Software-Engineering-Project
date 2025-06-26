package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;

/**
 * Represents a Battery tile with a specific capacity and available charge.
 * A Battery can be consumed, reset to its full capacity, and toggled in usage based on its state.
 * Inherits properties and behaviors from the Tile class.
 */
public class Battery extends Tile {
    private final int capacity;
    private int available;

    public Battery(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                   Connector left, int capacity, String image) {
        super(x, y, orientation, top, right, bottom, left);
        if (capacity < 2 || capacity > 3)
            throw new IllegalArgumentException("Le pile possono contenere solo 2 o 3 batterie");
        this.capacity = capacity;
        this.available = capacity;
        this.image = image; // Add this line

    }

    public int getAvailable() {
        return available;
    }

    public boolean useBattery() {
        if (available > 0) {
            available--;
            return true;
        }
        return false;
    }

    public boolean canBeUsed() {
        return available > 0;
    }

    public void consume() {
        if (available >= 1) {
            available--;
        }
    }

    public boolean isEmpty() {
        return available == 0;
    }

    public void reset() {
        this.available = capacity;
    }

    @Override
    public TileType getType() {
        return TileType.BATTERY;
    }

    public int getCharge() {
        return available;
    }
}