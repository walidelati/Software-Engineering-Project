package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.ship.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for loading tile configurations from JSON files.
 * This class provides methods to parse JSON data and construct a list of tiles
 * from the specified input file or game level. Tiles are created based on specific
 * types and attributes defined in the JSON content.
 */
public class TileLoader {
    public static List<Tile> loadTilesFromJson(String filename) {
        List<Tile> tiles = new ArrayList<>();
        InputStream is = TileLoader.class.getResourceAsStream("/json/" + filename);
        if (is == null) {
            throw new IllegalArgumentException("Il file JSON '" + filename
                + "' non è stato trovato nel percorso '/json/'. Controlla il nome del file e il percorso.");
        }
        JSONArray array = new JSONArray(new JSONTokener(is));
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String type = obj.getString("type").toUpperCase();
            if (type.equals("StarterCabin")) {
                continue;
            }
            Connector top = Connector.valueOf(obj.getString("topConnector"));
            Connector right = Connector.valueOf(obj.getString("rightConnector"));
            Connector bottom = Connector.valueOf(obj.getString("bottomConnector"));
            Connector left = Connector.valueOf(obj.getString("leftConnector"));
            String image = obj.getString("image");
            int x = 0, y = 0;
            Orientation orientation = Orientation.UP;
            Tile tile;
            switch (type) {
                case "CARGOHOLD" -> {
                    int size = obj.getInt("size");
                    tile = new CargoHold(x, y, orientation, top, right, bottom, left, size, image);
                }
                case "CARGOHOLDRED" -> {
                    int sizeRed = obj.getInt("size");
                    tile = new CargoHoldRed(x, y, orientation, top, right, bottom, left, sizeRed, image);
                }
                case "CANNON" -> {
                    int power = obj.getInt("power");
                    boolean isDouble = power == 2;
                    tile = new Cannon(x, y, orientation, top, right, bottom, left, isDouble, image);
                }
                case "ENGINE" -> {
                    int thrust = obj.getInt("thrust");
                    boolean isDouble = thrust == 2;
                    tile = new Engine(x, y, orientation, top, right, bottom, left, isDouble, image);
                }
                case "BATTERY" -> {
                    int pile = obj.getInt("piles");
                    tile = new Battery(x, y, orientation, top, right, bottom, left, pile, image);
                }
                case "STARTERCABIN" -> {
                    PlayerColor color = PlayerColor.valueOf(obj.getString("color").toUpperCase());
                    tile = new StarterCabin(x, y, orientation, top, right, bottom, left, color, image);
                }
                case "SHIELD" -> {
                    tile = new Shield(x, y, orientation, top, right, bottom, left, image);
                }
                case "LINKTILE" -> {
                    tile = new LinkTile(x, y, orientation, top, right, bottom, left, image);
                }
                case "CABIN" -> {
                    tile = new Cabin(x, y, orientation, top, right, bottom, left, image);
                }
                case "ALIENCABIN" -> {
                    AlienColor alien = AlienColor.valueOf(obj.getString("alienColor").toUpperCase());
                    tile = new AlienCabin(x, y, orientation, top, right, bottom, left, alien, image);
                }
                default -> throw new IllegalArgumentException("Unknown tile type: " + type);
            }
            tiles.add(tile);
        }
        return tiles;
    }

    public static List<Tile> loadTilesForLevel(BoardLevel level) {
        return loadTilesFromJson("tile.json");
    }
}