package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BatteryTest {
    @Test
    void constructor_Capacity2() {
        Battery battery = new Battery(1, 1, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, 2, "battery2.png");
        assertEquals(2, battery.getAvailable());
        assertEquals(2, battery.getCharge());
        assertEquals(TileType.BATTERY, battery.getType());
        assertFalse(battery.isEmpty());
    }

    @Test
    void constructor_Capacity3() {
        Battery battery = new Battery(1, 1, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, 3, "battery3.png");
        assertEquals(3, battery.getAvailable());
        assertEquals(3, battery.getCharge());
        assertFalse(battery.isEmpty());
    }

    @Test
    void constructor_InvalidCapacity_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> new Battery(0, 0, Orientation.UP, Connector.NONE,
            Connector.NONE, Connector.NONE, Connector.NONE, 1, "b1.png"));
        assertThrows(IllegalArgumentException.class, () -> new Battery(0, 0, Orientation.UP, Connector.NONE,
            Connector.NONE, Connector.NONE, Connector.NONE, 4, "b4.png"));
    }

    @Test
    void useBatteryAndConsume() {
        Battery battery = new Battery(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 2, "b.png");
        assertTrue(battery.canBeUsed());
        assertTrue(battery.useBattery());
        assertEquals(1, battery.getAvailable());
        assertFalse(battery.isEmpty());
        battery.consume();
        assertEquals(0, battery.getAvailable());
        assertTrue(battery.isEmpty());
        assertFalse(battery.canBeUsed());
        assertFalse(battery.useBattery());
        assertEquals(0, battery.getAvailable());
    }

    @Test
    void resetBattery() {
        Battery battery = new Battery(0, 0, Orientation.UP, Connector.NONE, Connector.NONE, Connector.NONE,
            Connector.NONE, 3, "b.png");
        battery.useBattery();
        battery.useBattery();
        assertEquals(1, battery.getAvailable());
        battery.reset();
        assertEquals(3, battery.getAvailable());
        assertFalse(battery.isEmpty());
    }
}