package it.polimi.galaxy_trucker.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.FinalScore;
import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.event.EventDeckManager;
import it.polimi.galaxy_trucker.model.event.EventFactory;
import it.polimi.galaxy_trucker.network.ServerBroadcaster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Represents the primary controller for managing game flow, player interactions,
 * and state transitions within the game. The GameController is responsible for
 * handling the setup, construction phase, flight phase, and any related player
 * actions throughout the game lifecycle.
 *
 * Fields:
 * - TOTAL_CONSTRUCTION_DURATION_LEVEL_II: Total duration for the construction phase at level II.
 * - MAX_HOURGLASS_FLIPS_LEVEL_II: Maximum number of allowed hourglass flips in level II.
 * - playersByColor: A map associating each player with their chosen color.
 * - playerJoinOrder: The order in which players joined the game.
 * - constructionManager: Manages events and actions during the construction phase.
 * - flightPhaseManager: Manages events and actions during the flight phase.
 * - gameMode: Specifies the current game mode.
 * - selectedLevel: Represents the selected level of the game.
 * - gameModeIsSet: Indicates whether the game mode has been set.
 * - constructionPhaseStarted: Indicates whether the construction phase has begun.
 * - flightPhaseStarted: Indicates whether the flight phase has begun.
 * - maxPlayers: The maximum allowed number of players.
 * - eventDeckManager: Handles the management of the event deck.
 * - constructionTimerRunning: Indicates whether the construction timer is actively running.
 * - hourglassFlipsDone: Tracks the total number of hourglass flips performed.
 * - finalHourglassFlipDoneByPlayer: The player who performed the final hourglass flip.
 *
 * Methods:
 * - GameController(): Initializes a new instance of the GameController.
 * - setInitialGameParameters(GameMode mode, int maxPlayers, String creatorName): Configures the initial game parameters including mode, maximum players, and creator.
 * - addPlayer(PlayerController player, PlayerColor color, int initialCredits): Adds a new player to the game with the specified color and initial credit allocation.
 * - playerRequestsToFlipHourglass(PlayerController player): Handles a player's request to flip the hourglass.
 * - forceEndConstructionDueToTimeout(): Forces the end of the construction phase due to timeout for all players.
 * - forceEndConstructionForAllRemainingPlayers(): Forces the end of the construction phase for any players who have not finished.
 * - playerFinishedConstruction(PlayerController player): Marks the specified player as having finished the construction phase.
 * - playerRequestsToPeekPile(PlayerController player, int pileIndex): Allows a player to peek into the specified event pile and returns the events.
 * - checkAndProceedToNextPhase(): Checks if conditions are met to transition to the next phase and proceeds if applicable.
 * - notifyGameOver(List<FinalScore> finalScores): Notifies all players that the game has ended and provides the final scores.
 * - resetForNewGame(): Resets the game controller and related states to prepare for a new game.
 * - getConstructionManager(): Retrieves the construction phase manager.
 * - getFlightManager(): Retrieves the flight phase manager.
 * - getPlayers(): Retrieves the list of players currently in the game.
 * - getPlayersInJoinOrder(): Retrieves the list of players in the order they joined the game.
 * - getPlayer(PlayerColor color): Retrieves a player by their color.
 * - getPlayerByName(String name): Retrieves a player by their name.
 * - isNameTaken(String name): Checks if a player name is already taken.
 * - isColorTaken(PlayerColor color): Checks if a player color is already taken.
 * - isGameModeSet(): Checks if the game mode has been set.
 * - isGameFull(): Checks if the maximum number of players has been reached.
 * - isConstructionPhaseActive(): Checks if the construction phase is currently active.
 * - isFlightPhaseActive(): Checks if the flight phase is currently active.
 * - getGameMode(): Retrieves the currently selected game mode.
 * - getEventDeckManager(): Retrieves the event deck manager.
 * - getMaxPlayers(): Retrieves the maximum number of players for the game.
 * - getCurrentGamePhase(): Retrieves the current game phase.
 * - playerDisconnected(PlayerController player): Handles a player's disconnection and updates the game state accordingly.
 */
