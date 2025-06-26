package it.polimi.galaxy_trucker.model.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import it.polimi.galaxy_trucker.model.enums.CargoValue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Utility class for handling various event-related data transformations and parsing operations.
 */
public class EventUtils {
    public static int getInt(Object value) {
        if (value instanceof Integer)
            return (Integer) value;
        return Integer.parseInt(value.toString());
    }

    public static List<Integer> getIntegerList(Object input) {
        List<Integer> result = new ArrayList<>();
        if (input instanceof JsonArray array) {
            for (JsonElement elem : array) {
                try {
                    String val = elem.getAsString();
                    int number = (int) Double.parseDouble(val);
                    result.add(number);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Valore non valido: " + elem);
                }
            }
        }
        return result;
    }

    public static List<String> getStringList(Object value) {
        if (!(value instanceof List<?>)) {
            throw new IllegalArgumentException("Il valore non è una lista.");
        }
        return ((List<?>) value).stream().map(Object::toString).collect(Collectors.toList());
    }

    public static List<CargoValue> parseCargoList(List<String> input) {
        return input.stream().map(s -> CargoValue.valueOf(s.toUpperCase())).toList();
    }
}