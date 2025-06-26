package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.resource.CargoCube;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents a ship that the player uses in the game. The ship is composed of various components,
 * mounted on a board, and is customizable based on the player's color and game level. It manages
 * resources, crew, cargo, and various gameplay mechanics such as tile placement, validation, and
 * special abilities from aliens or components.
 *
 * The ship also enforces game rules regarding component connections, life support systems,
 * exposed connectors, and compatibility between components, ensuring a proper gameplay experience.
 *
 * Fields:
 * - GRID_WIDTH and GRID_HEIGHT define the dimensions of the board where components can be placed.
 * - components store the tiles currently attached to the ship.
 * - aliensOnBoard is a list of aliens currently on the ship.
 * - lostComponentsPile tracks tiles that have been removed from or destroyed on the ship.
 * - playerColor represents the customization color associated with this player's ship.
 * - board is the board on which the ship components are placed.
 * - credits store the player's available in-game currency.
 */
public class Ship {
    public static final int GRID_WIDTH = 7;
    public static final int GRID_HEIGHT = 5;
    private final Map<Coordinate, Tile> components = new HashMap<>();
    private final List<AlienColor> aliensOnBoard = new ArrayList<>();
    private final List<Tile> lostComponentsPile = new ArrayList<>();
    private PlayerColor playerColor;
    private BoardTemplate board;
    private int credits = 0;

    public Ship() {
    }

    /**
     * Initializes the player's ship with a starter cabin and components based on the specified board level
     * and player color. The method sets up the starter cabin in the designated position on the board
     * and associates it with the player's color.
     *
     * @param level The level of the board to generate the ship for. Determines the layout and valid positions
     *              on the board.
     * @param color The color representing the player. Determines the customization and appearance of the
     *              starter cabin.
     * @throws IllegalStateException If the board template for the specified level cannot be loaded.
     */
    public void generateStarterShip(BoardLevel level, PlayerColor color) {
        this.board = BoardTemplate.getTemplate(level, color);
        if (this.board == null) {
            throw new IllegalStateException("BoardTemplate could not be loaded for level: " + level);
        }
        this.playerColor = color;
        Coordinate center = board.getStarterCabinPosition();
        String starterCabinImage = "0.png";
        switch (color) {
            case RED:
                starterCabinImage = "1.png";
                break;
            case YELLOW:
                starterCabinImage = "2.png";
                break;
            case GREEN:
                starterCabinImage = "3.png";
                break;
            case BLUE:
            default:
                starterCabinImage = "0.png";
                break;
        }
        StarterCabin starter = new StarterCabin(center.getX(), center.getY(), Orientation.UP, Connector.UNIVERSAL,
            Connector.UNIVERSAL, Connector.UNIVERSAL, Connector.UNIVERSAL, color, starterCabinImage);
        placeTileInternal(starter, center);
    }

    private void placeTileInternal(Tile tile, Coordinate coord) {
        if (components.containsKey(coord)) {
            throw new IllegalArgumentException("Internal placement error: Position " + coord + " already occupied.");
        }
        components.put(coord, tile);
        if (tile instanceof StarterCabin) {
            ((StarterCabin) tile).initCrew();
        }
    }

    public Tile getTileAt(Coordinate position) {
        return components.get(position);
    }

    public Map<Coordinate, Tile> getComponentMap() {
        return Collections.unmodifiableMap(components);
    }

    public List<Tile> getLostComponentsPile() {
        return Collections.unmodifiableList(lostComponentsPile);
    }

    public int getLostComponentsCount() {
        return lostComponentsPile.size();
    }

    public void addLostComponent(Tile tile) {
        if (tile != null) {
            this.lostComponentsPile.add(tile);
        }
    }

