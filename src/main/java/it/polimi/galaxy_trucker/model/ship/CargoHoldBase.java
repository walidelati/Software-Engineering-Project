package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.resource.CargoCube;

import java.util.List;

/**
 * An abstract base class that represents a cargo hold tile in the game. This class
 * inherits from the Tile class and adds the functionality necessary for managing the
 * storage of cargo cubes. Subclasses of CargoHoldBase are expected to implement methods
 * specific to their storage behavior and capacity constraints.
 *
 * Provides a foundation for cargo holds with specific orientation, connectors, and an
 * associated image. It defines abstract methods to be implemented for managing cargo
 * storage functionality.
 */
public abstract class CargoHoldBase extends Tile {
    public CargoHoldBase(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                         Connector left, String image) {
        super(x, y, orientation, top, right, bottom, left);
        this.image = image; // Add this line

    }

    public abstract int getCapacity();

    public abstract List<CargoCube> getStoredCargo();

    public abstract boolean canStore(CargoValue color);

    public abstract boolean isFull();

    public abstract boolean store(CargoValue color);

    public abstract boolean removeCargo(CargoCube cube);
}