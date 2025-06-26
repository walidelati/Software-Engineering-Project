package it.polimi.galaxy_trucker.model.resource;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ResourceTest {
    @Test
    void testResource_Red() {
        Resource resource = new Resource(CargoValue.RED);
        assertEquals(CargoValue.RED, resource.getColor());
        assertEquals(4, resource.getValue());
    }

    @Test
    void testResource_Blue() {
        Resource resource = new Resource(CargoValue.BLUE);
        assertEquals(CargoValue.BLUE, resource.getColor());
        assertEquals(1, resource.getValue());
    }
}