    /**
     * Attempts to place a tile on the ship at the specified coordinate with the given orientation if the placement
     * is valid according to the game's rules. Validates various conditions such as starting tile requirements,
     * connection compatibility, and restrictions for specific tile types like engines and cannons.
     *
     * @param tile         The tile to be placed on the ship. Must not be null.
     * @param coord        The coordinate where the tile is to be placed. Must be within valid bounds of the board.
     * @param orientation  The orientation to apply to the tile during placement.
     * @return true if the tile is successfully placed, false if the placement is invalid based on the rules.
     */
    public boolean placeTileIfValid(Tile tile, Coordinate coord, Orientation orientation) {
        if (tile == null)
            return false;
        if (components.containsKey(coord)) {
            System.err.println("Placement Error: Cell " + coord + " is already occupied by "
                + components.get(coord).getType() + ".");
            return false;
        }
        if (board != null && !board.getValidCells().contains(coord)) {
            System.err.println("Placement Error: Cell " + coord + " is not a valid building cell on this board.");
            return false;
        }
        if (tile instanceof StarterCabin && components.values().stream().anyMatch(t -> t instanceof StarterCabin)) {
            System.err.println("Placement Error: Cannot place a second StarterCabin.");
            return false;
        }
        tile.setOrientation(orientation);
        boolean hasAtLeastOneValidConnectionToExistingShip = false;
        boolean allTouchingConnectorsAreCompatible = true;
        if (components.isEmpty()) {
            if (!(tile instanceof StarterCabin)) {
                System.err.println("Placement Error: The first tile placed must be a StarterCabin.");
                return false;
            }
            hasAtLeastOneValidConnectionToExistingShip = true;
        } else {
            for (Direction dir : Direction.values()) {
                Coordinate adjacentCoord = coord.getAdjacent(dir);
                Tile adjacentTile = components.get(adjacentCoord);
                if (adjacentTile != null) {
                    Connector thisSideConnector = tile.getConnector(dir);
                    Connector otherSideConnector = adjacentTile.getConnector(dir.getOpposite());
                    if (thisSideConnector.isCompatibleWith(otherSideConnector)) {
                        hasAtLeastOneValidConnectionToExistingShip = true;
                    } else {
                        if (thisSideConnector != Connector.NONE && otherSideConnector != Connector.NONE) {
                            System.err.println("Placement Error: Incompatible connectors. " + tile.getType() + "@"
                                + coord + " (side " + dir + ", connector " + thisSideConnector + ") vs "
                                + adjacentTile.getType() + "@" + adjacentCoord + " (side " + dir.getOpposite()
                                + ", connector " + otherSideConnector + ").");
                            allTouchingConnectorsAreCompatible = false;
                            break;
                        }
                    }
                }
            }
            if (!allTouchingConnectorsAreCompatible)
                return false;
            if (!hasAtLeastOneValidConnectionToExistingShip) {
                System.err.println("Placement Error: Tile " + tile.getType() + "@" + coord
                    + " must connect to an existing part of the ship.");
                return false;
            }
        }
        if (tile instanceof Engine) {
            Engine engine = (Engine) tile;
            Direction exhaustDir = engine.getExhaustDirection();
            Coordinate exhaustOutletCoord = coord.getAdjacent(exhaustDir);
            if (board.getValidCells().contains(exhaustOutletCoord) && components.containsKey(exhaustOutletCoord)) {
                System.err.println("Placement Error: Engine exhaust at " + exhaustOutletCoord + " is blocked by "
                    + components.get(exhaustOutletCoord).getType());
                return false;
            }
        }
        if (tile instanceof Cannon) {
            Cannon cannon = (Cannon) tile;
            Direction fireDir = cannon.getFireDirection();
            Coordinate muzzleCoord = coord.getAdjacent(fireDir);
            if (board.getValidCells().contains(muzzleCoord) && components.containsKey(muzzleCoord)) {
                System.err.println("Placement Error: Cannon muzzle at " + muzzleCoord + " is blocked by "
                    + components.get(muzzleCoord).getType());
                return false;
            }
        }
        components.put(coord, tile);
        System.out.println(
            "Tile placed: " + tile.getType() + " at " + coord + " with orientation " + tile.getOrientation());
        updateCabinLifeSupportAfterPlacement(tile, coord);
        if (tile instanceof Cabin) {
            for (Direction dir : Direction.values()) {
                Coordinate adjacentToPlacedCabin = coord.getAdjacent(dir);
                Tile potentialAlienCabin = getTileAt(adjacentToPlacedCabin);
                if (potentialAlienCabin instanceof AlienCabin) {
                    updateCabinLifeSupportAfterPlacement(potentialAlienCabin, adjacentToPlacedCabin);
                }
            }
        }
        return true;
    }

