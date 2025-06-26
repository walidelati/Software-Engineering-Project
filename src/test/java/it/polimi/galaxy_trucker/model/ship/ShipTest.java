package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ShipTest {
    private Ship ship;
    private BoardTemplate testBoardTemplate;
    @Mock
    private PlayerController mockPlayerController;

    @BeforeEach
    void setUp() {
        ship = new Ship();
        testBoardTemplate = BoardTemplate.TestFlightBoardTemplate();
        ship.generateStarterShip(BoardLevel.TEST_FLIGHT, PlayerColor.BLUE);
        lenient().when(mockPlayerController.chooseToUseBattery(anyString(), any(Tile.class))).thenReturn(true);
        lenient().when(mockPlayerController.chooseAlienToRemove(anyList())).thenAnswer(invocation -> {
            List<AlienColor> aliens = invocation.getArgument(0);
            return aliens.isEmpty() ? null : aliens.get(0);
        });
    }

    @Test
    void testGenerateStarterShip() {
        assertNotNull(ship.getBoard());
        assertEquals(PlayerColor.BLUE, ship.getPlayerColor());
        Coordinate starterPos = testBoardTemplate.getStarterCabinPosition();
        Tile starterTile = ship.getTileAt(starterPos);
        assertNotNull(starterTile);
        assertTrue(starterTile instanceof StarterCabin);
        assertEquals(TileType.STARTERCABIN, starterTile.getType());
        assertEquals(PlayerColor.BLUE, ((StarterCabin) starterTile).getPlayerColor());
        assertEquals(2, ((StarterCabin) starterTile).getHumanCrewMembers());
        assertEquals(1, ship.getComponentMap().size());
    }

    @Test
    void testPlaceTileIfValid_Success() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.UNIVERSAL,
            Connector.NONE, false, "e1.png");
        Coordinate placeCoord = testBoardTemplate.getStarterCabinPosition().getAdjacent(Direction.TOP);
        boolean placed = ship.placeTileIfValid(engine, placeCoord, Orientation.DOWN);
        assertTrue(placed);
        assertEquals(2, ship.getComponentMap().size());
        assertEquals(engine, ship.getTileAt(placeCoord));
        assertTrue(ship.validateStructure());
    }

    @Test
    void testPlaceTileIfValid_OccupiedCell() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.UNIVERSAL,
            Connector.NONE, false, "e1.png");
        Coordinate placeCoord = testBoardTemplate.getStarterCabinPosition();
        boolean placed = ship.placeTileIfValid(engine, placeCoord, Orientation.UP);
        assertFalse(placed);
        assertEquals(1, ship.getComponentMap().size());
    }

    @Test
    void testPlaceTileIfValid_InvalidBoardCell() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.UNIVERSAL,
            Connector.NONE, false, "e1.png");
        Coordinate invalidCoord = new Coordinate(0, 0);
        assertFalse(testBoardTemplate.getValidCells().contains(invalidCoord));
        boolean placed = ship.placeTileIfValid(engine, invalidCoord, Orientation.UP);
        assertFalse(placed);
    }

    @Test
    void testPlaceTileIfValid_FirstTileNotStarterCabin() {
        Ship newShip = new Ship();
        newShip.generateStarterShip(BoardLevel.TEST_FLIGHT, PlayerColor.BLUE);
        Ship freshEmptyShip = new Ship();
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.UNIVERSAL,
            Connector.NONE, false, "e1.png");
        Coordinate center = testBoardTemplate.getStarterCabinPosition();
        boolean placed = freshEmptyShip.placeTileIfValid(engine, center, Orientation.UP);
        assertFalse(placed,
            "First tile must be a StarterCabin. Also, newShip has no board, so placement checks might fail earlier.");
    }

    @Test
    void testPlaceTileIfValid_IncompatibleConnectors() {
        Cabin cabin = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, "c1.png");
        Coordinate placeCoord = testBoardTemplate.getStarterCabinPosition().getAdjacent(Direction.TOP);
        boolean placed = ship.placeTileIfValid(cabin, placeCoord, Orientation.DOWN);
        assertTrue(placed, "Cabin with SINGLE (top) should connect to Starter's UNIVERSAL (top of starter)");
        Cabin cabinIncompatible = new Cabin(0, 0, Orientation.UP, Connector.NONE, Connector.SINGLE,
            Connector.NONE, Connector.NONE, "c2.png");
        Coordinate placeCoordRight = testBoardTemplate.getStarterCabinPosition().getAdjacent(Direction.RIGHT);
        Ship freshShip = new Ship();
        freshShip.generateStarterShip(BoardLevel.TEST_FLIGHT, PlayerColor.RED);
        Cabin firstTile = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, "cabinA.png");
        assertFalse(freshShip.placeTileIfValid(firstTile, new Coordinate(3, 1), Orientation.UP),
            "Placing tile with N against U should fail to connect");
        freshShip = new Ship();
        freshShip.generateStarterShip(BoardLevel.TEST_FLIGHT, PlayerColor.RED);
        Cabin cabinA = new Cabin(0, 0, Orientation.UP, Connector.SINGLE, Connector.NONE, Connector.NONE,
            Connector.NONE, "cA.png");
        assertTrue(freshShip.placeTileIfValid(cabinA, new Coordinate(3, 1), Orientation.DOWN),
            "Placing Cabin A oriented DOWN failed");
        Cabin cabinB = new Cabin(0, 0, Orientation.UP, Connector.DOUBLE, Connector.NONE, Connector.NONE,
            Connector.NONE, "cB.png");
        assertFalse(freshShip.placeTileIfValid(cabinB, new Coordinate(3, 0), Orientation.DOWN),
            "Placing cabinB should fail due to no connection");
    }

    @Test
    void testPlaceTileIfValid_EngineExhaustBlocked() {
        Cabin cabin = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, "cabin_block.png");
        ship.placeTileIfValid(cabin, new Coordinate(3, 1), Orientation.UP);
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE, Connector.NONE,
            Connector.NONE, false, "eng_blocked.png");
        boolean placed = ship.placeTileIfValid(engine, new Coordinate(3, 0), Orientation.UP);
        assertFalse(placed, "Engine exhaust should be blocked");
    }

    @Test
    void testValidateStructure_And_RemoveComponent() {
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.UNIVERSAL, Connector.NONE, false, "e1.png");
        Coordinate engineCoord = testBoardTemplate.getStarterCabinPosition().getAdjacent(Direction.TOP);
        ship.placeTileIfValid(engine, engineCoord, Orientation.DOWN);
        assertTrue(ship.validateStructure());
        Cabin cabin = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE, Connector.NONE,
            Connector.NONE, "c1.png");
        Coordinate cabinCoord = engineCoord.getAdjacent(Direction.TOP);
        ship.placeTileIfValid(cabin, cabinCoord, Orientation.DOWN);
        assertTrue(ship.validateStructure());
        assertEquals(3, ship.getComponentMap().size());
        Tile removedEngine = ship.removeComponent(engineCoord);
        assertNotNull(removedEngine);
        assertEquals(engine, removedEngine);
        assertEquals(2, ship.getComponentMap().size());
        assertFalse(ship.validateStructure(), "Ship should be fragmented now, cabin disconnected from starter");
        assertNull(ship.removeComponent(new Coordinate(0, 0)));
    }

    @Test
    void testAddAndRemoveAlienToCabin() {
        Cabin regularCabin = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, "reg_cabin.png");
        Coordinate cabinCoord = new Coordinate(2, 2);
        assertTrue(ship.placeTileIfValid(regularCabin, cabinCoord, Orientation.RIGHT),
            "Placing regular cabin for alien test failed");
        regularCabin.updateConnectedLifeSupport(AlienColor.PURPLE, true);
        assertTrue(regularCabin.canSupportAlien(AlienColor.PURPLE));
        boolean added = ship.addAlienToCabin(AlienColor.PURPLE, regularCabin);
        assertTrue(added);
        assertTrue(regularCabin.hasAlien());
        assertEquals(AlienColor.PURPLE, regularCabin.getAlien());
        assertTrue(ship.getAliensOnBoard().contains(AlienColor.PURPLE));
        assertEquals(1, ship.getTotalAlienCrew());
        boolean addedAgain = ship.addAlienToCabin(AlienColor.PURPLE, regularCabin);
        assertTrue(addedAgain, "Adding same alien to same cabin should be fine or no-op success");
        assertEquals(1, ship.getAliensOnBoard().size());
        ship.removeAlienFromCabin(regularCabin);
        assertFalse(regularCabin.hasAlien());
        assertFalse(ship.getAliensOnBoard().contains(AlienColor.PURPLE));
        assertEquals(0, ship.getTotalAlienCrew());
    }

    @Test
    void testTryRemoveCrew_HumansAndAliens() {
        StarterCabin starter = (StarterCabin) ship.getTileAt(testBoardTemplate.getStarterCabinPosition());
        starter.initCrew();
        assertEquals(2, ship.getTotalHumanCrew());
        Cabin c1 = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, "c1.png");
        assertTrue(ship.placeTileIfValid(c1, new Coordinate(3, 1), Orientation.DOWN), "Placing C1 failed");
        c1.addHumanCrew(2);
        Cabin c2_alien = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, "c2.png");
        assertTrue(ship.placeTileIfValid(c2_alien, new Coordinate(3, 0), Orientation.DOWN),
            "Placing C2_alien failed");
        c2_alien.updateConnectedLifeSupport(AlienColor.BROWN, true);
        ship.addAlienToCabin(AlienColor.BROWN, c2_alien);
        assertEquals(4, ship.getTotalHumanCrew());
        assertEquals(1, ship.getTotalAlienCrew());
        assertEquals(5, ship.getTotalCrew());
        boolean removed3 = ship.tryRemoveCrew(3, mockPlayerController);
        assertTrue(removed3);
        assertEquals(1, ship.getTotalHumanCrew());
        assertEquals(0, c1.getHumanCrewMembers());
        assertEquals(1, starter.getHumanCrewMembers());
        assertEquals(1, ship.getTotalAlienCrew());
        assertEquals(2, ship.getTotalCrew());
        boolean removed2more = ship.tryRemoveCrew(2, mockPlayerController);
        assertTrue(removed2more);
        assertEquals(0, ship.getTotalHumanCrew());
        assertEquals(0, ship.getTotalAlienCrew());
        assertEquals(0, ship.getTotalCrew());
        assertFalse(c2_alien.hasAlien());
    }

    @Test
    void testCargoManagement_GenericAndRedCargo() {
        CargoHold generalHold = new CargoHold(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.NONE, Connector.NONE, 2, "gh.png");
        assertTrue(ship.placeTileIfValid(generalHold, new Coordinate(2, 2), Orientation.RIGHT),
            "Placing generalHold failed");
        CargoHoldRed redHold = new CargoHoldRed(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.NONE, Connector.NONE, 1, "rh.png");
        assertTrue(ship.placeTileIfValid(redHold, new Coordinate(3, 1), Orientation.DOWN),
            "Placing redHold failed");
        assertTrue(ship.canStoreCargo(CargoValue.BLUE));
        assertTrue(ship.canStoreCargo(CargoValue.RED));
        ship.addCargo(CargoValue.BLUE);
        assertEquals(1, generalHold.getStoredCargo().size());
        assertEquals(CargoValue.BLUE, generalHold.getStoredCargo().get(0).getColor());
        ship.addCargo(CargoValue.RED);
        assertEquals(1, redHold.getStoredCargo().size());
        assertEquals(CargoValue.RED, redHold.getStoredCargo().get(0).getColor());
        assertTrue(redHold.isFull());
        assertFalse(ship.canStoreCargo(CargoValue.RED), "Red hold is full, no other compatible holds");
        ship.addCargo(CargoValue.GREEN);
        assertEquals(2, generalHold.getStoredCargo().size());
        assertTrue(generalHold.isFull());
        assertFalse(ship.canStoreCargo(CargoValue.YELLOW), "General hold full");
        assertEquals(3, ship.getAllCargo().size());
        int removedCount = ship.removeHighestValueCargo(1);
        assertEquals(1, removedCount);
        assertEquals(0, redHold.getStoredCargo().size());
        assertEquals(2, ship.getAllCargo().size());
    }

    @Test
    void testCalculateExposedConnectors() {
        assertEquals(4, ship.calculateExposedConnectors());
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.UNIVERSAL, Connector.NONE, false, "e.png");
        ship.placeTileIfValid(engine, new Coordinate(3, 3), Orientation.UP);
        assertEquals(4, ship.calculateExposedConnectors());
        Cabin cabin = new Cabin(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.UNIVERSAL, Connector.NONE,
            Connector.UNIVERSAL, "c.png");
        ship.placeTileIfValid(cabin, new Coordinate(4, 2), Orientation.UP);
        assertEquals(5, ship.calculateExposedConnectors());
    }

    @Test
    void testDestroyTile_ReducesComponentCount_AddsToLostPile() {
        Coordinate starterPos = ship.getBoard().getStarterCabinPosition();
        Engine engine = new Engine(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.UNIVERSAL, Connector.NONE, false, "e1.png");
        Coordinate engineCoord = starterPos.getAdjacent(Direction.TOP);
        ship.placeTileIfValid(engine, engineCoord, Orientation.DOWN);
        assertEquals(2, ship.getComponentMap().size());
        assertEquals(0, ship.getLostComponentsCount());
        ship.destroyTile(engineCoord);
        assertEquals(1, ship.getComponentMap().size());
        assertEquals(1, ship.getLostComponentsCount());
        assertTrue(ship.getLostComponentsPile().contains(engine));
        assertNull(ship.getTileAt(engineCoord));
    }

    @Test
    void testTryConsumeBatteryFromShipWidePool() {
        assertFalse(ship.tryConsumeBatteryFromShipWidePool(), "No batteries initially");
        Battery batteryTile = new Battery(0, 0, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.NONE, Connector.NONE, 2, "b.png");
        assertTrue(ship.placeTileIfValid(batteryTile, new Coordinate(2, 2), Orientation.RIGHT),
            "Placing batteryTile failed");
        assertEquals(2, batteryTile.getAvailable());
        assertTrue(ship.tryConsumeBatteryFromShipWidePool());
        assertEquals(1, batteryTile.getAvailable());
        assertTrue(ship.tryConsumeBatteryFromShipWidePool());
        assertEquals(0, batteryTile.getAvailable());
        assertFalse(ship.tryConsumeBatteryFromShipWidePool(), "Battery should be empty");
    }
}