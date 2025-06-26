package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.resource.CargoCube;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CargoHoldTest {
    private CargoHold hold;

    @BeforeEach
    void setUp() {
        hold = new CargoHold(0, 0, Orientation.UP, Connector.NONE, Connector.SINGLE, Connector.NONE, Connector.NONE, 2,
            "hold.png");
    }

    @Test
    void testInitialState() {
        assertEquals(2, hold.getCapacity());
        assertTrue(hold.getStoredCargo().isEmpty());
        assertFalse(hold.isFull());
        assertEquals(TileType.CARGOHOLD, hold.getType());
    }

    @Test
    void testStoreAndCanStore_ValidCargo() {
        assertTrue(hold.canStore(CargoValue.BLUE));
        assertTrue(hold.store(CargoValue.BLUE));
        assertEquals(1, hold.getStoredCargo().size());
        assertEquals(CargoValue.BLUE, hold.getStoredCargo().get(0).getColor());
        assertFalse(hold.isFull());
        assertTrue(hold.canStore(CargoValue.GREEN));
        assertTrue(hold.store(CargoValue.GREEN));
        assertEquals(2, hold.getStoredCargo().size());
        assertTrue(hold.isFull());
        assertFalse(hold.canStore(CargoValue.YELLOW));
        assertFalse(hold.store(CargoValue.YELLOW));
    }

    @Test
    void testStoreAndCanStore_InvalidCargoType() {
        assertFalse(hold.canStore(CargoValue.RED));
        assertFalse(hold.store(CargoValue.RED));
        assertTrue(hold.getStoredCargo().isEmpty());
    }

    @Test
    void testAddCargo_Valid() {
        CargoCube blueCube = new CargoCube(CargoValue.BLUE);
        assertTrue(hold.addCargo(blueCube));
        assertEquals(1, hold.getStoredCargo().size());
        assertTrue(hold.getStoredCargo().contains(blueCube));
    }

    @Test
    void testAddCargo_InvalidType() {
        CargoCube redCube = new CargoCube(CargoValue.RED);
        assertFalse(hold.addCargo(redCube));
        assertTrue(hold.getStoredCargo().isEmpty());
    }

    @Test
    void testAddCargo_Full() {
        hold.store(CargoValue.YELLOW);
        hold.store(CargoValue.GREEN);
        assertTrue(hold.isFull());
        CargoCube blueCube = new CargoCube(CargoValue.BLUE);
        assertFalse(hold.addCargo(blueCube));
        assertEquals(2, hold.getStoredCargo().size());
    }

    @Test
    void testRemoveCargo() {
        CargoCube blueCube = new CargoCube(CargoValue.BLUE);
        CargoCube greenCube = new CargoCube(CargoValue.GREEN);
        hold.addCargo(blueCube);
        hold.addCargo(greenCube);
        assertEquals(2, hold.getStoredCargo().size());
        assertTrue(hold.removeCargo(blueCube));
        assertEquals(1, hold.getStoredCargo().size());
        assertFalse(hold.getStoredCargo().contains(blueCube));
        assertTrue(hold.getStoredCargo().contains(greenCube));
        assertFalse(hold.removeCargo(null));
        assertFalse(hold.removeCargo(new CargoCube(CargoValue.YELLOW)));
    }
}