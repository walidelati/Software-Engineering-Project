package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.FinalScore;
import it.polimi.galaxy_trucker.model.Score;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.event.EventDeckManager;
import it.polimi.galaxy_trucker.model.resource.CargoCube;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.StarterCabin;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages the flight phase of the game, handling player order,
 * events during the flight, scoring, and interactions related to the flight mechanics.
 *
 * The FlightPhaseManager class is responsible for controlling the sequence of actions
 * and events during the flight phase, ensuring proper handling of in-flight events,
 * player ship integrity checks, scoring systems, and other game logic associated
 * with this phase.
 */
public class FlightPhaseManager {
    private static final int FLIGHT_TRACK_LAP_THRESHOLD = 20;
    private final GameMode mode;
    private final EventDeckManager eventDeckManager;
    private final List<PlayerController> constructionFinishOrderList;
    private List<PlayerController> playersInFlightOrder;
    private int currentFlightDay;
    private Random diceRoller = new Random();
    private GameController gameController;


    /**
     * Constructs an instance of the FlightPhaseManager class, initializing the flight phase
     * manager with the provided players, event deck manager, and game mode. This constructor
     * sets up the initial flight order and configuration for the game phase, ensuring all
     * players are appropriately positioned and ready for the flight phase to begin.
     *
     * @param playersInFinishOrder a list of PlayerController objects representing the players
     *                             sorted in the order they finished the prior construction phase.
     *                             This order is used to initialize the flight order for the
     *                             flight phase.
     * @param eventDeckManager an EventDeckManager instance that manages the event deck for the
     *                         game. The event deck manager is responsible for managing the
     *                         sequence of events during the flight phase.
     * @param mode the GameMode for the game, which dictates specific rules and behaviors
     *             during the flight phase based on the selected mode of play.
     */
    public FlightPhaseManager(List<PlayerController> playersInFinishOrder, EventDeckManager eventDeckManager,
                              GameMode mode) {
        this.constructionFinishOrderList = new ArrayList<>(playersInFinishOrder);
        this.playersInFlightOrder = new ArrayList<>(playersInFinishOrder);
        this.eventDeckManager = eventDeckManager;
        this.mode = mode;
        this.currentFlightDay = 0;
        for (PlayerController p : this.playersInFlightOrder) {
            p.setFlightPosition(0);
        }
    }

    /**
     * Checks the integrity of the player's ship and handles scenarios where the ship is fragmented,
     * loses key components, or the player becomes ineligible to continue the game.
     * If the ship's structure is invalid or critical ship components are missing, the player
     * may be marked as eliminated. This method processes fragmentation cleanup and updates
     * the player's game state accordingly.
     *
     * Specific checks:
     * - Validates ship structure.
     * - Handles disconnection of ship parts and ensures the starter cabin is present.
     * - Eliminates the player if critical conditions like the absence of a starter cabin
     *   or human crew are met.
     * - Updates the player's elimination status and flight score if necessary.
     *
     * @param player the PlayerController object representing the player whose ship's integrity
     *               is to be checked. This parameter is used to determine the player's
     *               current game status, log relevant messages, and update game state
     *               based on the integrity check results.
     */
    public static void checkPlayerShipIntegrity(PlayerController player) {
        if (player == null || player.isEliminated()) {
            return;
        }
        Ship ship = player.getShip();
        boolean structureValidInitially = ship.validateStructure();
        if (!structureValidInitially && !ship.getComponentMap().isEmpty()) {
            System.out.println("! Nave di " + player.getName() + " frammentata dopo l'evento!");
            if (!ship.hasStarterCabin()) {
                System.out.println("!! " + player.getName() + " ha perso la cabina di partenza! ELIMINATO.");
                player.setEliminated(true);
            } else {
                removeDisconnectedParts(ship, player);
                if (!ship.hasStarterCabin()) {
                    System.out.println("!! " + player.getName()
                        + " ha perso la cabina di partenza durante la pulizia della frammentazione! ELIMINATO.");
                    player.setEliminated(true);
                } else if (!ship.validateStructure() && ship.getComponentMap().size() > 1) {
                    System.out.println("!! " + player.getName()
                        + " nave ancora frammentata o cabina isolata dopo pulizia. ELIMINATO.");
                    player.setEliminated(true);
                }
            }
        }
        if (!player.isEliminated()) {
            if (ship.getTotalHumanCrew() == 0) {
                System.out.println("!! " + player.getName() + " ha perso tutto l'equipaggio umano! ELIMINATO.");
                player.setEliminated(true);
            }
        }
        if (player.isEliminated()) {
            System.out.println("GIOCATORE " + player.getName() + " è stato segnato come ELIMINATO (Integrity Check).");
            player.getCurrentFlightScore().setShipDestroyedOrRetired(true);
            if (!player.hasRetiredEarly()) {
                player.setRetiredEarly(true);
            }
        }
    }

