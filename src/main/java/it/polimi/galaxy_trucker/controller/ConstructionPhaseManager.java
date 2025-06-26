package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.AlienColor;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.event.EventDeckManager;
import it.polimi.galaxy_trucker.model.ship.Cabin;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.StarterCabin;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The ConstructionPhaseManager class manages the construction phase of the game.
 * It tracks the tiles, player actions, timers, and game state during the construction phase.
 */
public class ConstructionPhaseManager {
    final Map<PlayerController, Tile> currentTileInHand = new HashMap<>();
    private final Map<PlayerController, BoardTemplate> playerBoards = new HashMap<>();
    private final Stack<Tile> availableTiles = new Stack<>();
    private final Map<PlayerController, List<Tile>> reservedTilesByPlayer = new HashMap<>();
    private final List<Tile> discardedFaceUpTiles = new ArrayList<>();
    private final List<PlayerController> finishOrder = new ArrayList<>();
    private EventDeckManager eventDeckManager;
    private GameController gameController;
    private boolean constructionTimeOfficiallyUp = false;

    public ConstructionPhaseManager(GameController gameController) {
        this.gameController = gameController;
    }

    /**
     * Registers a player for the construction phase of the game and associates the player
     * with a specific board template while performing initial setup tasks.
     *
     * @param player  the player to be registered for the construction phase
     * @param template the board template associated with the player
     */
    public void registerPlayer(PlayerController player, BoardTemplate template) {
        playerBoards.put(player, template);
        reservedTilesByPlayer.put(player, new ArrayList<>());
        currentTileInHand.remove(player);
        player.setConstructionFinished(false);
    }

    /**
     * Initializes the tile management for the construction phase by shuffling the provided tiles,
     * clearing existing tile lists, and resetting the state for a new round of gameplay.
     *
     * @param allTiles the list of all tiles used during this construction phase; these will be shuffled
     *                 and distributed across various internal collections as required by the game logic
     */
    public void initializeTiles(List<Tile> allTiles) {
        Collections.shuffle(allTiles);
        availableTiles.clear();
        availableTiles.addAll(allTiles);
        discardedFaceUpTiles.clear();
        currentTileInHand.clear();
        finishOrder.clear();
        constructionTimeOfficiallyUp = false;
    }

    public void startConstructionTimer(long totalDurationMillis, int numberOfIntermediateFlips) {
        System.out.println("[CONSTRUCTION TIMER] Fase di costruzione iniziata. Durata (simulata): "
            + totalDurationMillis + "ms, flips intermedi: " + numberOfIntermediateFlips);
    }

    public void handleTimerFlip() {
        System.out.println("[CONSTRUCTION TIMER] Clessidra capovolta! (Flip intermedio)");
    }

    public void timeIsUp() {
        System.out.println("[CONSTRUCTION TIMER] Tempo clessidra finale scaduto!");
        constructionTimeOfficiallyUp = true;
        if (gameController != null) {
            gameController.forceEndConstructionForAllRemainingPlayers();
        }
    }

    public boolean isConstructionTimeUp() {
        return constructionTimeOfficiallyUp;
    }

    public Map<PlayerController, List<Tile>> getReservedTilesByPlayer() {
        return reservedTilesByPlayer;
    }

    /**
     * Draws a random tile from the available tiles pool for the specified player.
     * Ensures the player does not already have a tile in hand and hasn't finished their construction phase.
     * If no tiles are available, returns null.
     *
     * @param player the player requesting to draw a tile
     * @return the randomly drawn tile, or null if no tiles are available
     * @throws IllegalStateException if the player has already finished construction
     *                               or if the player already has a tile in hand
     */
    public Tile drawRandomTile(PlayerController player) {
        if (isConstructionFinished(player))
            throw new IllegalStateException(player.getName() + " ha già terminato.");
        if (hasTileInHand(player))
            throw new IllegalStateException(player.getName() + " ha già una tessera in mano.");
        if (availableTiles.isEmpty()) {
            System.out.println("Nessuna tessera disponibile nel magazzino comune.");
            return null;
        }
        Tile tile = availableTiles.pop();
        currentTileInHand.put(player, tile);
        player.setTileInHand(tile);
        System.out.println(player.getName() + " pesca " + tile.getType());
        return tile;
    }

