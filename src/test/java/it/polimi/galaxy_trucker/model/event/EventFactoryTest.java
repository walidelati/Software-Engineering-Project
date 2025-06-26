package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.model.enums.GameMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EventFactoryTest {
    @Test
    void testLoadEventsFromJson_TestFlightMode() {
        List<Event> events = EventFactory.loadEventsFromJson("test_AdventureTiles.json", GameMode.TEST_FLIGHT);
        assertNotNull(events);
        assertEquals(2, events.stream().filter(e -> e instanceof OpenSpace || e instanceof MeteorShower).count());
        assertEquals(1, events.stream().filter(e -> e instanceof OpenSpace).count());
        assertEquals(1, events.stream().filter(e -> e instanceof MeteorShower).count());
        long testFlightEventsCount = events.stream()
            .filter(e -> "TEST_FLIGHT".equals(getEventTypeFromAdventureJsonData(e))).count();
        assertEquals(2, testFlightEventsCount,
            "Should load only explicit TEST_FLIGHT types for TEST_FLIGHT mode from the valid ones");
    }

    @Test
    void testLoadEventsFromJson_Level2Mode() {
        List<Event> events = EventFactory.loadEventsFromJson("test_AdventureTiles.json", GameMode.LEVEL_2);
        assertNotNull(events);
        assertEquals(4, events.size(), "Should load TEST_FLIGHT and LEVEL_2 types for LEVEL_2 mode");
        assertTrue(events.stream().anyMatch(e -> e instanceof OpenSpace));
        assertTrue(events.stream().anyMatch(e -> e instanceof MeteorShower));
        assertTrue(events.stream().anyMatch(e -> e instanceof Pirates));
        assertTrue(events.stream().anyMatch(e -> e instanceof WarZone));
        assertFalse(events.stream().anyMatch(e -> e instanceof Planet),
            "Planet (LEVEL_I) should not be loaded for LEVEL_2 based on strict reading of current factory logic.");
    }

    @Test
    void testLoadEventsFromJson_FileNotFound() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            EventFactory.loadEventsFromJson("non_existent_adventure_tiles.json", GameMode.TEST_FLIGHT);
        });
        assertTrue(exception.getMessage().contains("non è stato trovato nel percorso"));
    }

    private String getEventTypeFromAdventureJsonData(Event event) {
        if (event.getNameImage().contains("_II_"))
            return "LEVEL_2";
        if (event.getNameImage().contains("_I_"))
            return "TEST_FLIGHT";
        if (event instanceof Stardust || event instanceof Epidemic || event instanceof Sabotage
            || event instanceof Slavers || event instanceof CommodityShortage) {
            return "LEVEL_2";
        }
        return "UNKNOWN_FOR_HELPER";
    }
}