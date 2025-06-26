package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.resource.CargoCube;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a red cargo hold tile in the game that can store a limited number of cargo cubes.
 * This class extends the base functionality provided by CargoHoldBase and implements specific
 * constraints and behavior for red cargo holds.
 *
 * A CargoHoldRed supports a predefined capacity of 1 or 2 slots, depending on the constructor parameters.
 * It manages its cargo storage, checking for fullness before adding new cargo, and provides
 * methods to add, remove, and check compatibility for storing cargo cubes.
 */
public class CargoHoldRed extends CargoHoldBase {
    private final int capacity;
    private final List<CargoCube> storedCargo;

    public CargoHoldRed(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                        Connector left, int capacity, String image) {
        super(x, y, orientation, top, right, bottom, left, image);
        if (capacity < 1 || capacity > 2)
            throw new IllegalArgumentException("CargoHoldRed può avere solo 1 o 2 slot");
        this.capacity = capacity;
        this.storedCargo = new ArrayList<>();
        this.image = image;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    @Override
    public List<CargoCube> getStoredCargo() {
        return new ArrayList<>(storedCargo);
    }

    public boolean addCargo(CargoCube cube) {
        if (cube == null) {
            return false;
        }
        if (isFull()) {
            return false;
        }
        storedCargo.add(cube);
        return true;
    }

    @Override
    public boolean canStore(CargoValue color) {
        return !isFull();
    }

    @Override
    public boolean isFull() {
        return storedCargo.size() >= capacity;
    }

    @Override
    public boolean store(CargoValue color) {
        if (canStore(color)) {
            storedCargo.add(new CargoCube(color));
            return true;
        }
        return false;
    }

    @Override
    public TileType getType() {
        return TileType.CARGOHOLDRED;
    }

    public boolean canStoreCargo(CargoValue color) {
        return canStore(color);
    }

    @Override
    public boolean removeCargo(CargoCube cube) {
        if (cube == null) {
            return false;
        }
        return storedCargo.remove(cube);
    }
}