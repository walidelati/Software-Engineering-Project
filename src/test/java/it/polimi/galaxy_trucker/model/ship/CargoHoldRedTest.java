package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.resource.CargoCube;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CargoHoldRedTest {
    @Test
    void constructor_Capacity1() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 1, "rh1.png");
        assertEquals(1, hold.getCapacity());
        assertEquals(TileType.CARGOHOLDRED, hold.getType());
        assertTrue(hold.getStoredCargo().isEmpty());
    }

    @Test
    void constructor_Capacity2() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 2, "rh2.png");
        assertEquals(2, hold.getCapacity());
    }

    @Test
    void constructor_InvalidCapacity_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE,
            Connector.NONE, Connector.NONE, Connector.NONE, 0, "rh_inv.png"));
        assertThrows(IllegalArgumentException.class, () -> new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE,
            Connector.NONE, Connector.NONE, Connector.NONE, 3, "rh_inv.png"));
    }

    @Test
    void testStoreAndCanStore_RedCargo() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 1, "rh.png");
        assertTrue(hold.canStore(CargoValue.RED));
        assertTrue(hold.store(CargoValue.RED));
        assertEquals(1, hold.getStoredCargo().size());
        assertEquals(CargoValue.RED, hold.getStoredCargo().get(0).getColor());
        assertTrue(hold.isFull());
        assertFalse(hold.canStore(CargoValue.GREEN));
        assertFalse(hold.store(CargoValue.GREEN));
    }

    @Test
    void testStoreAndCanStore_GreenCargoInRedHold() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 1, "rh.png");
        assertTrue(hold.canStore(CargoValue.GREEN));
        assertTrue(hold.store(CargoValue.GREEN));
        assertEquals(1, hold.getStoredCargo().size());
        assertEquals(CargoValue.GREEN, hold.getStoredCargo().get(0).getColor());
    }

    @Test
    void testAddCargo() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 2, "rh.png");
        CargoCube redCube = new CargoCube(CargoValue.RED);
        CargoCube greenCube = new CargoCube(CargoValue.GREEN);
        assertTrue(hold.addCargo(redCube));
        assertTrue(hold.getStoredCargo().contains(redCube));
        assertTrue(hold.addCargo(greenCube));
        assertTrue(hold.getStoredCargo().contains(greenCube));
        assertTrue(hold.isFull());
        assertFalse(hold.addCargo(new CargoCube(CargoValue.BLUE)));
    }

    @Test
    void testRemoveCargo() {
        CargoHoldRed hold = new CargoHoldRed(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 1, "rh.png");
        CargoCube redCube = new CargoCube(CargoValue.RED);
        hold.addCargo(redCube);
        assertTrue(hold.removeCargo(redCube));
        assertTrue(hold.getStoredCargo().isEmpty());
        assertFalse(hold.removeCargo(redCube));
    }
}