    /**
     * Removes disconnected components from a ship, ensuring that only the parts
     * connected to the starter cabin remain. Any disconnected parts are removed
     * and added to the ship's lost components list. Additionally, the player's
     * game state is updated and broadcasted if any components are removed.
     *
     * Disconnected parts are identified as those that are not part of the
     * contiguous set of components connected to the starter cabin. The compatibility
     * of connectors between the tiles is checked to determine connectivity.
     *
     * This method handles critical errors, such as a ship without a starter cabin,
     * or scenarios where the starter cabin's coordinate is missing in the
     * component map, logging appropriate error messages.
     *
     * @param ship the ship whose components are to be checked and filtered for connectivity.
     *             An instance of Ship containing a mapping of coordinates to ship tiles.
     * @param player the player owning the ship. The method uses this parameter primarily
     *               to log messages related to the player's ship, update lost components,
     *               and broadcast player state changes.
     */
    private static void removeDisconnectedParts(Ship ship, PlayerController player) {
        Map<Coordinate, Tile> components = ship.getComponentMap();
        if (components.isEmpty()) {
            return;
        }
        Optional<Map.Entry<Coordinate, Tile>> starterEntryOpt = components.entrySet().stream()
            .filter(entry -> entry.getValue() instanceof StarterCabin).findFirst();
        if (starterEntryOpt.isEmpty()) {
            System.err.println("ERRORE CRITICO: Nave di " + player.getName()
                + " frammentata E SENZA CABINA DI PARTENZA. Giocatore dovrebbe essere eliminato.");
            return;
        }
        Coordinate starterCoord = starterEntryOpt.get().getKey();
        Set<Coordinate> connectedToStarter = new HashSet<>();
        Deque<Coordinate> toVisit = new ArrayDeque<>();
        if (components.containsKey(starterCoord)) {
            toVisit.push(starterCoord);
            connectedToStarter.add(starterCoord);
        } else {
            System.err.println("ERRORE: Starter cabin coordinate not found in components map for " + player.getName());
            return;
        }
        while (!toVisit.isEmpty()) {
            Coordinate current = toVisit.pop();
            Tile currentTile = components.get(current);
            if (currentTile == null)
                continue;
            for (Direction dir : Direction.values()) {
                Coordinate neighborCoord = current.getAdjacent(dir.toOrientation());
                Tile neighborTile = components.get(neighborCoord);
                if (neighborTile != null && !connectedToStarter.contains(neighborCoord)) {
                    if (ship.areConnectorsCompatible(currentTile, neighborTile, current, neighborCoord)) {
                        connectedToStarter.add(neighborCoord);
                        toVisit.push(neighborCoord);
                    }
                }
            }
        }
        List<Coordinate> toRemoveCoords = new ArrayList<>();
        for (Coordinate c : components.keySet()) {
            if (!connectedToStarter.contains(c)) {
                toRemoveCoords.add(c);
            }
        }
        if (!toRemoveCoords.isEmpty()) {
            System.out.println("    Rimuovendo " + toRemoveCoords.size() + " componenti sconnessi dalla nave di "
                + player.getName() + ".");
            for (Coordinate c : toRemoveCoords) {
                Tile removedTile = ship.removeComponent(c);
                if (removedTile != null) {
                    ship.addLostComponent(removedTile);
                    System.out.println("      Componente perso (sconnesso): " + removedTile.getType() + " a " + c);
                }
            }
            if (player.getGameController() != null) {
                player.getGameController().broadcastPlayerState(player);
            }
        }
    }

    public GameController getGameController() {
        return gameController;
    }

