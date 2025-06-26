package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.model.enums.GameMode;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A factory class responsible for creating and loading event data used in the game.
 * The events are loaded from JSON files and are filtered based on the specified game mode.
 * This class provides methods for parsing JSON files, instantiating appropriate event
 * objects, and filtering events by their compatibility with the current game mode.
 */
public class EventFactory {
    public static List<Event> loadEventsFromJson(String filename, GameMode mode) {
        List<Event> events = new ArrayList<>();
        InputStream is = EventFactory.class.getResourceAsStream("/json/" + filename);
        if (is == null) {
            throw new IllegalArgumentException("Il file JSON '" + filename
                + "' non è stato trovato nel percorso '/json/'. Controlla il nome del file e il percorso.");
        }
        JSONArray array = new JSONArray(new JSONTokener(is));
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String typeFromFile = obj.getString("type").toUpperCase();
            boolean loadEvent = false;
            if (mode == GameMode.TEST_FLIGHT && typeFromFile.equals(GameMode.TEST_FLIGHT.name())) {
                loadEvent = true;
            } else if (mode == GameMode.LEVEL_2 && (typeFromFile.equals(GameMode.LEVEL_2.name())
                || typeFromFile.equals("LEVEL_I") || typeFromFile.equals(GameMode.TEST_FLIGHT.name()))) {
                if (typeFromFile.equals(mode.name())
                    || (mode == GameMode.LEVEL_2 && typeFromFile.equals(GameMode.TEST_FLIGHT.name()))) {
                    loadEvent = true;
                }
            }
            if (!loadEvent) {
                continue;
            }
            String eventType = obj.getString("event");
            Map<String, Object> eventData = obj.toMap();
            Event event = switch (eventType) {
                case "OpenSpace" -> new OpenSpace(eventData);
                case "MeteorShower" -> new MeteorShower(eventData);
                case "Planet" -> new Planet(eventData);
                case "AbandonedStation" -> new AbandonedStation(eventData);
                case "AbandonedShip" -> new AbandonedShip(eventData);
                case "Pirates" -> new Pirates(eventData);
                case "Smugglers" -> new Smugglers(eventData);
                case "WarZone" -> new WarZone(eventData);
                case "Stardust" -> new Stardust(eventData);
                case "Epidemic" -> new Epidemic(eventData);
                case "Sabotage" -> new Sabotage(eventData);
                case "CommodityShortage" -> new CommodityShortage(eventData);
                case "Slavers" -> new Slavers(eventData);
                default -> throw new IllegalArgumentException(
                    "Evento sconosciuto: " + eventType + " nel file " + filename + " per la modalità " + mode);
            };
            events.add(event);
        }
        return events;
    }

    public static List<Event> loadEventsForLevel(GameMode mode) {
        return loadEventsFromJson("AdventureTiles.json", mode);
    }
}