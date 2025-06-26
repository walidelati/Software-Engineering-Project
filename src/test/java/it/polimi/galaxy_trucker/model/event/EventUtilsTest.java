package it.polimi.galaxy_trucker.model.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EventUtilsTest {
    @Test
    void testGetInt() {
        assertEquals(5, EventUtils.getInt(5));
        assertEquals(10, EventUtils.getInt("10"));
    }

    @Test
    void testGetIntegerList_FromJsonArray() {
        JsonArray array = new JsonArray();
        array.add(new JsonPrimitive("1"));
        array.add(new JsonPrimitive("2.0"));
        array.add(new JsonPrimitive(3));
        List<Integer> result = EventUtils.getIntegerList(array);
        assertEquals(List.of(1, 2, 3), result);
    }

    @Test
    void testGetIntegerList_FromJavaList_ReturnsEmptyForNonJsonArray() {
        List<String> javaList = new ArrayList<>(List.of("1", "2"));
        List<Integer> result = EventUtils.getIntegerList(javaList);
        assertTrue(result.isEmpty(), "Should return an empty list for non-JsonArray input.");
    }

    @Test
    void testGetStringList_FromListOfStrings() {
        List<Object> input = new ArrayList<>();
        input.add("Hello");
        input.add("World");
        List<String> expected = List.of("Hello", "World");
        assertEquals(expected, EventUtils.getStringList(input));
    }

    @Test
    void testGetStringList_FromListOfMixedTypes() {
        List<Object> input = new ArrayList<>();
        input.add("Test");
        input.add(123);
        input.add(true);
        List<String> expected = List.of("Test", "123", "true");
        assertEquals(expected, EventUtils.getStringList(input));
    }

    @Test
    void testGetStringList_NonListInput_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            EventUtils.getStringList("NotAList");
        });
    }

    @Test
    void testParseCargoList() {
        List<String> input = List.of("RED", "blue", "GREEN", "YeLlOw");
        List<CargoValue> expected = List.of(CargoValue.RED, CargoValue.BLUE, CargoValue.GREEN, CargoValue.YELLOW);
        assertEquals(expected, EventUtils.parseCargoList(input));
    }

    @Test
    void testParseCargoList_InvalidValue_ThrowsException() {
        List<String> input = List.of("RED", "INVALID_COLOR");
        assertThrows(IllegalArgumentException.class, () -> {
            EventUtils.parseCargoList(input);
        });
    }
}