    public void setGameController(GameController gc) {
        this.gameController = gc;
    }

    /**
     * Returns a list of players sorted by their flight positions in descending order,
     * with ties resolved by their positions in the construction finish order list.
     * Players not present in the construction finish order list are assigned the lowest priority.
     *
     * @return a list of PlayerController objects sorted by flight position in descending order,
     *         and further resolved by construction finish order.
     */
    public List<PlayerController> getPlayersByFlightOrder() {
        List<PlayerController> currentPlayers = new ArrayList<>(this.playersInFlightOrder);
        currentPlayers.sort(
            Comparator.comparingInt(PlayerController::getFlightPosition).reversed().thenComparingInt(player -> {
                int index = constructionFinishOrderList.indexOf(player);
                return index == -1 ? Integer.MAX_VALUE : index;
            }));
        return currentPlayers;
    }

    /**
     * Sorts a list of players based on their flight positions and construction finish order.
     * Players are primarily sorted by descending flight position, and ties are then resolved
     * by their index in the construction finish order list. Players not present in the
     * construction finish order list are assigned the lowest priority.
     *
     * @param playersToSort the list of players to be sorted. Each player is represented
     *                      by an instance of PlayerController.
     * @return a list of PlayerController objects sorted by flight position in decreasing order,
     *         and further resolved by construction finish order.
     */
    public List<PlayerController> getPlayersByFlightOrder(List<PlayerController> playersToSort) {
        List<PlayerController> sortedPlayers = new ArrayList<>(playersToSort);
        sortedPlayers.sort(
            Comparator.comparingInt(PlayerController::getFlightPosition).reversed().thenComparingInt(player -> {
                int index = constructionFinishOrderList.indexOf(player);
                return index == -1 ? Integer.MAX_VALUE : index;
            }));
        return sortedPlayers;
    }

    /**
     * Executes the main flight phase of the game. This method handles the progression of events
     * during the flight phase, ensuring that all players participate in the sequence of events
     * until the phase concludes. It involves managing the event deck, processing players' statuses,
     * and checking specific conditions for the continuation or termination of the flight phase.
     *
     * Key functionality:
     * 1. Finalizes the event deck if not already finalized.
     * 2. Initializes and processes each flight day by iterating through the event deck.
     * 3. Reveals and processes each event for active players based on the flight order.
     * 4. Checks player integrity and handles eliminations due to damage or being lapped.
     * 5. Broadcasts updates about player states and manages the transition of game states.
     * 6. Concludes the flight phase by announcing the final scores based on player performance.
     *
     * Special Conditions:
     * - If all players are eliminated, the flight phase ends prematurely.
     * - If one player remains active while there are multiple players in total, special messaging
     *   is executed to notify the sole survivor.
     * - The order of players is updated dynamically after each event based on their positions.
     *
     * This method also provides a detailed output for tracking the progress of the flight phase
     * and ensures consistent behavior through checks such as lap thresholds and event triggers.
     */
    public void startFlight() {
        System.out.println("Inizio Fase di Volo: Modalità=" + mode);
        if (!eventDeckManager.isFinalized()) {
            eventDeckManager.finalizeDeck();
        }
        while (eventDeckManager.hasNext()) {
            currentFlightDay++;
            Event currentEvent = eventDeckManager.nextEvent();
            if (currentEvent == null) {
                System.out.println("Mazzo eventi esaurito inaspettatamente.");
                break;
            }
            System.out.println("\n--- Evento di Volo " + currentFlightDay + " ---");
            System.out.println("Evento Rivelato: " + currentEvent.getClass().getSimpleName() + " ("
                + currentEvent.getNameImage() + ")");
            List<PlayerController> orderedPlayersForEventProcessing = getPlayersByFlightOrder();
            List<PlayerController> activePlayersForEvent = orderedPlayersForEventProcessing.stream()
                .filter(p -> !p.isEliminated()).collect(Collectors.toList());
            if (activePlayersForEvent.isEmpty() && !orderedPlayersForEventProcessing.isEmpty()) {
                System.out.println("Nessun giocatore attivo rimasto per l'evento.");
                break;
            }
            currentEvent.triggerEvent(new ArrayList<>(activePlayersForEvent), this);
            Iterator<PlayerController> playerIterator = this.playersInFlightOrder.iterator();
            while (playerIterator.hasNext()) {
                PlayerController p = playerIterator.next();
                if (!p.isEliminated()) {
                    checkPlayerShipIntegrity(p);
                    if (!p.isEliminated()) {
                        checkIfLapped(p);
                    }
                }
            }
            long activePlayersOverallCount = this.playersInFlightOrder.stream().filter(p -> !p.isEliminated()).count();
            if (activePlayersOverallCount == 0 && !this.playersInFlightOrder.isEmpty()) {
                System.out.println("TUTTI I GIOCATORI SONO STATI ELIMINATI!");
                break;
            }
            if (activePlayersOverallCount == 1 && this.playersInFlightOrder.size() > 1) {
                Optional<PlayerController> soleSurvivor = this.playersInFlightOrder.stream()
                    .filter(p -> !p.isEliminated()).findFirst();
                soleSurvivor.ifPresent(s -> System.out.println(s.getName() + " è l'unico rimasto. Continua il volo."));
            }
            System.out.println("Ordine attuale (dal più avanti) dopo l'evento " + currentFlightDay + ": "
                + getPlayersByFlightOrder().stream().filter(p -> !p.isEliminated())
                .map(p -> p.getName() + "(Pos:" + p.getFlightPosition() + ")")
                .collect(Collectors.toList()));
            if (gameController != null) {
                for (PlayerController p : this.playersInFlightOrder) {
                    gameController.broadcastPlayerState(p);
                }
            }
            if (activePlayersOverallCount <= 1 && this.playersInFlightOrder.size() > 1
                && mode != GameMode.TEST_FLIGHT) {
            }
        }
        System.out.println("\n--- FINE DEL VOLO ---");
        calculateAndAnnounceFinalScores();
    }