    public boolean isConnectorExposedAt(Coordinate coord, Direction sideOfTileToCheck) {
        Tile tile = getTileAt(coord);
        if (tile == null) {
            return false;
        }
        Connector connectorOnSide = tile.getConnector(sideOfTileToCheck);
        if (connectorOnSide == Connector.NONE) {
            return false;
        }
        Coordinate adjacentCoord = coord.getAdjacent(sideOfTileToCheck.toOrientation());
        Tile adjacentTile = getTileAt(adjacentCoord);
        if (adjacentTile == null) {
            return true;
        }
        Connector adjacentConnectorFacingThisTile = adjacentTile.getConnector(sideOfTileToCheck.getOpposite());
        return !connectorOnSide.isCompatibleWith(adjacentConnectorFacingThisTile);
    }

    /**
     * Validates all placement rules for the ship's components, ensuring that the ship structure
     * and individual tiles comply with game rules and connections are compatible. This includes
     * checking for proper ship structure, valid connections between tiles, unblocked engine exhausts,
     * and unblocked cannon muzzles.
     *
     * @return true if the ship's structure and all tile placements are valid according to the rules,
     *         false otherwise.
     */
    public boolean validateAllPlacementRules() {
        if (!validateStructure()) {
            System.err.println("Validation Error: Ship structure is not contiguous or starter cabin missing.");
            return false;
        }
        for (Map.Entry<Coordinate, Tile> entry : components.entrySet()) {
            Coordinate coord = entry.getKey();
            Tile tile = entry.getValue();
            for (Direction dir : Direction.values()) {
                Coordinate adjacentCoord = coord.getAdjacent(dir);
                Tile adjacentTile = components.get(adjacentCoord);
                if (adjacentTile != null) {
                    Connector thisSideConnector = tile.getConnector(dir);
                    Connector otherSideConnector = adjacentTile.getConnector(dir.getOpposite());
                    if (thisSideConnector != Connector.NONE && otherSideConnector != Connector.NONE
                        && !thisSideConnector.isCompatibleWith(otherSideConnector)) {
                        System.err.println("Validation Error: Incompatible connection at " + coord + " (to "
                            + adjacentCoord + ").");
                        return false;
                    }
                }
            }
            if (tile instanceof Engine) {
                Engine engine = (Engine) tile;
                Direction exhaustDir = engine.getExhaustDirection();
                Coordinate exhaustOutletCoord = coord.getAdjacent(exhaustDir);
                if (board.getValidCells().contains(exhaustOutletCoord) && components.containsKey(exhaustOutletCoord)) {
                    System.err.println("Validation Error: Engine at " + coord + " exhaust blocked.");
                    return false;
                }
            } else if (tile instanceof Cannon) {
                Cannon cannon = (Cannon) tile;
                Direction fireDir = cannon.getFireDirection();
                Coordinate muzzleCoord = coord.getAdjacent(fireDir);
                if (board.getValidCells().contains(muzzleCoord) && components.containsKey(muzzleCoord)) {
                    System.err.println("Validation Error: Cannon at " + coord + " muzzle blocked.");
                    return false;
                }
            }
        }
        System.out.println("Ship validation successful.");
        return true;
    }