    /**
     * Allows a player to take a specific tile from the discarded face-up pile,
     * if the tile is available and certain conditions are met regarding the player's state.
     *
     * @param player the player attempting to take a tile from the discarded pile
     * @param tileToTake the tile the player wants to take
     * @return the requested tile if it was successfully taken from the discarded pile;
     *         null if the tile is not found in the discarded pile
     * @throws IllegalStateException if the player has already finished construction
     *                               or if the player already has a tile in hand
     */
    public Tile takeDiscardedTile(PlayerController player, Tile tileToTake) {
        if (isConstructionFinished(player))
            throw new IllegalStateException(player.getName() + " ha già terminato.");
        if (hasTileInHand(player))
            throw new IllegalStateException(player.getName() + " ha già una tessera in mano.");
        if (discardedFaceUpTiles.remove(tileToTake)) {
            currentTileInHand.put(player, tileToTake);
            player.setTileInHand(tileToTake);
            System.out.println(player.getName() + " prende dagli scarti " + tileToTake.getType());
            return tileToTake;
        }
        System.out.println("Tessera " + tileToTake.getType() + " non trovata tra gli scarti.");
        return null;
    }

    /**
     * Places the current tile from the player's hand onto the board at the specified position
     * and orientation, if the placement is valid. Removes the tile from the player's hand upon
     * successful placement and updates the game state accordingly.
     *
     * @param player the player attempting to place the tile
     * @param position the coordinate on the board where the tile is to be placed
     * @param orientation the orientation of the tile during placement
     * @return true if the tile was successfully placed, false if the placement was invalid
     * @throws IllegalStateException if the player has already finished construction or
     *                               if the player has no tile in hand
     */
    public boolean placeTile(PlayerController player, Coordinate position, Orientation orientation) {
        if (isConstructionFinished(player))
            throw new IllegalStateException(player.getName() + " ha già terminato.");
        Tile tileToPlace = currentTileInHand.get(player);
        if (tileToPlace == null)
            throw new IllegalStateException(player.getName() + " non ha tessere in mano.");
        if (player.getShip().placeTileIfValid(tileToPlace, position, orientation)) {
            currentTileInHand.remove(player);
            player.setTileInHand(null);
            System.out.println(player.getName() + " piazza " + tileToPlace.getType() + " in " + position);
            return true;
        }
        System.out.println(
            "Piazzamento fallito per " + player.getName() + " di " + tileToPlace.getType() + " in " + position);
        return false;
    }

    /**
     * Discards the current tile from the player's hand to the face-up pile of discarded tiles.
     * If the player has already finished their construction phase or the construction time is over,
     * they cannot discard a tile. If the player has no tile in hand, the method exits without modification.
     *
     * @param player the player attempting to discard their current tile to the face-up pile
     */
    public void discardCurrentTileToFaceUpPile(PlayerController player) {
        if (isConstructionFinished(player) && constructionTimeOfficiallyUp) {
            System.out.println(player.getName() + " ha già finito e tempo scaduto, non può scartare attivamente.");
            return;
        }
        Tile tile = currentTileInHand.remove(player);
        player.setTileInHand(null);
        if (tile != null) {
            discardedFaceUpTiles.add(tile);
            System.out.println(player.getName() + " scarta " + tile.getType() + " nel mucchio comune.");
        } else {
            System.out.println(
                player.getName() + " ha tentato di scartare ma non aveva tessere in mano (gestito da CM).");
        }
    }