public class GameController {
    private static final long TOTAL_CONSTRUCTION_DURATION_LEVEL_II = 90000;
    private static final int MAX_HOURGLASS_FLIPS_LEVEL_II = 2;
    private final Map<PlayerColor, PlayerController> playersByColor;
    private final List<PlayerColor> playerJoinOrder = new ArrayList<>();
    private ConstructionPhaseManager constructionManager;
    private FlightPhaseManager flightPhaseManager;
    private GameMode gameMode;
    private BoardLevel selectedLevel;
    private boolean gameModeIsSet = false;
    private boolean constructionPhaseStarted = false;
    private boolean flightPhaseStarted = false;
    private int maxPlayers = 0;
    private EventDeckManager eventDeckManager;
    private boolean constructionTimerRunning = false;
    private int hourglassFlipsDone = 0;
    private boolean finalHourglassFlipDoneByPlayer = false;

    public GameController() {
        this.constructionManager = new ConstructionPhaseManager(this);
        this.playersByColor = new HashMap<>();
        System.out.println("[GameController] Istanza creata.");
    }

    public synchronized void setInitialGameParameters(GameMode mode, int maxPlayers, String creatorName) {
        if (gameModeIsSet) {
            throw new IllegalStateException("I parametri della partita sono già stati impostati.");
        }
        if (mode == null || maxPlayers < 1 || maxPlayers > 4 || creatorName == null || creatorName.trim().isEmpty()) {
            throw new IllegalArgumentException("Parametri iniziali non validi.");
        }
        this.gameMode = mode;
        if (mode == GameMode.TEST_FLIGHT) {
            this.selectedLevel = BoardLevel.TEST_FLIGHT;
        } else if (mode == GameMode.LEVEL_2) {
            this.selectedLevel = BoardLevel.LEVEL_2;
        } else {
            throw new IllegalArgumentException("GameMode non supportato per la determinazione del BoardLevel: " + mode);
        }
        this.maxPlayers = maxPlayers;
        this.gameModeIsSet = true;
        System.out.println("[GameController] Parametri partita impostati da " + creatorName + ": Modalità=" + mode
            + ", MaxGiocatori=" + maxPlayers + ", Livello=" + selectedLevel);
    }

    public synchronized void addPlayer(PlayerController player, PlayerColor color, int initialCredits) {
        if (!gameModeIsSet) {
            throw new IllegalStateException(
                "I parametri della partita devono essere impostati prima di aggiungere giocatori.");
        }
        if (constructionPhaseStarted || flightPhaseStarted) {
            throw new IllegalStateException("Impossibile unirsi, la partita è già iniziata.");
        }
        if (isNameTaken(player.getName())) {
            throw new IllegalArgumentException("Nickname '" + player.getName() + "' già in uso.");
        }
        if (isColorTaken(color)) {
            throw new IllegalArgumentException("Colore '" + color + "' già scelto.");
        }
        if (playersByColor.size() >= maxPlayers) {
            throw new IllegalStateException("La partita è al completo.");
        }
        BoardTemplate boardTemplate = BoardTemplate.getTemplate(this.selectedLevel, color);
        if (boardTemplate == null) {
            throw new IllegalStateException("BoardTemplate non trovato per il livello: " + this.selectedLevel);
        }
        player.initializeForNewFlight(this.gameMode, color, boardTemplate, initialCredits);
        constructionManager.registerPlayer(player, player.getShip().getBoard());
        playersByColor.put(color, player);
        playerJoinOrder.add(color);
        player.setGameController(this);
        System.out.println("[GameController] Giocatore " + player.getName() + " (" + color + ") aggiunto. Giocatori: "
            + playersByColor.size() + "/" + maxPlayers);
        broadcastPlayerJoined(player);
        if (playersByColor.size() == maxPlayers) {
            System.out.println("[GameController] Numero massimo di giocatori raggiunto. Avvio fase di costruzione...");
            startConstructionPhase();
        }
    }