    /**
     * Updates the life support connections of cabins after a tile is placed on the ship. Depending
     * on the type of tile placed, it establishes compatibility and connection between adjacent tiles
     * (cabins or life support modules) and updates the relevant life support status in the connected cabins.
     *
     * @param placedTile The tile that has been placed. Can be an instance of AlienCabin or Cabin, but not a StarterCabin.
     * @param placedCoord The coordinate where the tile has been placed on the ship.
     */
    private void updateCabinLifeSupportAfterPlacement(Tile placedTile, Coordinate placedCoord) {
        if (placedTile instanceof AlienCabin) {
            AlienCabin lifeSupportModule = (AlienCabin) placedTile;
            for (Direction dir : Direction.values()) {
                Coordinate cabinCoord = placedCoord.getAdjacent(dir);
                Tile potentialCabin = components.get(cabinCoord);
                if (potentialCabin instanceof Cabin && !(potentialCabin instanceof StarterCabin)) {
                    if (areConnectorsCompatible(lifeSupportModule, potentialCabin, placedCoord, cabinCoord)) {
                        ((Cabin) potentialCabin)
                            .updateConnectedLifeSupport(lifeSupportModule.getProvidesSupportForColor(), true);
                    }
                }
            }
        } else if (placedTile instanceof Cabin && !(placedTile instanceof StarterCabin)) {
            Cabin cabin = (Cabin) placedTile;
            for (Direction dir : Direction.values()) {
                Coordinate lsCoord = placedCoord.getAdjacent(dir);
                Tile potentialLS = components.get(lsCoord);
                if (potentialLS instanceof AlienCabin) {
                    AlienCabin lifeSupportModule = (AlienCabin) potentialLS;
                    if (areConnectorsCompatible(cabin, lifeSupportModule, placedCoord, lsCoord)) {
                        cabin.updateConnectedLifeSupport(lifeSupportModule.getProvidesSupportForColor(), true);
                    }
                }
            }
        }
    }

    /**
     * Updates the life support connections and crew-related statuses of cabins after a tile
     * is removed from the ship. Depending on the type of tile removed, it adjusts adjacent
     * cabins' life support connections or removes any alien crew associated with the removed tile.
     *
     * @param removedTile The tile that has been removed from the ship. Can be an AlienCabin
     *                    or Cabin, but not a StarterCabin.
     * @param removedCoord The coordinate from which the tile has been removed.
     */
    private void updateCabinLifeSupportAfterRemoval(Tile removedTile, Coordinate removedCoord) {
        if (removedTile instanceof AlienCabin) {
            AlienCabin lifeSupportModule = (AlienCabin) removedTile;
            for (Direction dir : Direction.values()) {
                Coordinate cabinCoord = removedCoord.getAdjacent(dir);
                Tile potentialCabin = components.get(cabinCoord);
                if (potentialCabin instanceof Cabin && !(potentialCabin instanceof StarterCabin)) {
                    ((Cabin) potentialCabin).updateConnectedLifeSupport(lifeSupportModule.getProvidesSupportForColor(),
                        false);
                }
            }
        } else if (removedTile instanceof Cabin && !(removedTile instanceof StarterCabin)) {
            Cabin removedCabin = (Cabin) removedTile;
            if (removedCabin.hasAlien()) {
                aliensOnBoard.remove(removedCabin.getAlien());
            }
        }
    }

    public Tile removeComponent(Coordinate position) {
        Tile removedTile = components.remove(position);
        if (removedTile != null) {
            System.out.println("Component " + removedTile.getType() + " at " + position + " removed from ship map.");
            updateCabinLifeSupportAfterRemoval(removedTile, position);
        }
        return removedTile;
    }

    /**
     * Validates whether the current ship structure is cohesive and follows the game rules for tile connections
     * and component placement. The method ensures that all components are connected, starting from the
     * StarterCabin, and verifies compatibility between connectors of adjacent tiles.
     *
     * @return true if the ship's structure is valid and all components are properly connected, false otherwise.
     */
    public boolean validateStructure() {
        if (components.isEmpty())
            return true;
        Optional<Map.Entry<Coordinate, Tile>> starterEntryOpt = components.entrySet().stream()
            .filter(entry -> entry.getValue() instanceof StarterCabin).findFirst();
        if (starterEntryOpt.isEmpty()) {
            return components.isEmpty();
        }
        Coordinate starterCoord = starterEntryOpt.get().getKey();
        Set<Coordinate> visited = new HashSet<>();
        Deque<Coordinate> stack = new ArrayDeque<>();
        stack.push(starterCoord);
        visited.add(starterCoord);
        while (!stack.isEmpty()) {
            Coordinate current = stack.pop();
            Tile currentTile = components.get(current);
            if (currentTile == null)
                continue;
            for (Direction dir : Direction.values()) {
                Coordinate neighborCoord = current.getAdjacent(dir);
                Tile neighborTile = components.get(neighborCoord);
                if (neighborTile != null && !visited.contains(neighborCoord)) {
                    if (areConnectorsCompatible(currentTile, neighborTile, current, neighborCoord)) {
                        visited.add(neighborCoord);
                        stack.push(neighborCoord);
                    }
                }
            }
        }
        return visited.size() == components.size();
    }

