package it.polimi.galaxy_trucker.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.FinalScore;
import it.polimi.galaxy_trucker.model.Score;
import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.ship.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The PlayerController class represents a controller for a player in a game. It manages player-specific
 * attributes and actions, such as scores, tiles, decisions, and game-related states. It interacts with various
 * components like the client notifier, game controller, and game mode to facilitate player interactions and choices.
 */
public class PlayerController {
    private static final long CHOICE_TIMEOUT_MS = 30000;
    private final String name;
    private final List<Tile> reservedTiles;
    private final transient Map<String, PendingChoice<?>> pendingNetworkChoices = new HashMap<>();
    private Ship ship;
    private PlayerColor color;
    private boolean finishedConstruction = false;
    private GameMode gameMode;
    private Tile tileInHand;
    private Score currentFlightScore;
    private FinalScore overallFinalScore;
    private int flightPosition = 0;
    private boolean eliminated = false;
    private boolean retiredEarly = false;
    private transient ClientNotifier clientNotifier;
    private transient GameController gameController;

    public PlayerController(String name) {
        this.name = name;
        this.ship = new Ship();
        this.reservedTiles = new ArrayList<>();
        this.currentFlightScore = new Score();
    }

    public void setClientNotifier(ClientNotifier notifier) {
        this.clientNotifier = notifier;
    }

    public String generateChoiceContextId(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString();
    }

    /**
     * Resolves a pending boolean choice with the provided context ID and decision.
     * If a matching pending choice is found for the given context ID, its result is updated
     * to reflect the provided decision. If no matching pending choice is found, an error
     * is logged. This method is thread-safe to ensure consistent updates of pending choices.
     *
     * @param choiceContextId The unique identifier for the pending boolean choice.
     * @param decision        The boolean decision to resolve the pending choice with.
     */
    public void resolveBooleanChoice(String choiceContextId, boolean decision) {
        synchronized (pendingNetworkChoices) {
            PendingChoice<?> pending = pendingNetworkChoices.get(choiceContextId);
            if (pending instanceof PendingChoice) {
                @SuppressWarnings("unchecked")
                PendingChoice<Boolean> typedPending = (PendingChoice<Boolean>) pending;
                typedPending.setResult(decision);
            } else {
                System.err.println("Error: No pending boolean choice found for context ID: " + choiceContextId);
            }
        }
    }

    /**
     * Resolves a pending alien choice with the provided context ID and specified alien color name.
     * If the alien color name is invalid, it logs an error and sets the pending result to null.
     * This method ensures thread-safe handling of the pending choice and updates its status
     * accordingly. If no matching pending choice is found for the provided context ID, an error
     * is logged.
     *
     * @param choiceContextId the unique identifier for the pending choice.
     * @param alienColorName  the name of the alien color, expected to match a value in the AlienColor enum.
     */
    public void resolveAlienChoice(String choiceContextId, String alienColorName) {
        synchronized (pendingNetworkChoices) {
            PendingChoice<?> pending = pendingNetworkChoices.get(choiceContextId);
            if (pending instanceof PendingChoice) {
                @SuppressWarnings("unchecked")
                PendingChoice<AlienColor> typedPending = (PendingChoice<AlienColor>) pending;
                try {
                    typedPending.setResult(
                        alienColorName != null ? AlienColor.valueOf(alienColorName.toUpperCase()) : null);
                } catch (IllegalArgumentException e) {
                    System.err.println("Invalid alien color string received: " + alienColorName);
                    typedPending.setResult(null);
                }
            } else {
                System.err.println("Error: No pending alien choice found for context ID: " + choiceContextId);
            }
        }
    }