    private void startConstructionPhase() {
        if (constructionPhaseStarted)
            return;
        constructionPhaseStarted = true;
        System.out.println("[GameController] Inizio Fase di Costruzione per Livello " + selectedLevel);
        constructionManager.initializeTiles(TileLoader.loadTilesForLevel(this.selectedLevel));
        List<Event> allPossibleEvents = EventFactory.loadEventsForLevel(this.gameMode);
        this.eventDeckManager = new EventDeckManager(this.gameMode, playersByColor.size(), allPossibleEvents, this);
        constructionManager.setEventDeckManager(this.eventDeckManager);
        constructionTimerRunning = true;
        hourglassFlipsDone = 0;
        finalHourglassFlipDoneByPlayer = false;
        constructionManager.startConstructionTimer(TOTAL_CONSTRUCTION_DURATION_LEVEL_II, MAX_HOURGLASS_FLIPS_LEVEL_II);
        ServerBroadcaster.broadcast(
            "{\"status\":\"event\",\"type\":\"CONSTRUCTION_PHASE_START\",\"message\":\"La fase di costruzione è iniziata! Livello: "
                + selectedLevel + "\"}");
        if (this.gameMode == GameMode.LEVEL_2) {
            sendPeekableEventPilesToClients();
        }
    }

    public synchronized void playerRequestsToFlipHourglass(PlayerController player) {
        if (!constructionTimerRunning || player.isConstructionFinished() && !canPlayerMakeFinalFlip(player)) {
            throw new IllegalStateException(player.getName() + ", non puoi capovolgere la clessidra ora.");
        }
        if (hourglassFlipsDone < MAX_HOURGLASS_FLIPS_LEVEL_II) {
            hourglassFlipsDone++;
            constructionManager.handleTimerFlip();
            System.out
                .println("[GameController] Clessidra capovolta (flip " + hourglassFlipsDone + ") da " + player.getName());
            ServerBroadcaster.broadcast("{\"status\":\"event\",\"type\":\"HOURGLASS_FLIPPED\",\"flipper\":\""
                + player.getName() + "\",\"flipCount\":" + hourglassFlipsDone + "}");
        } else if (hourglassFlipsDone == MAX_HOURGLASS_FLIPS_LEVEL_II && !finalHourglassFlipDoneByPlayer) {
            if (!player.isConstructionFinished()) {
                throw new IllegalStateException(
                    "Solo un giocatore che ha finito la costruzione può fare l'ultimo capovolgimento iniziale.");
            }
            finalHourglassFlipDoneByPlayer = true;
            hourglassFlipsDone++;
            constructionManager.handleTimerFlip();
            System.out
                .println("[GameController] ULTIMO CAPOVOLGIMENTO clessidra (terzo stadio) iniziato da " + player.getName());
            ServerBroadcaster.broadcast(
                "{\"status\":\"event\",\"type\":\"HOURGLASS_FINAL_FLIP\",\"flipper\":\"" + player.getName() + "\"}");
        } else {
            throw new IllegalStateException(
                "La clessidra è già stata capovolta il numero massimo di volte o la fase finale è già iniziata.");
        }
    }

    private boolean canPlayerMakeFinalFlip(PlayerController player) {
        return player.isConstructionFinished() && hourglassFlipsDone == MAX_HOURGLASS_FLIPS_LEVEL_II
            && !finalHourglassFlipDoneByPlayer;
    }

    public synchronized void forceEndConstructionDueToTimeout() {
        if (!constructionTimerRunning || !constructionPhaseStarted || flightPhaseStarted)
            return;
        System.out.println("[GameController] Tempo clessidra esaurito. Terminazione forzata costruzione.");
        constructionManager.timeIsUp();
    }