    public boolean areConnectorsCompatible(Tile t1, Tile t2, Coordinate c1, Coordinate c2) {
        if (t1 == null || t2 == null || c1 == null || c2 == null)
            return false;
        Optional<Direction> dirOpt = Direction.fromCoordinates(c1, c2);
        if (dirOpt.isEmpty())
            return false;
        Direction dirFromC1ToC2 = dirOpt.get();
        Connector conn1 = t1.getConnector(dirFromC1ToC2);
        Connector conn2 = t2.getConnector(dirFromC1ToC2.getOpposite());
        return conn1.isCompatibleWith(conn2);
    }

    public List<AlienColor> getAliensOnBoard() {
        return Collections.unmodifiableList(aliensOnBoard);
    }

    public boolean addAlienToCabin(AlienColor alienColor, Cabin targetCabin) {
        if (targetCabin instanceof StarterCabin) {
            System.err.println("Cannot add alien to StarterCabin.");
            return false;
        }
        if (aliensOnBoard.contains(alienColor)) {
            if (targetCabin.getAlien() == alienColor)
                return true;
            System.err.println("Alien of color " + alienColor + " is already on the ship in another cabin.");
            return false;
        }
        if (targetCabin.assignAlien(alienColor)) {
            aliensOnBoard.add(alienColor);
            System.out.println("Alien " + alienColor + " added to cabin at " + getCoordinateOf(targetCabin));
            return true;
        }
        System.err.println("Failed to assign alien " + alienColor + " to cabin at " + getCoordinateOf(targetCabin)
            + " (not supported or cabin full).");
        return false;
    }

    public void removeAlienFromCabin(Cabin targetCabin) {
        AlienColor removedAlien = targetCabin.getAlien();
        if (removedAlien != null) {
            targetCabin.removeAlien();
            aliensOnBoard.remove(removedAlien);
            System.out.println("Alien " + removedAlien + " removed from cabin at " + getCoordinateOf(targetCabin));
        }
    }

    public int getTotalHumanCrew() {
        return components.values().stream().filter(Cabin.class::isInstance).map(Cabin.class::cast)
            .mapToInt(Cabin::getHumanCrewMembers).sum();
    }

    public int getTotalAlienCrew() {
        return aliensOnBoard.size();
    }

    public int getTotalCrew() {
        return getTotalHumanCrew() + getTotalAlienCrew();
    }

    public void destroyTile(Coordinate coord) {
        Tile removed = removeComponent(coord);
        if (removed != null) {
            System.out.println("Tile " + removed.getType() + " at " + coord + " destroyed.");
            addLostComponent(removed);
        }
    }

    public boolean tryConsumeBatteryFromShipWidePool() {
        for (Tile tile : components.values()) {
            if (tile instanceof Battery) {
                Battery batteryComponent = (Battery) tile;
                if (batteryComponent.useBattery()) {
                    System.out.println("Ship: Consumed one battery charge from component at " + getCoordinateOf(tile));
                    return true;
                }
            }
        }
        System.out.println("Ship: No available battery charges to consume.");
        return false;
    }

    public boolean canActivateCannon(PlayerController player, Cannon cannon) {
        if (!cannon.isDouble())
            return true;
        if (player.chooseToUseBattery("attivare cannone doppio " + cannon.getImage(), cannon)) {
            return tryConsumeBatteryFromShipWidePool();
        }
        return false;
    }

    public boolean canActivateShield(PlayerController player, Shield shield) {
        if (player.chooseToUseBattery("attivare scudo " + shield.getImage(), shield)) {
            return tryConsumeBatteryFromShipWidePool();
        }
        return false;
    }

    public List<Shield> getActiveShields() {
        return components.values().stream().filter(Shield.class::isInstance).map(Shield.class::cast)
            .collect(Collectors.toList());
    }

    public List<Shield> getShields() {
        return components.values().stream().filter(Shield.class::isInstance).map(Shield.class::cast)
            .collect(Collectors.toList());
    }

