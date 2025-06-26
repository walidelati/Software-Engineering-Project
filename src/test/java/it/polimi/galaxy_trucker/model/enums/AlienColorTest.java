package it.polimi.galaxy_trucker.model.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AlienColorTest {
    @Test
    void testBoostsFirepower() {
        assertTrue(AlienColor.PURPLE.boostsFirepower());
        assertFalse(AlienColor.BROWN.boostsFirepower());
    }

    @Test
    void testBoostsThrust() {
        assertFalse(AlienColor.PURPLE.boostsThrust());
        assertTrue(AlienColor.BROWN.boostsThrust());
    }

    @Test
    void testEnumValues() {
        assertEquals("PURPLE", AlienColor.PURPLE.name());
        assertEquals("BROWN", AlienColor.BROWN.name());
        assertEquals(2, AlienColor.values().length);
    }
}