    /**
     * Ends the flight phase prematurely and determines scores for all players.
     * This method is invoked when the flight cannot proceed to completion,
     * ensuring that the game transitions to scoring and finalizations appropriately.
     *
     * For each player in the flight order who has been eliminated and has not already
     * retired early, their status is updated to indicate an early retirement. Subsequently,
     * the method calculates and announces the final scores for all players, considering
     * their performance up to the point of premature termination.
     *
     * Key operations performed:
     * 1. Marks eliminated players as having retired early if not already marked.
     * 2. Finalizes scores using `calculateAndAnnounceFinalScores`.
     * 3. Outputs notifications to signal the premature end of the flight phase.
     */
    public void endFlightPrematurelyAndScore() {
        System.out.println("--- VOLO TERMINATO PREMATURAMENTE ---");
        for (PlayerController p : playersInFlightOrder) {
            if (p.isEliminated() && !p.hasRetiredEarly()) {
                p.setRetiredEarly(true);
            }
        }
        calculateAndAnnounceFinalScores();
    }

    public int rollForMeteorImpact(int bound) {
        if (bound <= 0)
            return 0;
        return diceRoller.nextInt(bound);
    }

    public int rollForCombatImpact(int bound) {
        if (bound <= 0)
            return 0;
        return diceRoller.nextInt(bound);
    }

    /**
     * Checks if the specified player has been lapped by the leader
     * and eliminates the player if the condition is met. A player
     * is considered lapped if their flight position is lower than
     * the leader's flight position by a predefined lap threshold.
     *
     * @param playerToCheck the player to evaluate for being lapped.
     *                      This player is eliminated and updated if lapped.
     */
    private void checkIfLapped(PlayerController playerToCheck) {
        if (playerToCheck.isEliminated()) {
            return;
        }
        List<PlayerController> currentActiveSortedPlayers = getPlayersByFlightOrder().stream()
            .filter(p -> !p.isEliminated()).collect(Collectors.toList());
        if (currentActiveSortedPlayers.size() < 2) {
            return;
        }
        PlayerController leader = currentActiveSortedPlayers.get(0);
        if (leader.equals(playerToCheck)) {
            return;
        }
        if (leader.getFlightPosition() > playerToCheck.getFlightPosition() + FLIGHT_TRACK_LAP_THRESHOLD) {
            System.out.println("!! " + playerToCheck.getName() + " (Pos:" + playerToCheck.getFlightPosition()
                + ") è stato doppiato dal leader " + leader.getName() + " (Pos:" + leader.getFlightPosition()
                + ")! ELIMINATO.");
            playerToCheck.setEliminated(true);
            playerToCheck.getCurrentFlightScore().setShipDestroyedOrRetired(true);
            if (!playerToCheck.hasRetiredEarly()) {
                playerToCheck.setRetiredEarly(true);
            }
        }
    }