    /**
     * Reserves the current tile in the player's hand, if possible, and moves it to the player's list of reserved tiles.
     * A player may reserve up to two tiles during the construction phase. If no tile is in the player's hand
     * or the player has already reserved the maximum number of tiles, the reservation is not made.
     *
     * @param player the player attempting to reserve their current tile
     * @return true if the tile was successfully reserved, false otherwise
     * @throws IllegalStateException if the player has already finished construction
     */
    public boolean reserveCurrentTile(PlayerController player) {
        if (isConstructionFinished(player))
            throw new IllegalStateException(player.getName() + " ha già terminato.");
        Tile tileToReserve = currentTileInHand.get(player);
        if (tileToReserve == null) {
            System.out.println(player.getName() + " non ha tessere in mano da prenotare.");
            return false;
        }
        List<Tile> playerReserved = reservedTilesByPlayer.computeIfAbsent(player, k -> new ArrayList<>());
        if (playerReserved.size() < 2) {
            playerReserved.add(tileToReserve);
            currentTileInHand.remove(player);
            player.setTileInHand(null);
            System.out.println(
                player.getName() + " prenota " + tileToReserve.getType() + ". Prenotate: " + playerReserved.size());
            return true;
        }
        System.out.println(player.getName() + " ha già troppe tessere prenotate (" + playerReserved.size() + ").");
        return false;
    }

    /**
     * Attempts to place a reserved tile onto the player's ship at the specified position
     * and orientation during the construction phase. The tile must be among the player's
     * reserved tiles and the placement must be valid according to the game rules.
     *
     * @param player the player attempting to place the reserved tile
     * @param tileToPlace the reserved tile the player wants to place
     * @param position the coordinate on the player's ship where the tile is to be placed
     * @param orientation the orientation of the tile during placement
     * @return true if the tile was successfully placed and removed from the reserved list;
     *         false if the placement was invalid or the tile was not reserved
     * @throws IllegalStateException if the player has already finished construction or
     *                               if the player has a tile in hand that needs to be managed first
     */
    public boolean placeReservedTile(PlayerController player, Tile tileToPlace, Coordinate position,
                                     Orientation orientation) {
        if (isConstructionFinished(player))
            throw new IllegalStateException(player.getName() + " ha già terminato.");
        if (hasTileInHand(player))
            throw new IllegalStateException(player.getName() + " ha una tessera in mano, gestiscila prima.");
        List<Tile> playerReserved = reservedTilesByPlayer.get(player);
        if (playerReserved == null || !playerReserved.contains(tileToPlace)) {
            System.out.println(
                player.getName() + ": tessera " + tileToPlace.getType() + " non trovata tra le prenotate.");
            return false;
        }
        if (player.getShip().placeTileIfValid(tileToPlace, position, orientation)) {
            playerReserved.remove(tileToPlace);
            System.out.println(
                player.getName() + " piazza la tessera prenotata " + tileToPlace.getType() + " in " + position);
            return true;
        }
        System.out.println("Piazzamento fallito per " + player.getName() + " della tessera prenotata "
            + tileToPlace.getType() + " in " + position);
        return false;
    }