    public List<Cannon> getCannons() {
        return components.values().stream().filter(Cannon.class::isInstance).map(Cannon.class::cast)
            .collect(Collectors.toList());
    }

    public List<Engine> getEngines() {
        return components.values().stream().filter(Engine.class::isInstance).map(Engine.class::cast)
            .collect(Collectors.toList());
    }

    public Coordinate getCoordinateOf(Tile tile) {
        return components.entrySet().stream().filter(e -> e.getValue().equals(tile)).map(Map.Entry::getKey).findFirst()
            .orElse(null);
    }

    public Map<Coordinate, Tile> getAllTilesWithCoordinates() {
        return Collections.unmodifiableMap(new HashMap<>(components));
    }

    public BoardTemplate getBoard() {
        return board;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public int getCredits() {
        return credits;
    }

    public void addCredits(int amount) {
        this.credits += amount;
    }

    public void spendCredits(int amount) {
        this.credits -= amount;
    }

    public boolean hasStarterCabinConnectedToAnythingElse() {
        Optional<Map.Entry<Coordinate, Tile>> starterEntryOpt = components.entrySet().stream()
            .filter(entry -> entry.getValue() instanceof StarterCabin).findFirst();
        if (starterEntryOpt.isEmpty()) {
            return false;
        }
        Coordinate starterCoord = starterEntryOpt.get().getKey();
        Tile starterTile = starterEntryOpt.get().getValue();
        for (Direction dir : Direction.values()) {
            Coordinate adjacentCoord = starterCoord.getAdjacent(dir.toOrientation());
            Tile adjacentTile = components.get(adjacentCoord);
            if (adjacentTile != null
                && areConnectorsCompatible(starterTile, adjacentTile, starterCoord, adjacentCoord)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasStarterCabin() {
        return components.values().stream().anyMatch(t -> t instanceof StarterCabin);
    }

    public boolean hasAlienBoostingFirepower() {
        return aliensOnBoard.contains(AlienColor.PURPLE);
    }

    public boolean hasAlienBoostingThrust() {
        return aliensOnBoard.contains(AlienColor.BROWN);
    }

    /**
     * Attempts to remove a specified number of crew members (human or alien) from the ship, starting with
     * non-starter cabins, followed by starter cabins, and then aliens. The method removes crew members
     * until the desired count is reached or there are no more crew members to remove.
     *
     * @param countToRemove The number of crew members to remove. Must be greater than 0.
     * @param player The player controlling the ship, used to make decisions about which alien to remove
     *               if applicable.
     * @return true if the specified number of crew members was successfully removed, false otherwise.
     */
    public boolean tryRemoveCrew(int countToRemove, PlayerController player) {
        int removedCount = 0;
        if (countToRemove <= 0)
            return true;
        List<Cabin> allCabins = components.values().stream().filter(Cabin.class::isInstance).map(Cabin.class::cast)
            .collect(Collectors.toList());
        List<Cabin> nonStarterCabins = allCabins.stream().filter(c -> !(c instanceof StarterCabin))
            .collect(Collectors.toList());
        List<Cabin> starterCabins = allCabins.stream().filter(c -> c instanceof StarterCabin)
            .collect(Collectors.toList());
        for (Cabin cabin : nonStarterCabins) {
            while (cabin.getHumanCrewMembers() > 0 && removedCount < countToRemove) {
                cabin.removeHumanCrew(1);
                removedCount++;
            }
            if (removedCount >= countToRemove)
                return true;
        }
        for (Cabin cabin : starterCabins) {
            while (cabin.getHumanCrewMembers() > 0 && removedCount < countToRemove) {
                cabin.removeHumanCrew(1);
                removedCount++;
            }
            if (removedCount >= countToRemove)
                return true;
        }
        while (removedCount < countToRemove && !aliensOnBoard.isEmpty()) {
            AlienColor alienToRemove = player.chooseAlienToRemove(new ArrayList<>(aliensOnBoard));
            if (alienToRemove != null) {
                boolean actuallyRemovedThisAlien = false;
                for (Cabin cabin : allCabins) {
                    if (cabin.getAlien() == alienToRemove) {
                        removeAlienFromCabin(cabin);
                        removedCount++;
                        actuallyRemovedThisAlien = true;
                        break;
                    }
                }
                if (!actuallyRemovedThisAlien) {
                    aliensOnBoard.remove(alienToRemove);
                }
            } else {
                break;
            }
            if (removedCount >= countToRemove)
                return true;
        }
        return removedCount >= countToRemove;
    }

    public boolean removeOneCrewMemberFromCabin(Cabin cabin, PlayerController player) {
        if (cabin.getHumanCrewMembers() > 0) {
            cabin.removeHumanCrew(1);
            System.out.println("Rimosso 1 umano da cabina a " + getCoordinateOf(cabin));
            return true;
        }
        if (cabin.hasAlien()) {
            AlienColor alien = cabin.getAlien();
            removeAlienFromCabin(cabin);
            System.out.println("Rimosso alieno " + alien + " da cabina a " + getCoordinateOf(cabin));
            return true;
        }
        System.out.println("Nessun equipaggio da rimuovere da cabina a " + getCoordinateOf(cabin));
        return false;
    }

    public boolean canStoreCargo(CargoValue color) {
        return components.values().stream()
            .filter(t -> t instanceof CargoHoldBase && ((CargoHoldBase) t).canStore(color))
            .anyMatch(t -> !((CargoHoldBase) t).isFull());
    }

    /**
     * Checks if the ship has sufficient space to store all cargo items in the given list.
     * Considers general cargo hold capacity and specific constraints for red and green cargo types.
     *
     * @param cargoList A list of cargo items to be stored. Each cargo is represented by a value of the CargoValue enum.
     * @return true if the ship has enough available space to accommodate all cargo items in the list; false otherwise.
     */
    public boolean hasSpaceForCargo(List<CargoValue> cargoList) {
        int availableGeneralSlots = 0;
        int availableRedSlotsForRed = 0;
        int availableRedSlotsForGreen = 0;
        for (Tile t : components.values()) {
            if (t instanceof CargoHold) {
                availableGeneralSlots += (((CargoHold) t).getCapacity() - ((CargoHold) t).getStoredCargo().size());
            } else if (t instanceof CargoHoldRed) {
                int spaceInRedHold = ((CargoHoldRed) t).getCapacity() - ((CargoHoldRed) t).getStoredCargo().size();
                availableRedSlotsForRed += spaceInRedHold;
                availableRedSlotsForGreen += spaceInRedHold;
            }
        }
        for (CargoValue cv : cargoList) {
            if (cv == CargoValue.RED) {
                if (availableRedSlotsForRed > 0)
                    availableRedSlotsForRed--;
                else if (availableGeneralSlots > 0)
                    availableGeneralSlots--;
                else
                    return false;
            } else if (cv == CargoValue.GREEN) {
                if (availableGeneralSlots > 0)
                    availableGeneralSlots--;
                else if (availableRedSlotsForGreen > 0)
                    availableRedSlotsForGreen--;
                else
                    return false;
            } else {
                if (availableGeneralSlots > 0)
                    availableGeneralSlots--;
                else
                    return false;
            }
        }
        return true;
    }

    /**
     * Adds a cargo item of the specified type to the appropriate cargo hold on the ship.
     * If the specified cargo type is RED, it attempts to store it in a red-specific cargo hold first.
     * For general cargo types (YELLOW, BLUE, and GREEN), storage is attempted in generic cargo holds.
     * If the cargo type is GREEN, an additional attempt is made to store it in a red-specific cargo hold.
     * If no compatible space is found, a message is printed indicating failure to store the cargo.
     *
     * @param color The type of cargo to be added. Must be of type CargoValue.
     */
    public void addCargo(CargoValue color) {
        if (color == CargoValue.RED) {
            for (Tile t : components.values()) {
                if (t instanceof CargoHoldRed && ((CargoHoldRed) t).store(color)) {
                    System.out.println("Caricata merce " + color + " in Stiva Rossa a " + getCoordinateOf(t));
                    return;
                }
            }
        }
        if (color == CargoValue.YELLOW || color == CargoValue.BLUE || color == CargoValue.GREEN) {
            for (Tile t : components.values()) {
                if (t instanceof CargoHold && ((CargoHold) t).store(color)) {
                    System.out.println("Caricata merce " + color + " in Stiva (generica) a " + getCoordinateOf(t));
                    return;
                }
            }
        }
        if (color == CargoValue.GREEN) {
            for (Tile t : components.values()) {
                if (t instanceof CargoHoldRed && ((CargoHoldRed) t).store(color)) {
                    System.out.println("Caricata merce " + color + " in Stiva Rossa a " + getCoordinateOf(t));
                    return;
                }
            }
        }
        System.out.println("Nessuno spazio disponibile o compatibile per caricare merce di tipo: " + color);
    }

    public List<CargoCube> getAllCargo() {
        return components.values().stream().filter(CargoHoldBase.class::isInstance).map(CargoHoldBase.class::cast)
            .flatMap(ch -> ch.getStoredCargo().stream()).collect(Collectors.toList());
    }

    public boolean removeSpecificCargo(CargoCube target) {
        for (Tile t : components.values()) {
            if (t instanceof CargoHoldBase) {
                if (((CargoHoldBase) t).removeCargo(target)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Removes the specified number of cargo cubes with the highest value from the ship's cargo hold.
     * The method prioritizes removing the most valuable cargo cubes first, based on their worth.
     * If the requested amount exceeds the available cargo, it removes as many as possible.
     *
     * @param amount The number of cargo cubes to remove. Must be greater than 0.
     * @return The actual number of cargo cubes removed. This value may be less than the requested amount if
     *         there are not enough cargo cubes available.
     */
    public int removeHighestValueCargo(int amount) {
        if (amount <= 0)
            return 0;
        List<CargoCube> currentCargoSorted = getAllCargo();
        currentCargoSorted.sort(Comparator.comparingInt((CargoCube c) -> c.getColor().getWorth()).reversed());
        int removedCount = 0;
        for (CargoCube cubeToRemove : currentCargoSorted) {
            if (removedCount >= amount)
                break;
            if (removeSpecificCargo(cubeToRemove)) {
                System.out.println("Rimossa merce di valore " + cubeToRemove.getColor().getWorth() + " ("
                    + cubeToRemove.getColor() + ")");
                removedCount++;
            }
        }
        if (removedCount < amount) {
            System.out.println("Non abbastanza merci da rimuovere. Rimosse " + removedCount + "/" + amount);
        }
        return removedCount;
    }

    /**
     * Calculates the number of exposed connectors on the ship. An exposed connector is defined as
     * a connector on a tile that is either not connected to an adjacent tile or connected
     * to an incompatible connector on the adjacent tile.
     *
     * This method iterates through all tiles on the ship, checking each direction for exposed
     * connectors. If a connector has no corresponding adjacent tile or a mismatched connection
     * on an adjacent tile, it is considered exposed.
     *
     * @return the total number of exposed connectors across all tiles in the ship's structure.
     */
    public int calculateExposedConnectors() {
        int exposedCount = 0;
        if (board == null) {
            System.err.println("Error: BoardTemplate is null in calculateExposedConnectors for ship of "
                + (this.playerColor != null ? this.playerColor : "Unknown Player")
                + ". Returning 0 exposed connectors.");
            return 0;
        }
        for (Map.Entry<Coordinate, Tile> entry : components.entrySet()) {
            Coordinate coord = entry.getKey();
            Tile tile = entry.getValue();
            for (Direction dir : Direction.values()) {
                Connector connectorOnThisSide = tile.getConnector(dir);
                if (connectorOnThisSide != Connector.NONE) {
                    Coordinate adjacentCoord = coord.getAdjacent(dir);
                    Tile adjacentTile = components.get(adjacentCoord);
                    if (adjacentTile == null) {
                        exposedCount++;
                    } else {
                        Connector connectorOnAdjacentSide = adjacentTile.getConnector(dir.getOpposite());
                        if (!connectorOnThisSide.isCompatibleWith(connectorOnAdjacentSide)) {
                            exposedCount++;
                        }
                    }
                }
            }
        }
        return exposedCount;
    }
}