    public synchronized void forceEndConstructionForAllRemainingPlayers() {
        if (!(constructionPhaseStarted && !flightPhaseStarted)) {
            System.out.println(
                "[GameController] forceEndConstructionForAllRemainingPlayers chiamato in stato non valido (non in costr.).");
            return;
        }
        System.out.println(
            "[GameController] Il tempo è ufficialmente scaduto. Terminazione forzata costruzione per i giocatori rimanenti.");
        constructionTimerRunning = false;
        boolean changedState = false;
        for (PlayerController player : playersByColor.values()) {
            if (!player.isConstructionFinished()) {
                try {
                    if (constructionManager.hasTileInHand(player)) {
                        constructionManager.discardCurrentTileToFaceUpPile(player);
                        ServerBroadcaster.broadcast("{\"status\":\"event\",\"type\":\"TILE_AUTO_DISCARDED\",\"playerName\":\""
                            + player.getName() + "\",\"message\":\"Tessera in mano scartata automaticamente per fine tempo.\"}");
                    }
                    constructionManager.finishConstruction(player);
                    broadcastPlayerFinishedConstruction(player);
                    changedState = true;
                } catch (Exception e) {
                    System.err.println("Errore nel forzare la fine costruzione per " + player.getName() + ": " + e.getMessage());
                }
            }
        }
        if (changedState || allPlayersNowFinished()) {
            checkAndProceedToNextPhase();
        }
    }

    private boolean allPlayersNowFinished() {
        return playersByColor.values().stream().allMatch(PlayerController::isConstructionFinished);
    }

    public synchronized void playerFinishedConstruction(PlayerController player) {
        if (player == null || !playersByColor.containsValue(player)) {
            System.err.println("[GameController] Tentativo di terminare costruzione per giocatore nullo o non registrato.");
            return;
        }
        if (flightPhaseStarted) {
            throw new IllegalStateException("Volo già iniziato, non puoi terminare costruzione ora.");
        }
        if (player.isConstructionFinished()) {
            throw new IllegalStateException(player.getName() + ", hai già terminato la costruzione.");
        }
        try {
            constructionManager.finishConstruction(player);
            System.out.println("[GameController] " + player.getName() + " ha terminato la costruzione. Ordine: "
                + (constructionManager.getFinishOrder().indexOf(player) + 1));
            broadcastPlayerFinishedConstruction(player);
            checkAndProceedToNextPhase();
        } catch (IllegalStateException e) {
            throw e;
        }
    }

    public synchronized List<Event> playerRequestsToPeekPile(PlayerController player, int pileIndex) {
        if (!constructionPhaseStarted || flightPhaseStarted) {
            throw new IllegalStateException("Non è possibile sbirciare la pila in questo momento (fase non valida).");
        }
        if (player.isConstructionFinished()) {
            throw new IllegalStateException(player.getName() + ", hai già terminato la costruzione, non puoi sbirciare.");
        }
        if (eventDeckManager == null || gameMode == GameMode.TEST_FLIGHT) {
            throw new IllegalStateException("Non ci sono pile da sbirciare in questa modalità o non sono pronte.");
        }
        if (player.getShip().getComponentMap().size() <= 1) {
            throw new IllegalStateException(
                "Devi agganciare almeno un componente (oltre alla starter cabin) prima di sbirciare.");
        }
        try {
            List<Event> peekedPile = constructionManager.playerPeeksEventPile(player, pileIndex);
            System.out
                .println("[GameController] " + player.getName() + " sbircia la pila " + pileIndex + ". Contenuto inviato.");
            return peekedPile;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw e;
        }
    }

    void checkAndProceedToNextPhase() {
        if (constructionPhaseStarted && !flightPhaseStarted
            && constructionManager.allPlayersFinished(playersByColor.size())) {
            System.out.println("[GameController] Tutti i giocatori hanno terminato la costruzione.");
            constructionTimerRunning = false;
            System.out.println("[GameController] Inizio Controllo Visivo e Piazzamento Equipaggio...");
            List<PlayerController> constructionFinishOrder = constructionManager.getFinishOrder();
            for (PlayerController p : constructionFinishOrder) {
                System.out.println("  Piazzamento equipaggio per " + p.getName());
                constructionManager.setupInitialCrewAndAliens(p);
                broadcastPlayerState(p);
            }
            System.out.println("[GameController] Controllo Visivo e Piazzamento Equipaggio completati.");
            startFlightPhase();
        }
    }

