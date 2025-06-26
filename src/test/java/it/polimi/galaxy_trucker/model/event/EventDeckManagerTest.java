package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class EventDeckManagerTest {
    @Mock
    private GameController mockGameController;
    private List<Event> allTestEvents;
    private Event testFlightEvent1, testFlightEvent2, testFlightEvent3;
    private Event level2Event1, level2Event2, level2Event3, level2Event4;

    @BeforeEach
    void setUp() {
        testFlightEvent1 = new OpenSpace(Map.of("nameImage", "TF_I_OS1"));
        testFlightEvent2 = new MeteorShower(
            Map.of("nameImage", "TF_I_MS1", "direction", List.of("TOP"), "size", List.of(1)));
        testFlightEvent3 = new Planet(Map.of("nameImage", "TF_I_PL1", "cargo", Map.of("1", List.of("RED"))));
        level2Event1 = new Pirates(Map.of("nameImage", "L2_II_PI1", "requiredFirepower", 5));
        level2Event2 = new WarZone(Map.of("nameImage", "L2_II_WZ1", "leastCrewLosesDays", 2));
        level2Event3 = new Stardust(Map.of("nameImage", "L2_SD1_byClass"));
        level2Event4 = new Sabotage(Map.of("nameImage", "L2_SB1_byClass"));
        allTestEvents = new ArrayList<>(List.of(testFlightEvent1, testFlightEvent2, testFlightEvent3, level2Event1,
            level2Event2, level2Event3, level2Event4));
    }

    @Test
    void testConstructor_TestFlightMode() {
        List<Event> testFlightOnlyEvents = allTestEvents.stream()
            .filter(e -> "TEST_FLIGHT".equals(getEventTypeFromManagerLogic(e))).collect(Collectors.toList());
        EventDeckManager edm = new EventDeckManager(GameMode.TEST_FLIGHT, 2, testFlightOnlyEvents, mockGameController);
        assertTrue(edm.isFinalized(), "Test Flight deck should be finalized on creation");
        assertEquals(0, edm.getPredictablePilesCount());
        assertTrue(edm.getVisibleStacks().isEmpty());
        List<Event> drawnEvents = new ArrayList<>();
        while (edm.hasNext()) {
            drawnEvents.add(edm.nextEvent());
        }
        assertEquals(testFlightOnlyEvents.size(), drawnEvents.size());
        assertTrue(drawnEvents.containsAll(testFlightOnlyEvents));
    }

    @Test
    void testConstructor_Level2Mode_PilePreparation() {
        EventDeckManager edm = new EventDeckManager(GameMode.LEVEL_2, 2, allTestEvents, mockGameController);
        assertFalse(edm.isFinalized());
        assertEquals(3, edm.getPredictablePilesCount());
        assertFalse(edm.getVisibleStacks().isEmpty());
        assertEquals(3, edm.getVisibleStacks().size());
        List<Event> pile1 = edm.getPredictablePile(0);
        List<Event> pile2 = edm.getPredictablePile(1);
        List<Event> pile3 = edm.getPredictablePile(2);
        assertEquals(3, pile1.size(), "Pile 1 size expectation");
        assertEquals(2, pile2.size(), "Pile 2 size expectation");
        assertEquals(1, pile3.size(), "Pile 3 size expectation");
        assertTrue(pile1.stream().anyMatch(e -> "LEVEL_2".equals(getEventTypeFromManagerLogic(e))));
        assertTrue(pile1.stream().anyMatch(e -> "TEST_FLIGHT".equals(getEventTypeFromManagerLogic(e))));
    }

    @Test
    void testFinalizeDeck_Level2Mode() {
        EventDeckManager edm = new EventDeckManager(GameMode.LEVEL_2, 2, allTestEvents, mockGameController);
        assertFalse(edm.isFinalized());
        edm.finalizeDeck();
        assertTrue(edm.isFinalized());
        assertEquals(allTestEvents.size(), edm.getRemainingEvents());
        Event firstEvent = edm.nextEvent();
        assertNotNull(firstEvent);
        if (edm.getRemainingEvents() > 0) {
            boolean topIsL2 = "LEVEL_2".equals(getEventTypeFromManagerLogic(firstEvent));
            if (!topIsL2 && edm.getRemainingEvents() < (allTestEvents.size() - 1)) {
            }
            if (allTestEvents.stream().anyMatch(e -> "LEVEL_2".equals(getEventTypeFromManagerLogic(e)))) {
                assertEquals("LEVEL_2", getEventTypeFromManagerLogic(firstEvent),
                    "Top card of finalized Level 2 deck should ideally be a Level 2 event if L2 events exist.");
            }
        }
    }

    private String getEventTypeFromManagerLogic(Event event) {
        if (event instanceof Stardust || event instanceof Epidemic || event instanceof Sabotage
            || event instanceof Slavers || event instanceof CommodityShortage) {
            return "LEVEL_2";
        }
        if (event.getNameImage().contains("_II_"))
            return "LEVEL_2";
        if (event.getNameImage().contains("_I_"))
            return "TEST_FLIGHT";
        return "UNKNOWN";
    }

    private String getEventTypeFromAdventureJson_TestHelper(Event event) {
        if (event instanceof Stardust || event instanceof Epidemic || event instanceof Sabotage
            || event instanceof Slavers || event instanceof CommodityShortage) {
            return "LEVEL_2";
        }
        if (event.getNameImage().contains("_II_") || event.getNameImage().startsWith("L2_"))
            return "LEVEL_2";
        if (event.getNameImage().contains("_I_") || event.getNameImage().startsWith("TF_"))
            return "TEST_FLIGHT";
        return "UNKNOWN_IN_TEST_HELPER";
    }

    @Test
    void testNextEvent_HasNext_And_GetRemaining() {
        List<Event> singleEventList = List.of(testFlightEvent1);
        EventDeckManager edm = new EventDeckManager(GameMode.TEST_FLIGHT, 1, singleEventList, mockGameController);
        assertEquals(1, edm.getRemainingEvents());
        assertTrue(edm.hasNext());
        assertEquals(testFlightEvent1, edm.nextEvent());
        assertEquals(0, edm.getRemainingEvents());
        assertFalse(edm.hasNext());
        assertNull(edm.nextEvent());
    }
}