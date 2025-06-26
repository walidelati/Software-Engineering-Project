package it.polimi.galaxy_trucker.model.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ConnectorTest {
    @Test
    void testIsCompatibleWith_None() {
        assertFalse(Connector.NONE.isCompatibleWith(Connector.SINGLE));
        assertFalse(Connector.SINGLE.isCompatibleWith(Connector.NONE));
        assertFalse(Connector.NONE.isCompatibleWith(Connector.NONE));
    }

    @Test
    void testIsCompatibleWith_Single() {
        assertTrue(Connector.SINGLE.isCompatibleWith(Connector.SINGLE));
        assertFalse(Connector.SINGLE.isCompatibleWith(Connector.DOUBLE));
        assertTrue(Connector.SINGLE.isCompatibleWith(Connector.UNIVERSAL));
    }

    @Test
    void testIsCompatibleWith_Double() {
        assertTrue(Connector.DOUBLE.isCompatibleWith(Connector.DOUBLE));
        assertFalse(Connector.DOUBLE.isCompatibleWith(Connector.SINGLE));
        assertTrue(Connector.DOUBLE.isCompatibleWith(Connector.UNIVERSAL));
    }

    @Test
    void testIsCompatibleWith_Universal() {
        assertTrue(Connector.UNIVERSAL.isCompatibleWith(Connector.SINGLE));
        assertTrue(Connector.UNIVERSAL.isCompatibleWith(Connector.DOUBLE));
        assertTrue(Connector.UNIVERSAL.isCompatibleWith(Connector.UNIVERSAL));
    }

    @Test
    void testEnumValues() {
        assertEquals("UNIVERSAL", Connector.UNIVERSAL.name());
        assertEquals(4, Connector.values().length);
    }
}