    private void startFlightPhase() {
        if (flightPhaseStarted)
            return;
        flightPhaseStarted = true;
        constructionPhaseStarted = false;
        System.out.println("[GameController] Inizio Fase di Volo");
        if (eventDeckManager.isFinalized() && eventDeckManager.getRemainingEvents() == 0
            && gameMode != GameMode.TEST_FLIGHT) {
            System.out
                .println("[GameController] EventDeckManager non finalizzato o vuoto prima del volo, forzo finalizzazione.");
            eventDeckManager.finalizeDeck();
        } else if (!eventDeckManager.isFinalized()) {
            eventDeckManager.finalizeDeck();
        }
        List<PlayerController> flightOrder = constructionManager.getFinishOrder();
        flightPhaseManager = new FlightPhaseManager(flightOrder, this.eventDeckManager, this.gameMode);
        flightPhaseManager.setGameController(this);
        ServerBroadcaster.broadcast(
            "{\"status\":\"event\",\"type\":\"FLIGHT_PHASE_START\",\"message\":\"La fase di volo è iniziata!\"}");
        new Thread(() -> {
            flightPhaseManager.startFlight();
        }).start();
    }

    public synchronized void notifyGameOver(List<FinalScore> finalScores) {
        System.out.println("[GameController] PARTITA TERMINATA.");
        String scoresJson = new Gson().toJson(finalScores);
        ServerBroadcaster.broadcast("{\"status\":\"event\",\"type\":\"GAME_OVER\",\"results\":" + scoresJson + "}");
        resetForNewGame();
    }

    private void resetForNewGame() {
        System.out.println("[GameController] Resetting server state for a new game.");
        playersByColor.clear();
        playerJoinOrder.clear();
        gameModeIsSet = false;
        constructionPhaseStarted = false;
        flightPhaseStarted = false;
        constructionTimerRunning = false;
        finalHourglassFlipDoneByPlayer = false;
        hourglassFlipsDone = 0;
        maxPlayers = 0;
        eventDeckManager = null;
        flightPhaseManager = null;
        this.constructionManager = new ConstructionPhaseManager(this);
        System.out.println("[GameController] Server resettato e pronto per una nuova partita.");
    }

    public ConstructionPhaseManager getConstructionManager() {
        return constructionManager;
    }

    public FlightPhaseManager getFlightManager() {
        return flightPhaseManager;
    }

    public synchronized List<PlayerController> getPlayers() {
        return new ArrayList<>(playersByColor.values());
    }

    public synchronized List<PlayerController> getPlayersInJoinOrder() {
        return playerJoinOrder.stream().map(playersByColor::get).filter(java.util.Objects::nonNull)
            .collect(Collectors.toList());
    }

    public synchronized PlayerController getPlayer(PlayerColor color) {
        return playersByColor.get(color);
    }

    public synchronized PlayerController getPlayerByName(String name) {
        return playersByColor.values().stream().filter(p -> p.getName().equals(name)).findFirst().orElse(null);
    }

    public boolean isNameTaken(String name) {
        return playersByColor.values().stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
    }

    public boolean isColorTaken(PlayerColor color) {
        return playersByColor.containsKey(color);
    }

    public boolean isGameModeSet() {
        return gameModeIsSet;
    }

    public boolean isGameFull() {
        return playersByColor.size() >= maxPlayers && maxPlayers > 0;
    }

    public boolean isConstructionPhaseActive() {
        return constructionPhaseStarted && !flightPhaseStarted;
    }