    /**
     * Resolves a pending planet choice by associating the provided planet ID with a specified choice context ID.
     * If a matching pending choice is found for the given context ID, its result is updated with the provided planet ID.
     * If no matching pending choice exists, an error is logged. This method ensures thread-safe handling of the
     * pending choices and their resolution.
     *
     * @param choiceContextId The unique identifier for the pending planet choice.
     * @param planetId The ID of the planet to resolve the pending choice with.
     */
    public void resolvePlanetChoice(String choiceContextId, int planetId) {
        synchronized (pendingNetworkChoices) {
            PendingChoice<?> pending = pendingNetworkChoices.get(choiceContextId);
            if (pending instanceof PendingChoice) {
                @SuppressWarnings("unchecked")
                PendingChoice<Integer> typedPending = (PendingChoice<Integer>) pending;
                typedPending.setResult(planetId);
            } else {
                System.err.println("Error: No pending planet choice found for ID: " + choiceContextId);
            }
        }
    }

    /**
     * Resolves a pending cargo choice with the provided context ID and specified list of cargo color names.
     * This method updates the result of the corresponding pending choice with a list of {@code CargoValue}
     * instances derived from the provided color names. If the list is null or contains invalid color names,
     * an empty list is used as the result. If no pending choice matches the context ID, an error is logged.
     * This method is thread-safe to ensure consistent updates to pending choices.
     *
     * @param choiceContextId The unique identifier for the pending cargo choice.
     * @param chosenCargoColorNames A list of cargo color names (as strings) to resolve the pending choice with.
     *                              Each name is expected to correspond to a value in the {@code CargoValue} enum.
     */
    public void resolveCargoChoice(String choiceContextId, List<String> chosenCargoColorNames) {
        synchronized (pendingNetworkChoices) {
            PendingChoice<?> pending = pendingNetworkChoices.get(choiceContextId);
            if (pending instanceof PendingChoice) {
                @SuppressWarnings("unchecked")
                PendingChoice<List<CargoValue>> typedPending = (PendingChoice<List<CargoValue>>) pending;
                if (chosenCargoColorNames == null) {
                    typedPending.setResult(Collections.emptyList());
                } else {
                    try {
                        List<CargoValue> chosenCargo = chosenCargoColorNames.stream()
                            .map(s -> CargoValue.valueOf(s.toUpperCase())).collect(Collectors.toList());
                        typedPending.setResult(chosenCargo);
                    } catch (IllegalArgumentException e) {
                        System.err.println("Invalid cargo color string received in list: " + chosenCargoColorNames);
                        typedPending.setResult(Collections.emptyList());
                    }
                }
            } else {
                System.err.println("Error: No pending cargo choice found for ID: " + choiceContextId);
            }
        }
    }

    /**
     * Retrieves the result of a pending choice associated with the given choice context ID.
     * If the result is not available within the predefined timeout period or the context ID
     * does not correspond to an existing pending choice, the specified default value is returned.
     * This method ensures thread-safe access to the pending choices collection while retrieving or
     * removing the pending choice.
     *
     * @param <T>             The type of the result expected.
     * @param choiceContextId A unique identifier for the pending choice whose result is being retrieved.
     * @param logPrefix       A string used as a prefix for log messages.
     * @param defaultValue    The value to be returned if the pending choice result is not available
     *                        or no pending choice matches the given context ID.
     * @return The result of the pending choice if successfully retrieved; otherwise, the default value.
     */
    private <T> T getChoiceResult(String choiceContextId, String logPrefix, T defaultValue) {
        PendingChoice<?> pending;
        synchronized (pendingNetworkChoices) {
            pending = pendingNetworkChoices.get(choiceContextId);
        }
        if (pending == null) {
            System.err.println(logPrefix + " - Error: PendingChoice object not found for " + choiceContextId);
            return defaultValue;
        }
        try {
            @SuppressWarnings("unchecked")
            T result = (T) pending.getResult(CHOICE_TIMEOUT_MS);
            if (result == null && !pending.isResultSet()) {
                System.out.println(logPrefix + " - Timed out waiting for client choice (" + choiceContextId
                    + "). Using default: " + defaultValue);
                return defaultValue;
            }
            System.out.println(logPrefix + " - Received client choice (" + choiceContextId + "): " + result);
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println(logPrefix + " - Interrupted waiting for client choice (" + choiceContextId
                + "). Using default: " + defaultValue);
            return defaultValue;
        } finally {
            synchronized (pendingNetworkChoices) {
                pendingNetworkChoices.remove(choiceContextId);
            }
        }
    }

