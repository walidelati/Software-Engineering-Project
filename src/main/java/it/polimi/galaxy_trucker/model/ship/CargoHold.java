package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.resource.CargoCube;

import java.util.ArrayList;
import java.util.List;

/**
 * The CargoHold class is responsible for managing the storage of cargo cubes
 * with specific capacities and conditions. It extends the functionality of
 * CargoHoldBase, inheriting base properties of a tile while adding specific
 * attributes and methods relevant to storing cargo cubes.
 */
public class CargoHold extends CargoHoldBase {
    protected final int capacity;
    protected final String image;
    private final List<CargoCube> storedCargo;

    public CargoHold(int x, int y, Orientation orientation, Connector top, Connector right, Connector bottom,
                     Connector left, int capacity, String image) {
        super(x, y, orientation, top, right, bottom, left, image);
        this.capacity = capacity;
        this.storedCargo = new ArrayList<>();
        this.image = image;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<CargoCube> getStoredCargo() {
        return storedCargo;
    }

    public boolean addCargo(CargoCube cube) {
        CargoValue color = cube.getColor();
        if (storedCargo.size() >= capacity)
            return false;
        if (color != CargoValue.YELLOW && color != CargoValue.GREEN && color != CargoValue.BLUE)
            return false;
        storedCargo.add(cube);
        return true;
    }

    public boolean isFull() {
        return storedCargo.size() >= capacity;
    }

    public boolean canStore(CargoValue color) {
        return !isFull() && (color == CargoValue.YELLOW || color == CargoValue.GREEN || color == CargoValue.BLUE);
    }

    public boolean store(CargoValue color) {
        if (canStore(color)) {
            storedCargo.add(new CargoCube(color));
            return true;
        }
        return false;
    }

    @Override
    public TileType getType() {
        return TileType.CARGOHOLD;
    }

    public boolean canStoreCargo(CargoValue color) {
        return !isFull() && (color == CargoValue.YELLOW || color == CargoValue.GREEN || color == CargoValue.BLUE);
    }

    @Override
    public boolean removeCargo(CargoCube cube) {
        if (cube == null) {
            return false;
        }
        return storedCargo.remove(cube);
    }
}