    /**
     * Finalizes the construction phase for the specified player. This method marks
     * the player's construction as finished, ensures no unplaced tiles remain in hand,
     * and updates the game state accordingly. If the player has reserved tiles that are
     * not placed, they are moved to the player's discard pile, and necessary game corrections
     * are validated.
     *
     * @param player the player who is attempting to finish the construction phase
     * @throws IllegalStateException if the player has a tile in hand that must be managed
     *                               before finishing construction
     */
    public void finishConstruction(PlayerController player) {
        if (hasTileInHand(player)) {
            throw new IllegalStateException(player.getName() + " deve gestire la tessera in mano prima di terminare.");
        }
        if (!finishOrder.contains(player)) {
            finishOrder.add(player);
            player.setConstructionFinished(true);
            System.out.println(player.getName() + " ha terminato la costruzione (" + finishOrder.size() + "°).");
            List<Tile> unplacedReserved = reservedTilesByPlayer.get(player);
            if (unplacedReserved != null && !unplacedReserved.isEmpty()) {
                System.out.println("  " + player.getName() + " ha " + unplacedReserved.size()
                    + " tessere prenotate non piazzate. Vanno nella pila degli scarti della nave.");
                for (Tile reserved : new ArrayList<>(unplacedReserved)) {
                    if (player.getShip() != null) {
                        player.getShip().addLostComponent(reserved);
                    }
                    reservedTilesByPlayer.get(player).remove(reserved);
                }
            }
            validateAndMarkShipForCorrection(player);
        } else {
            System.out.println(player.getName() + " aveva già terminato la costruzione (gestito da CM).");
        }
    }

    /**
     * Validates the placement of all tiles on the player's ship according to the
     * game's rules and marks the ship for manual correction if validation fails.
     *
     * @param player the player whose ship is being validated and potentially
     *               marked for correction
     */
    private void validateAndMarkShipForCorrection(PlayerController player) {
        Ship ship = player.getShip();
        System.out.println("Controllo visivo finale per la nave di " + player.getName());
        if (!ship.validateAllPlacementRules()) {
            System.err.println("ATTENZIONE: Nave di " + player.getName()
                + " non è valida dopo la costruzione! Richiede correzione manuale (secondo regole complete).");
        } else {
            System.out.println("  Nave di " + player.getName() + " è valida.");
        }
    }

    public Tile getCurrentTileInHand(PlayerController player) {
        return currentTileInHand.get(player);
    }

    public boolean hasTileInHand(PlayerController player) {
        return currentTileInHand.containsKey(player) && currentTileInHand.get(player) != null;
    }

    public List<Tile> getDiscardedFaceUpTiles() {
        return new ArrayList<>(discardedFaceUpTiles);
    }

    public List<Tile> getReservedTiles(PlayerController player) {
        return new ArrayList<>(reservedTilesByPlayer.getOrDefault(player, Collections.emptyList()));
    }

    public boolean isConstructionFinished(PlayerController player) {
        return player.isConstructionFinished();
    }

    public List<PlayerController> getFinishOrder() {
        return new ArrayList<>(finishOrder);
    }

    public boolean allPlayersFinished(int totalPlayersInGame) {
        return finishOrder.size() >= totalPlayersInGame;
    }

    public void setEventDeckManager(EventDeckManager edm) {
        this.eventDeckManager = edm;
    }

    public List<Event> playerPeeksEventPile(PlayerController player, int pileIndex) {
        if (eventDeckManager == null)
            throw new IllegalStateException("EventDeckManager non inizializzato.");
        if (player.getShip().getComponentMap().size() <= 1) {
            throw new IllegalStateException(player.getName()
                + ": devi agganciare almeno un componente (oltre alla starter) prima di sbirciare.");
        }
        if (pileIndex < 0 || pileIndex >= eventDeckManager.getPredictablePilesCount()) {
            throw new IllegalArgumentException("Indice pila non valido per sbirciare: " + pileIndex);
        }
        System.out.println(player.getName() + " sbircia la pila di eventi " + (pileIndex + 1));
        return eventDeckManager.getPredictablePile(pileIndex);
    }

