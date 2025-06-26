package it.polimi.galaxy_trucker.model.resource;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CargoCubeTest {
    @Test
    void testCargoCube_Green() {
        CargoCube cube = new CargoCube(CargoValue.GREEN);
        assertEquals(CargoValue.GREEN, cube.getColor());
        assertEquals(2, cube.getValue());
    }

    @Test
    void testCargoCube_Yellow() {
        CargoCube cube = new CargoCube(CargoValue.YELLOW);
        assertEquals(CargoValue.YELLOW, cube.getColor());
        assertEquals(3, cube.getValue());
    }
}