    /**
     * Determines whether the player chooses to use a battery in a specific game context.
     * If the {@code clientNotifier} is not set, the method defaults the choice to {@code true}.
     * Otherwise, the method initiates an asynchronous choice process via the {@code clientNotifier}.
     * The result of the choice is returned after resolving the player's input or a default value on timeout.
     *
     * @param contextMessage a message providing context for the battery use decision.
     * @param forTile the target {@code Tile} related to the battery use scenario; if {@code null}, the context is general.
     * @return {@code true} if the player chooses to use a battery; {@code false} otherwise. Defaults to {@code true} if the {@code clientNotifier} is not set.
     */
    public boolean chooseToUseBattery(String contextMessage, Tile forTile) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting choice for battery use to true.");
            return true;
        }
        String choiceContextId = generateChoiceContextId("use_battery");
        String targetDetails = (forTile != null) ? forTile.getType().toString() + "_" + forTile.getImage()
            : "general_battery_use";
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, contextMessage, targetDetails);
        return getChoiceResult(choiceContextId, "[BatteryChoice]", true);
    }

    /**
     * Determines whether the player chooses to land on a specific planet to gain available cargo.
     * If the {@code clientNotifier} is not set, the method defaults the landing choice to {@code true}.
     * Otherwise, the method initiates an asynchronous choice process via the {@code clientNotifier},
     * and resolves the choice based on player input. The result of the choice is then returned.
     *
     * @param planetIdToOffer the ID of the planet being offered for landing.
     * @param cargoOptions a list of {@code CargoValue} objects representing the cargo available on the planet;
     *                     may be {@code null} if no cargo options are available.
     * @return {@code true} if the player decides to land on the planet; {@code false} otherwise.
     *         Defaults to {@code true} if the {@code clientNotifier} is not set.
     */
    public boolean chooseToLandOnPlanet(int planetIdToOffer, List<CargoValue> cargoOptions) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting planet landing choice to true.");
            return true;
        }
        String choiceContextId = generateChoiceContextId("land_planet_" + planetIdToOffer);
        String prompt = "Atterrare sul pianeta " + planetIdToOffer + " per ottenere merci ("
            + (cargoOptions != null ? cargoOptions.stream().map(Enum::name).collect(Collectors.joining(", "))
            : "N/A")
            + ")? ";
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "planet_" + planetIdToOffer);
        return getChoiceResult(choiceContextId, "[PlanetLandingChoice]", false);
    }

    public GameController getGameController() {
        return this.gameController;
    }

    public void setGameController(GameController gameController) {
        this.gameController = gameController;
    }

    /**
     * Allows the player to choose a planet to land on from a set of available options.
     * This method generates a prompt for the client to make the selection and waits for the player's response.
     * The result of the choice is returned, or a default value if no valid choice is made.
     *
     * @param availablePlanetIds A list of planet IDs that the player can choose from. Cannot be null or empty.
     * @param cargoPerPlanetId A map where each planet ID is associated with a list of available {@code CargoValue} items on that planet.
     *                         This provides additional context about the resources available on each planet.
     * @return The ID of the selected planet if the player makes a valid choice, or -1 if no choice is made,
     *         the available options are invalid, or the client notifier is not set.
     */
    public int choosePlanetToLandOn(List<Integer> availablePlanetIds, Map<Integer, List<CargoValue>> cargoPerPlanetId) {
        if (clientNotifier == null || availablePlanetIds == null || availablePlanetIds.isEmpty()) {
            return -1;
        }
        String choiceContextId = generateChoiceContextId("select_planet");
        String prompt = "Scegli un pianeta su cui atterrare (opzioni: "
            + availablePlanetIds.stream().map(String::valueOf).collect(Collectors.joining(", "))
            + ") o inserisci -1 per 'nessuno'.";
        PendingChoice<Integer> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestPlanetChoice(this.name, choiceContextId, prompt, cargoPerPlanetId);
        return getChoiceResult(choiceContextId, "[PlanetSelection]", -1);
    }

    /**
     * Evaluates whether the player wants to take advantage of an opportunity involving
     * an abandoned ship. This decision involves sacrificing a certain amount of crew
     * members, gaining credits, and losing a number of days. The choice is communicated
     * to a client notifier, and the result is returned based on user input or system defaults.
     *
     * @param requiredCrew the number of crew members to be sacrificed if the opportunity is taken
     * @param creditsReward the amount of credits to be gained if the opportunity is taken
     * @param daysLost the number of days to be lost if the opportunity is taken
     * @return true if the player chooses to accept the abandoned ship opportunity, false otherwise
     */
    public boolean chooseToUseAbandonedShipOpportunity(int requiredCrew, int creditsReward, int daysLost) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting abandoned ship choice to false.");
            return false;
        }
        String choiceContextId = generateChoiceContextId("abandoned_ship");
        String prompt = "Nave Abbandonata: sacrificare " + requiredCrew + " equipaggio per " + creditsReward
            + " crediti e perdere " + daysLost + " giorni?";
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "abandoned_ship_opportunity");
        return getChoiceResult(choiceContextId, "[AbandonedShipChoice]", false);
    }

    /**
     * Determines whether to use the opportunity of an abandoned station based on the required crew,
     * potential cargo rewards, and days lost. This method communicates with a client notifier to request
     * a decision and processes the player's choice.
     *
     * @param requiredCrew the minimum number of crew members required to take advantage of the opportunity
     * @param cargoReward a list of cargo values representing the potential rewards for using the station, or null if not applicable
     * @param daysLost the number of days that will be lost if the opportunity is utilized
     * @return true if the player chooses to use the abandoned station opportunity, false otherwise
     */
    public boolean chooseToUseAbandonedStationOpportunity(int requiredCrew, List<CargoValue> cargoReward,
                                                          int daysLost) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting abandoned station choice to false.");
            return false;
        }
        String choiceContextId = generateChoiceContextId("abandoned_station");
        String prompt = "Stazione Abbandonata: avere almeno " + requiredCrew + " equipaggio per ottenere merci ("
            + (cargoReward != null ? cargoReward.stream().map(Enum::name).collect(Collectors.joining(", ")) : "N/A")
            + ") e perdere " + daysLost + " giorni?";
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "abandoned_station_opportunity");
        return getChoiceResult(choiceContextId, "[AbandonedStationChoice]", false);
    }

    /**
     * Determines whether to accept the pirate's reward based on a player decision.
     * If the client notifier is not set, the method defaults the decision to true
     * and logs an error message.
     *
     * This method interacts with the client notifier to request a choice from the
     * player and waits for the player's decision.
     *
     * @param prompt The message prompt to display to the player regarding the pirate reward decision.
     * @return A boolean indicating the player's decision. Returns true if the player chooses to
     *         take the pirate reward or if there is no notifier set; otherwise, returns false.
     */
    public boolean chooseToTakePirateReward(String prompt) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting pirate reward choice to true.");
            return true;
        }
        String choiceContextId = generateChoiceContextId("pirate_reward");
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "pirate_reward_decision");
        return getChoiceResult(choiceContextId, "[PirateRewardChoice]", true);
    }

    /**
     * Handles the decision-making process for whether to take a smuggler's reward.
     * This method interacts with the client notifier to present a choice to the user
     * and waits for their decision. If the notifier is unavailable, defaults to accepting
     * the smuggler's reward.
     *
     * @param prompt The message or prompt presented to the player, requesting their decision.
     * @return A boolean indicating the player's choice. Returns true if the user decides to take
     *         the smuggler reward or if the decision defaults to true due to unavailability
     *         of the client notifier.
     */
    public boolean chooseToTakeSmugglerReward(String prompt) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting smuggler reward choice to true.");
            return true;
        }
        String choiceContextId = generateChoiceContextId("smuggler_reward");
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "smuggler_reward_decision");
        return getChoiceResult(choiceContextId, "[SmugglerRewardChoice]", true);
    }

    /**
     * Handles the player's choice to take a slaver reward by interacting with the client notifier.
     * If the client notifier is not set, it defaults to taking the reward.
     *
     * @param prompt The message prompt to display to the player when requesting the choice.
     * @return A boolean result indicating whether the player chose to take the slaver reward (true)
     *         or rejected it (false). Defaults to true if no client notifier is available.
     */
    public boolean chooseToTakeSlaverReward(String prompt) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Defaulting slaver reward choice to true.");
            return true;
        }
        String choiceContextId = generateChoiceContextId("slaver_reward");
        PendingChoice<Boolean> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestBooleanChoice(this.name, choiceContextId, prompt, "slaver_reward_decision");
        return getChoiceResult(choiceContextId, "[SlaverRewardChoice]", true);
    }

    /**
     * Chooses an alien color to place in a specific cabin, based on available options.
     * Interacts with a clientNotifier to provide options and gather player input.
     *
     * @param availableSupportedAliens a list of AlienColor instances that the player can choose from
     * @param targetCabin the cabin where the alien will be placed, used for contextual information
     * @return the chosen AlienColor instance, or null if no choice is made or an error occurs
     */
    public AlienColor chooseAlienToPlace(List<AlienColor> availableSupportedAliens, Cabin targetCabin) {
        if (clientNotifier == null || availableSupportedAliens == null || availableSupportedAliens.isEmpty()) {
            System.err.println("ClientNotifier not set or no aliens to choose for PlayerController " + name
                + ". Defaulting to no alien placement.");
            return null;
        }
        String choiceContextId = generateChoiceContextId("place_alien");
        String targetCabinCoordStr = (targetCabin != null && ship != null && ship.getCoordinateOf(targetCabin) != null)
            ? ship.getCoordinateOf(targetCabin).toString()
            : "unknown_cabin";
        String prompt = "In cabina " + targetCabinCoordStr + " puoi piazzare alieni: "
            + availableSupportedAliens.stream().map(Enum::name).collect(Collectors.joining(", "))
            + ". Scegli un colore (o 'nessuno' inviando null/vuoto).";
        List<String> colorNames = availableSupportedAliens.stream().map(Enum::name).collect(Collectors.toList());
        PendingChoice<AlienColor> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestAlienChoice(this.name, choiceContextId, prompt, colorNames, targetCabinCoordStr);
        return getChoiceResult(choiceContextId, "[PlaceAlienChoice]", null);
    }

    /**
     * Chooses an alien to remove from the given list of aliens on the ship.
     * If no client notifier is set or the list of aliens is null or empty,
     * defaults to returning the first available alien if any.
     * Otherwise, prompts the client to select an alien color for removal.
     *
     * @param aliensOnShip the list of AlienColor objects representing the aliens currently on the ship
     * @return the chosen AlienColor to be removed, or null if no choice could be made
     */
    public AlienColor chooseAlienToRemove(List<AlienColor> aliensOnShip) {
        if (clientNotifier == null || aliensOnShip == null || aliensOnShip.isEmpty()) {
            System.err.println("ClientNotifier not set or no aliens to remove for PlayerController " + name
                + ". Defaulting to removing first available if any.");
            return (aliensOnShip != null && !aliensOnShip.isEmpty()) ? aliensOnShip.get(0) : null;
        }
        String choiceContextId = generateChoiceContextId("remove_alien");
        String prompt = "Devi cedere un alieno. Quelli a bordo sono: "
            + aliensOnShip.stream().map(Enum::name).collect(Collectors.joining(", "))
            + ". Scegli un colore da rimuovere.";
        List<String> colorNames = aliensOnShip.stream().map(Enum::name).collect(Collectors.toList());
        PendingChoice<AlienColor> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestAlienChoice(this.name, choiceContextId, prompt, colorNames, "ship_overall_alien_removal");
        return getChoiceResult(choiceContextId, "[RemoveAlienChoice]", aliensOnShip.get(0));
    }

    /**
     * Allows the player to choose which cargo to load from a list of available options,
     * limited by a maximum specified amount. Prompts the client to make a selection and
     * processes the chosen cargo, ensuring it adheres to the allowed limits.
     *
     * @param availableCargo the list of cargo items available for the player to load
     * @param maxCanLoadPlayerSpecific the maximum number of cargo items that the player is allowed to load
     * @return a list of cargo items chosen by the player, up to the specified maximum;
     * returns an empty list if no cargo is chosen or if conditions for choosing cargo are not met
     */
    public List<CargoValue> chooseCargoToLoad(List<CargoValue> availableCargo, int maxCanLoadPlayerSpecific) {
        if (clientNotifier == null) {
            System.err.println("ClientNotifier not set for PlayerController " + name
                + ". Cannot request cargo choice. Defaulting to empty list.");
            return Collections.emptyList();
        }
        if (availableCargo == null || availableCargo.isEmpty() || maxCanLoadPlayerSpecific <= 0) {
            System.out.println("[PlayerController:" + name
                + "] No cargo available to load or no space/capacity. Skipping choice.");
            return Collections.emptyList();
        }
        String choiceContextId = generateChoiceContextId("load_cargo");
        String prompt = "Scegli quali merci caricare (fino a " + maxCanLoadPlayerSpecific
            + " unità) dalla seguente lista: "
            + availableCargo.stream().map(Enum::name).collect(Collectors.joining(", "))
            + ". Invia la tua selezione come lista di nomi di colori (es. ['RED', 'BLUE']).";
        PendingChoice<List<CargoValue>> pending = new PendingChoice<>(choiceContextId);
        synchronized (pendingNetworkChoices) {
            pendingNetworkChoices.put(choiceContextId, pending);
        }
        clientNotifier.requestCargoChoice(this.name, choiceContextId, prompt, new ArrayList<>(availableCargo),
            maxCanLoadPlayerSpecific);
        List<CargoValue> chosenCargo = getChoiceResult(choiceContextId, "[CargoLoadChoice]", Collections.emptyList());
        if (chosenCargo == null) {
            chosenCargo = Collections.emptyList();
        }
        if (chosenCargo.size() > maxCanLoadPlayerSpecific) {
            System.err.println("[PlayerController:" + name + "] Client returned too many cargo items ("
                + chosenCargo.size() + "). Truncating to max allowed: " + maxCanLoadPlayerSpecific);
            chosenCargo = chosenCargo.subList(0, maxCanLoadPlayerSpecific);
        }
        System.out.println("[PlayerController:" + name + "] Player chose to load: " + chosenCargo);
        return chosenCargo;
    }

    public void initializeForNewFlight(GameMode mode, PlayerColor color, BoardTemplate template, int initialCredits) {
        this.gameMode = mode;
        this.color = color;
        this.ship = new Ship();
        this.ship.generateStarterShip(BoardLevel.valueOf(mode.name()), color);
        this.finishedConstruction = false;
        this.eliminated = false;
        this.retiredEarly = false;
        this.flightPosition = 0;
        this.tileInHand = null;
        this.reservedTiles.clear();
        this.currentFlightScore = new Score();
        this.currentFlightScore.setInitialCredits(initialCredits);
        if (this.ship != null) {
            this.ship.addCredits(initialCredits);
        }
        this.pendingNetworkChoices.clear();
    }

    public void advancePosition(int steps) {
        this.flightPosition += steps;
    }

    public int getFlightPosition() {
        return flightPosition;
    }

    public void setFlightPosition(int flightPosition) {
        this.flightPosition = flightPosition;
    }

    public String getName() {
        return name;
    }

    public Ship getShip() {
        return ship;
    }

    public PlayerColor getPlayerColor() {
        return color;
    }

    public void setPlayerColor(PlayerColor color) {
        this.color = color;
    }

    public GameMode getGameMode() {
        return this.gameMode;
    }

    public void setGameMode(GameMode mode) {
        this.gameMode = mode;
    }

    public boolean isConstructionFinished() {
        return finishedConstruction;
    }

    public void setConstructionFinished(boolean finished) {
        this.finishedConstruction = finished;
    }

    public Tile getTileInHand() {
        return tileInHand;
    }

    public void setTileInHand(Tile tile) {
        this.tileInHand = tile;
    }

    public List<Tile> getReservedTiles() {
        return new ArrayList<>(reservedTiles);
    }

    public boolean canReserveMoreTiles() {
        return reservedTiles.size() < 2;
    }

    public boolean addReservedTile(Tile tile) {
        if (canReserveMoreTiles()) {
            reservedTiles.add(tile);
            return true;
        }
        return false;
    }

    public boolean removeReservedTile(Tile tile) {
        return reservedTiles.remove(tile);
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
        if (eliminated) {
            this.retiredEarly = true;
            this.currentFlightScore.setShipDestroyedOrRetired(true);
            this.currentFlightScore.setRetiredEarly(true);
        }
    }

    public boolean hasRetiredEarly() {
        return retiredEarly;
    }

    public void setRetiredEarly(boolean retiredEarly) {
        this.retiredEarly = retiredEarly;
        this.currentFlightScore.setRetiredEarly(retiredEarly);
        if (retiredEarly)
            this.currentFlightScore.setShipDestroyedOrRetired(true);
    }

    public Score getCurrentFlightScore() {
        return currentFlightScore;
    }

    public FinalScore getOverallFinalScore() {
        return overallFinalScore;
    }

    public void setOverallFinalScore(FinalScore finalScore) {
        this.overallFinalScore = finalScore;
    }

    /**
     * Converts the state of the object to a JSON representation suitable for network transmission.
     * This method collects various attributes, including player properties, ship details,
     * and other related data, and stores them in a {@link JsonObject}.
     *
     * @return A {@link JsonObject} representing the network state of the object, including
     *         attributes such as the player's name, color, flight position, elimination status,
     *         construction status, and information about the player's ship (crew count, cargo count,
     *         credits, etc.). If no ship is present, default values (e.g., 0 for numeric properties) are used.
     */
    public JsonObject toNetworkState() {
        JsonObject state = new JsonObject();
        state.addProperty("name", getName());
        if (color != null)
            state.addProperty("color", getPlayerColor().toString());
        state.addProperty("flightPosition", flightPosition);
        state.addProperty("isEliminated", eliminated);
        state.addProperty("finishedConstruction", finishedConstruction);
        Ship currentShip = getShip();
        if (currentShip != null) {
            state.addProperty("crewCount", currentShip.getTotalCrew());
            state.addProperty("humanCrew", currentShip.getTotalHumanCrew());
            state.addProperty("alienCrew", currentShip.getTotalAlienCrew());
            state.addProperty("cargoCount", currentShip.getAllCargo().size());
            state.addProperty("credits", currentShip.getCredits());
            state.addProperty("exposedConnectors", currentShip.calculateExposedConnectors());
            if (tileInHand != null)
                state.addProperty("tileInHandType", tileInHand.getType().toString());
            else
                state.add("tileInHandType", null);
            state.addProperty("reservedTilesCount", reservedTiles.size());
        } else {
            state.addProperty("crewCount", 0);
            state.addProperty("humanCrew", 0);
            state.addProperty("alienCrew", 0);
            state.addProperty("cargoCount", 0);
            state.addProperty("credits", 0);
            state.addProperty("exposedConnectors", 0);
            state.add("tileInHandType", null);
            state.addProperty("reservedTilesCount", 0);
        }
        return state;
    }

    /**
     * Converts the current state, including detailed ship components and reserved tiles,
     * into a JSON representation suitable for network communication.
     * This includes information about the ship's layout, the state of reserved tiles,
     * and the tile currently in hand (if present).
     *
     * @return a JsonObject containing the network state with detailed information about
     * the ship, reserved tiles, and the tile in hand.
     */
    public JsonObject toNetworkStateWithShip() {
        JsonObject state = toNetworkState();
        Ship currentShip = getShip();
        if (currentShip != null) {
            JsonArray shipLayoutJson = new JsonArray();
            for (Map.Entry<Coordinate, Tile> entry : currentShip.getComponentMap().entrySet()) {
                JsonObject tileObj = new JsonObject();
                tileObj.addProperty("type", entry.getValue().getType().toString());
                tileObj.addProperty("image", entry.getValue().getImage());
                tileObj.addProperty("orientation", entry.getValue().getOrientation().toString());
                tileObj.addProperty("x", entry.getKey().getX());
                tileObj.addProperty("y", entry.getKey().getY());
                JsonObject connectors = new JsonObject();
                connectors.addProperty("top", entry.getValue().getTopConnector().toString());
                connectors.addProperty("right", entry.getValue().getRightConnector().toString());
                connectors.addProperty("bottom", entry.getValue().getBottomConnector().toString());
                connectors.addProperty("left", entry.getValue().getLeftConnector().toString());
                tileObj.add("connectors", connectors);
                if (entry.getValue() instanceof Battery) {
                    tileObj.addProperty("batteryCharges", ((Battery) entry.getValue()).getAvailable());
                } else if (entry.getValue() instanceof Cannon) {
                    tileObj.addProperty("isDoubleCannon", ((Cannon) entry.getValue()).isDouble());
                }
                shipLayoutJson.add(tileObj);
            }
            state.add("shipLayoutDetailed", shipLayoutJson);
            JsonArray reservedTilesJson = new JsonArray();
            for (Tile resTile : reservedTiles) {
                JsonObject tileObj = new JsonObject();
                tileObj.addProperty("type", resTile.getType().toString());
                tileObj.addProperty("image", resTile.getImage());
                tileObj.addProperty("orientation", resTile.getOrientation().toString());
                JsonObject rConnectors = new JsonObject();
                rConnectors.addProperty("top", resTile.getTopConnector().toString());
                rConnectors.addProperty("right", resTile.getRightConnector().toString());
                rConnectors.addProperty("bottom", resTile.getBottomConnector().toString());
                rConnectors.addProperty("left", resTile.getLeftConnector().toString());
                tileObj.add("connectors", rConnectors);
                reservedTilesJson.add(tileObj);
            }
            state.add("reservedTilesDetailed", reservedTilesJson);
            if (tileInHand != null) {
                JsonObject tileInHandJson = new JsonObject();
                tileInHandJson.addProperty("type", tileInHand.getType().toString());
                tileInHandJson.addProperty("image", tileInHand.getImage());
                tileInHandJson.addProperty("orientation", tileInHand.getOrientation().toString());
                JsonObject connectors = new JsonObject();
                connectors.addProperty("top", tileInHand.getTopConnector().toString());
                connectors.addProperty("right", tileInHand.getRightConnector().toString());
                connectors.addProperty("bottom", tileInHand.getBottomConnector().toString());
                connectors.addProperty("left", tileInHand.getLeftConnector().toString());
                tileInHandJson.add("connectors", connectors);
                state.add("tileInHandDetailed", tileInHandJson);
            } else {
                state.add("tileInHandDetailed", null);
            }
        } else {
            state.add("shipLayoutDetailed", new JsonArray());
            state.add("reservedTilesDetailed", new JsonArray());
            state.add("tileInHandDetailed", null);
        }
        return state;
    }
}