    public GameMode getMode() {
        return mode;
    }

    public int getCurrentFlightDay() {
        return currentFlightDay;
    }

    /**
     * Evaluates and announces the final scores of players based on their performance
     * during the game. This method considers various factors such as the flight order,
     * cargo points, arrival bonuses, penalties for lost ship components, and bonuses for ships with fewer
     * exposed connectors. It processes each player's data to calculate a comprehensive flight score
     * and determines the overall final standings.
     *
     * The final scores are sorted in descending order of total credits, with tiebreakers based on the
     * flight order and alphabetical sorting of player names. The player(s) with the highest score
     * are flagged as the winner(s). Specific results are broadcasted to notify relevant game systems.
     *
     * Key operations performed:
     * 1. Assigning arrival bonuses based on flight order.
     * 2. Calculating penalties and bonuses, including components lost and exposed connectors.
     * 3. Determining the final standings among players who successfully completed the flight.
     * 4. Broadcasting detailed final scores to subscribed systems or entities.
     */
    private void calculateAndAnnounceFinalScores() {
        System.out.println("\nCalcolo Punteggi Finali (Modalità: " + mode + ")");
        List<FinalScore> finalScoresListStorage = new ArrayList<>();
        int[] arrivalBonuses;
        int beautifulShipBonusAmount;
        if (mode == GameMode.LEVEL_2) {
            arrivalBonuses = new int[]{12, 9, 6, 3};
            beautifulShipBonusAmount = 4;
        } else if (mode == GameMode.TEST_FLIGHT) {
            arrivalBonuses = new int[]{4, 3, 2, 1};
            beautifulShipBonusAmount = 2;
        } else {
            System.err.println("Modalità di gioco non riconosciuta per il calcolo dei punteggi: " + mode);
            arrivalBonuses = new int[]{};
            beautifulShipBonusAmount = 0;
        }
        List<PlayerController> completedFlightPlayers = getPlayersByFlightOrder().stream()
            .filter(p -> !p.isEliminated() && !p.hasRetiredEarly()).collect(Collectors.toList());
        for (int i = 0; i < completedFlightPlayers.size(); i++) {
            PlayerController p = completedFlightPlayers.get(i);
            if (i < arrivalBonuses.length) {
                p.getCurrentFlightScore().setArrivalOrderBonus(arrivalBonuses[i]);
            } else {
                p.getCurrentFlightScore().setArrivalOrderBonus(0);
            }
        }
        if (!completedFlightPlayers.isEmpty() && beautifulShipBonusAmount > 0) {
            int minExposedConnectors = Integer.MAX_VALUE;
            for (PlayerController p : completedFlightPlayers) {
                int exposed = p.getShip().calculateExposedConnectors();
                p.getCurrentFlightScore().setExposedConnectorsCount(exposed);
                if (exposed < minExposedConnectors) {
                    minExposedConnectors = exposed;
                }
            }
            for (PlayerController p : completedFlightPlayers) {
                if (p.getCurrentFlightScore().getExposedConnectorsCount() == minExposedConnectors) {
                    p.getCurrentFlightScore().setBeautifulShipBonus(beautifulShipBonusAmount);
                }
            }
        }
        for (PlayerController player : this.playersInFlightOrder) {
            Score playerScore = player.getCurrentFlightScore();
            Ship ship = player.getShip();
            playerScore.setShipDestroyedOrRetired(player.isEliminated() || player.hasRetiredEarly());
            playerScore.setRetiredEarly(player.hasRetiredEarly());
            List<CargoCube> cargoToSell = ship.getAllCargo();
            playerScore.setCargoPointsFromValuables(cargoToSell, player.hasRetiredEarly());
            int lostComponentCount = ship.getLostComponentsCount();
            playerScore.setLostComponentsPenalty(lostComponentCount);
            if (player.hasRetiredEarly() || player.isEliminated()) {
                playerScore.setArrivalOrderBonus(0);
                playerScore.setBeautifulShipBonus(0);
            }
            System.out.println("  Punteggio Volo per " + player.getName() + ": " + playerScore.calculateFlightScore()
                + " (Crediti Iniziali: " + playerScore.getInitialCredits() + ", Cargo: "
                + playerScore.getCargoPoints() + ", Arrivo: " + playerScore.getArrivalOrderBonus()
                + ", Nave Bella: " + playerScore.getBeautifulShipBonus() + ", Penalità Componenti: -"
                + playerScore.getLostComponentsPenalty() + ")");
            int finalPlayerCredits = playerScore.getFinalCreditsTotalCalculated();
            boolean completedFlightSuccessfully = !player.isEliminated() && !player.hasRetiredEarly();
            int flightOrderForRanking = 0;
            if (completedFlightSuccessfully) {
                int idx = completedFlightPlayers.indexOf(player);
                if (idx != -1) {
                    flightOrderForRanking = idx + 1;
                }
            }
            FinalScore fs = new FinalScore(player.getName(), player.getPlayerColor(), finalPlayerCredits,
                flightOrderForRanking, completedFlightSuccessfully, false);
            player.setOverallFinalScore(fs);
            finalScoresListStorage.add(fs);
        }
        if (!finalScoresListStorage.isEmpty()) {
            finalScoresListStorage.sort(Comparator.comparingInt(FinalScore::getTotalCredits).reversed()
                .thenComparing(fs -> fs.getFlightOrder() == 0 ? Integer.MAX_VALUE : fs.getFlightOrder()));
            if (!finalScoresListStorage.isEmpty()) {
                int maxScore = finalScoresListStorage.get(0).getTotalCredits();
                for (PlayerController p : this.playersInFlightOrder) {
                    FinalScore currentFs = p.getOverallFinalScore();
                    if (currentFs != null && currentFs.getTotalCredits() == maxScore && maxScore >= 1) {
                        p.setOverallFinalScore(new FinalScore(currentFs.getPlayerName(), currentFs.getPlayerColor(),
                            currentFs.getTotalCredits(), currentFs.getFlightOrder(), currentFs.didCompleteFlight(),
                            true));
                    }
                }
            }
        }
        List<FinalScore> updatedFinalScoresForBroadcast = this.playersInFlightOrder.stream()
            .map(PlayerController::getOverallFinalScore).filter(Objects::nonNull)
            .sorted(Comparator.comparingInt(FinalScore::getTotalCredits).reversed()
                .thenComparing(fs -> fs.getFlightOrder() == 0 ? Integer.MAX_VALUE : fs.getFlightOrder())
                .thenComparing(FinalScore::getPlayerName))
            .collect(Collectors.toList());
        System.out.println("\n--- RISULTATI FINALI DETTAGLIATI ---");
        for (FinalScore fs : updatedFinalScoresForBroadcast) {
            System.out.println(fs.toString());
            this.playersInFlightOrder.stream().filter(p -> p.getName().equals(fs.getPlayerName())).findFirst()
                .ifPresent(p -> System.out.println(p.getCurrentFlightScore().toString()));
        }
        if (gameController != null) {
            gameController.notifyGameOver(updatedFinalScoresForBroadcast);
        } else {
            System.err.println(
                "GameController non impostato in FlightPhaseManager. Impossibile notificare fine partita.");
        }
    }

    /**
     * Computes and returns the final results of the players in the game.
     * The results are sorted by total credits in descending order, flight order
     * for tie-breaking (players with a flight order of 0 are assigned the lowest priority),
     * and finally by player name in alphabetical order.
     *
     * @return a list of FinalScore objects representing the final results of all players.
     */
    public List<FinalScore> getFinalResults() {
        return this.playersInFlightOrder.stream().map(PlayerController::getOverallFinalScore).filter(Objects::nonNull)
            .sorted(Comparator.comparingInt(FinalScore::getTotalCredits).reversed()
                .thenComparing(fs -> fs.getFlightOrder() == 0 ? Integer.MAX_VALUE : fs.getFlightOrder())
                .thenComparing(FinalScore::getPlayerName))
            .collect(Collectors.toList());
    }
}