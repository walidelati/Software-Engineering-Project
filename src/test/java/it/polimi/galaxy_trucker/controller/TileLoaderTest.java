package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.enums.AlienColor;
import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.TileType;
import it.polimi.galaxy_trucker.model.ship.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class TileLoaderTest {
    @Test
    void testLoadTilesFromJson_ValidFile() {
        List<Tile> tiles = TileLoader.loadTilesFromJson("test_tile.json");
        assertNotNull(tiles);
        assertEquals(10, tiles.size(),
            "TileLoader should load 10 tiles from test_tile.json, including StarterCabin as per current loader logic.");
        long starterCabinLoadedCount = tiles.stream().filter(t -> t.getType() == TileType.STARTERCABIN).count();
        assertEquals(1, starterCabinLoadedCount,
            "One StarterCabin should be loaded from test_tile.json due to current loader logic.");
        Optional<Tile> cannonOpt = tiles.stream().filter(t -> t.getType() == TileType.CANNON).findFirst();
        assertTrue(cannonOpt.isPresent());
        Cannon cannon = (Cannon) cannonOpt.get();
        assertFalse(cannon.isDouble());
        assertEquals(Connector.NONE, cannon.getTopConnector());
        assertEquals(Connector.SINGLE, cannon.getBottomConnector());
        Optional<Tile> engineOpt = tiles.stream().filter(t -> t.getType() == TileType.ENGINE).findFirst();
        assertTrue(engineOpt.isPresent());
        Engine engine = (Engine) engineOpt.get();
        assertTrue(engine.isDouble());
        assertEquals(Connector.UNIVERSAL, engine.getRightConnector());
        assertEquals(Connector.NONE, engine.getBottomConnector());
        Optional<Tile> cargoHoldOpt = tiles.stream().filter(t -> t.getType() == TileType.CARGOHOLD).findFirst();
        assertTrue(cargoHoldOpt.isPresent());
        CargoHold cargoHold = (CargoHold) cargoHoldOpt.get();
        assertEquals(3, cargoHold.getCapacity());
        assertEquals(Connector.SINGLE, cargoHold.getLeftConnector());
        Optional<Tile> batteryOpt = tiles.stream().filter(t -> t.getType() == TileType.BATTERY).findFirst();
        assertTrue(batteryOpt.isPresent());
        Battery battery = (Battery) batteryOpt.get();
        assertEquals(2, battery.getCharge());
        Optional<Tile> shieldOpt = tiles.stream().filter(t -> t.getType() == TileType.SHIELD).findFirst();
        assertTrue(shieldOpt.isPresent());
        Shield shield = (Shield) shieldOpt.get();
        assertEquals(Connector.UNIVERSAL, shield.getBottomConnector());
        Optional<Tile> linkTileOpt = tiles.stream().filter(t -> t.getType() == TileType.LINKTILE).findFirst();
        assertTrue(linkTileOpt.isPresent());
        LinkTile linkTile = (LinkTile) linkTileOpt.get();
        assertEquals(Connector.SINGLE, linkTile.getTopConnector());
        Optional<Tile> cabinOpt = tiles.stream()
            .filter(t -> t instanceof Cabin && !(t instanceof StarterCabin) && !(t instanceof AlienCabin))
            .findFirst();
        assertTrue(cabinOpt.isPresent());
        Cabin cabin = (Cabin) cabinOpt.get();
        assertEquals(Connector.DOUBLE, cabin.getRightConnector());
        Optional<Tile> alienCabinOpt = tiles.stream().filter(t -> t.getType() == TileType.ALIENCABIN).findFirst();
        assertTrue(alienCabinOpt.isPresent());
        AlienCabin alienCabin = (AlienCabin) alienCabinOpt.get();
        assertEquals(AlienColor.BROWN, alienCabin.getProvidesSupportForColor());
        assertEquals(Connector.UNIVERSAL, alienCabin.getLeftConnector());
        Optional<Tile> cargoHoldRedOpt = tiles.stream().filter(t -> t.getType() == TileType.CARGOHOLDRED).findFirst();
        assertTrue(cargoHoldRedOpt.isPresent());
        CargoHoldRed cargoHoldRed = (CargoHoldRed) cargoHoldRedOpt.get();
        assertEquals(1, cargoHoldRed.getCapacity());
        assertEquals(Connector.UNIVERSAL, cargoHoldRed.getLeftConnector());
    }

    @Test
    void testLoadTilesForLevel_LoadsDefaultFile() {
        List<Tile> tiles = TileLoader.loadTilesForLevel(BoardLevel.TEST_FLIGHT);
        assertNotNull(tiles);
        assertTrue(tiles.size() > 0, "Should load tiles from the default tile.json file");
        long starterCabinsCount = tiles.stream().filter(t -> t.getType() == TileType.STARTERCABIN).count();
        assertEquals(4, starterCabinsCount,
            "Asserting current behavior: TileLoader includes 4 StarterCabins from main tile.json.");
    }

    @Test
    void testLoadTilesFromJson_FileNotFound() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            TileLoader.loadTilesFromJson("non_existent_file.json");
        });
        assertTrue(exception.getMessage().contains("non è stato trovato nel percorso"));
    }
}