    public boolean isFlightPhaseActive() {
        return flightPhaseStarted;
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public EventDeckManager getEventDeckManager() {
        return eventDeckManager;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public GamePhase getCurrentGamePhase() {
        if (flightPhaseStarted)
            return GamePhase.FLIGHT;
        if (constructionPhaseStarted)
            return GamePhase.CONSTRUCTION;
        if (gameModeIsSet)
            return GamePhase.LOBBY;
        return GamePhase.SETUP;
    }

    private void broadcastPlayerJoined(PlayerController player) {
        JsonObject joinMsg = new JsonObject();
        joinMsg.addProperty("status", "event");
        joinMsg.addProperty("type", "PLAYER_JOINED");
        joinMsg.addProperty("playerName", player.getName());
        joinMsg.addProperty("playerColor", player.getPlayerColor().toString());
        joinMsg.addProperty("currentPlayers", playersByColor.size());
        joinMsg.addProperty("maxPlayers", maxPlayers);
        JsonArray playerListJson = new JsonArray();
        for (PlayerController p : getPlayersInJoinOrder()) {
            playerListJson.add(p.toNetworkState());
        }
        joinMsg.add("players", playerListJson);
        ServerBroadcaster.broadcast(joinMsg.toString());
    }

    public void broadcastPlayerState(PlayerController player) {
        if (player == null)
            return;
        JsonObject stateMsg = new JsonObject();
        stateMsg.addProperty("status", "update");
        stateMsg.addProperty("type", "PLAYER_STATE_UPDATE");
        stateMsg.add("playerData", player.toNetworkStateWithShip());
        ServerBroadcaster.broadcast(stateMsg.toString());
    }

    private void broadcastPlayerFinishedConstruction(PlayerController player) {
        int finishPosition = constructionManager.getFinishOrder().indexOf(player);
        finishPosition = (finishPosition == -1) ? 0 : finishPosition + 1;
        ServerBroadcaster.broadcast("{\"status\":\"event\",\"type\":\"PLAYER_FINISHED_CONSTRUCTION\",\"playerName\":\""
            + player.getName() + "\",\"playerColor\":\"" + player.getPlayerColor().toString() + "\",\"finishPosition\":"
            + finishPosition + "}");
    }

    private void sendPeekableEventPilesToClients() {
        if (eventDeckManager == null || gameMode == GameMode.TEST_FLIGHT)
            return;
        JsonObject pilesMsg = new JsonObject();
        pilesMsg.addProperty("status", "info");
        pilesMsg.addProperty("type", "PEEKABLE_EVENT_PILES");
        JsonArray pilesArray = new JsonArray();
        for (int i = 0; i < eventDeckManager.getPredictablePilesCount(); i++) {
            List<Event> pile = eventDeckManager.getPredictablePile(i);
            JsonArray pileJson = new JsonArray();
            for (Event event : pile) {
                JsonObject eventDesc = new JsonObject();
                eventDesc.addProperty("name", event.getClass().getSimpleName());
                eventDesc.addProperty("image", event.getNameImage());
                pileJson.add(eventDesc);
            }
            pilesArray.add(pileJson);
        }
        pilesMsg.add("piles", pilesArray);
        ServerBroadcaster.broadcast(pilesMsg.toString());
    }

    public synchronized void playerDisconnected(PlayerController player) {
        if (player == null || !playersByColor.containsKey(player.getPlayerColor())) {
            System.out.println("[GameController] Attempt to disconnect a null or unknown player.");
            return;
        }
        System.out
            .println("[GameController] Giocatore " + player.getName() + " (" + player.getPlayerColor() + ") disconnesso.");
        playersByColor.remove(player.getPlayerColor());
        playerJoinOrder.remove(player.getPlayerColor());
        if (constructionManager != null) {
            constructionManager.handleDisconnectedPlayer(player);
        }
        System.out.println("[GameController] Un giocatore (" + player.getName()
            + ") si è disconnesso. La partita termina come da requisiti.");
        ServerBroadcaster.broadcast("{\"status\":\"event\",\"type\":\"GAME_ABORTED_DISCONNECT\",\"playerName\":\""
            + player.getName() + "\",\"message\":\"Partita terminata a causa della disconnessione di un giocatore.\"}");
        if (flightPhaseManager != null && flightPhaseStarted) {
            flightPhaseManager.endFlightPrematurelyAndScore();
        } else {
            resetForNewGame();
        }
    }

    public enum GamePhase {
        SETUP, LOBBY, CONSTRUCTION, FLIGHT, FINISHED
    }
}