    /**
     * Sets up the initial crew and aliens for the player's ship.
     * It initializes the starting cabin with human crew members and places aliens strategically
     * in other cabins while adhering to the game rules. If aliens cannot be placed, additional human
     * crew members are added instead.
     *
     * @param player the player for whom the crew and aliens are being initialized
     */
    public void setupInitialCrewAndAliens(PlayerController player) {
        Ship ship = player.getShip();
        System.out.println("Impostazione equipaggio/alieni per " + player.getName());
        ship.getComponentMap().values().stream().filter(t -> t instanceof StarterCabin).findFirst()
            .ifPresent(sc -> ((StarterCabin) sc).initCrew());
        List<Cabin> regularCabins = ship.getComponentMap().values().stream()
            .filter(t -> t instanceof Cabin && !(t instanceof StarterCabin)).map(t -> (Cabin) t)
            .collect(Collectors.toList());
        for (Cabin cabin : regularCabins) {
            if (cabin.isOccupied())
                continue;
            List<AlienColor> placeableAliensForCabin = new ArrayList<>();
            if (cabin.canSupportAlien(AlienColor.PURPLE) && !ship.getAliensOnBoard().contains(AlienColor.PURPLE)) {
                placeableAliensForCabin.add(AlienColor.PURPLE);
            }
            if (cabin.canSupportAlien(AlienColor.BROWN) && !ship.getAliensOnBoard().contains(AlienColor.BROWN)) {
                placeableAliensForCabin.add(AlienColor.BROWN);
            }
            AlienColor chosenAlien = null;
            if (!placeableAliensForCabin.isEmpty()) {
                chosenAlien = player.chooseAlienToPlace(placeableAliensForCabin, cabin);
            }
            if (chosenAlien != null) {
                boolean success = ship.addAlienToCabin(chosenAlien, cabin);
                if (success) {
                    System.out.println("  Alieno " + chosenAlien + " piazzato in cabina a "
                        + ship.getCoordinateOf(cabin) + " per " + player.getName());
                } else {
                    System.err.println(
                        "  Fallito piazzamento alieno " + chosenAlien + " nonostante la scelta. Metto 2 umani.");
                    cabin.addHumanCrew(2);
                }
            } else {
                cabin.addHumanCrew(2);
                System.out.println(
                    "  2 Umani piazzati in cabina a " + ship.getCoordinateOf(cabin) + " per " + player.getName());
            }
        }
        System.out.println("  Equipaggio finale per " + player.getName() + ": Umani=" + ship.getTotalHumanCrew()
            + ", Alieni=" + ship.getAliensOnBoard().stream().map(Enum::name).collect(Collectors.joining(", ")));
    }

    /**
     * Handles the disconnection of a player during the construction phase by cleaning up
     * associated game state. This involves removing the player from relevant collections,
     * discarding tiles they were holding or had reserved, and ensuring the construction
     * phase is properly updated to reflect their absence.
     *
     * @param player the player who has disconnected and whose game state needs to be cleaned up
     */
    public void handleDisconnectedPlayer(PlayerController player) {
        if (player == null)
            return;
        System.out.println("[ConstructionPhaseManager] Gestione disconnessione per " + player.getName());
        playerBoards.remove(player);
        List<Tile> pReservedTiles = reservedTilesByPlayer.remove(player);
        if (pReservedTiles != null && !pReservedTiles.isEmpty()) {
            System.out.println(
                "  Tessere prenotate da " + player.getName() + " (" + pReservedTiles.size() + ") rimosse.");
            discardedFaceUpTiles.addAll(pReservedTiles);
            System.out.println("  Tessere prenotate da " + player.getName() + " aggiunte agli scarti comuni.");
        }
        Tile tileInHand = currentTileInHand.remove(player);
        if (tileInHand != null) {
            System.out.println("  Tessera in mano a " + player.getName() + " (" + tileInHand.getType()
                + ") aggiunta agli scarti comuni.");
            discardedFaceUpTiles.add(tileInHand);
        }
        if (player.getTileInHand() != null) {
            player.setTileInHand(null);
        }
        boolean removedFromFinishOrder = finishOrder.remove(player);
        if (removedFromFinishOrder) {
            System.out.println("  " + player.getName() + " rimosso dall'ordine di completamento costruzione.");
        }
        System.out.println("[ConstructionPhaseManager] Stato di costruzione ripulito per il giocatore disconnesso: "
            + player.getName());
    }
}