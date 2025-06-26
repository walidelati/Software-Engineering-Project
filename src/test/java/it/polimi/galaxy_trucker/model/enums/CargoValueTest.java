package it.polimi.galaxy_trucker.model.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CargoValueTest {
    @Test
    void testGetWorth() {
        assertEquals(4, CargoValue.RED.getWorth());
        assertEquals(3, CargoValue.YELLOW.getWorth());
        assertEquals(2, CargoValue.GREEN.getWorth());
        assertEquals(1, CargoValue.BLUE.getWorth());
    }

    @Test
    void testEnumValues() {
        assertEquals("RED", CargoValue.RED.name());
        assertEquals(4, CargoValue.values().length);
    }
}