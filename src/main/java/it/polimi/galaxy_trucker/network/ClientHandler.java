package it.polimi.galaxy_trucker.network;

import com.google.gson.*;
import it.polimi.galaxy_trucker.controller.ClientNotifier;
import it.polimi.galaxy_trucker.controller.ConstructionPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The ClientHandler class is responsible for managing communication between the server
 * and a single client. It operates in a dedicated thread to handle client requests and
 * process server responses independently. This class facilitates various game operations,
 * ensuring proper synchronization and validation of client commands.
 *
 * Fields:
 * - clientSocket: Represents the communication socket specific to the connected client.
 * - controller: The GameController instance that orchestrates the game logic and state.
 * - in: Input stream for receiving messages or requests from the client.
 * - out: Output stream for sending responses or requests to the client.
 * - playerController: Manages player-specific actions and state.
 * - gson: The Gson instance for JSON serialization and deserialization.
 *
 * Methods:
 * - ClientHandler(Socket socket, GameController controller): Constructor to initialize
 *   the client handler with the client socket and the main game controller.
 *
 * - run(): This method handles the main logic of client communication, including request
 *   validation, execution, and appropriate response generation. It ensures seamless
 *   management of player actions, error handling, and cleanup upon disconnection.
 *
 * - handleConstructionCommands(String command, JsonObject jsonRequest, ConstructionPhaseManager manager):
 *   Processes client commands related to the game's construction phase. Delegates specific
 *   actions to helper methods and validates player-specific states and inputs.
 *
 * - handleMakeChoice(JsonObject jsonRequest): Handles client requests to make game-related
 *   choices, validating the input and executing logic based on the choice type and context.
 *
 * - sendRequestToClient(JsonObject requestJson): Sends a JSON-formatted request to the client.
 *
 * - requestBooleanChoice(String playerId, String choiceContextId, String prompt, String targetDetails):
 *   Requests a yes/no choice from the specified player.
 *
 * - requestAlienChoice(String playerId, String choiceContextId, String prompt, List<String> availableAlienColors, String targetCabinDetailsJson):
 *   Prompts the specified player to select an alien based on the given options.
 *
 * - requestPlanetChoice(String playerId, String choiceContextId, String prompt, Map<Integer, List<CargoValue>> planetOptions):
 *   Requests the player to choose a planet and its associated cargo details.
 *
 * - requestCargoChoice(String playerId, String choiceContextId, String prompt, List<CargoValue> availableCargo, int maxCanLoad):
 *   Prompts the player to make a cargo selection using the provided constraints.
 *
 * - handleJoin(JsonObject jsonRequest): Manages the "join" command to register a player
 *   to the game session.
 *
 * - handleGetState(): Retrieves the current game state and sends it to the client.
 *
 * - handleDrawRandomTile(ConstructionPhaseManager manager): Processes a client's request
 *   to draw a random tile during the construction phase.
 *
 * - handlePlaceTile(JsonObject jsonRequest, ConstructionPhaseManager manager): Manages
 *   the placement of a tile as requested by the client.
 *
 * - handleReserveTile(ConstructionPhaseManager manager): Handles tile reservation requests
 *   during the construction phase.
 *
 * - handleDiscardTile(ConstructionPhaseManager manager): Processes tile discarding requests
 *   from the client.
 *
 * - handleGetDiscardedTiles(ConstructionPhaseManager manager): Retrieves the list of
 *   discarded tiles requested by the client.
 *
 * - handleTakeDiscardedTile(JsonObject jsonRequest, ConstructionPhaseManager manager):
 *   Handles requests to pick a tile from the discarded tiles.
 *
 * - handleGetReservedTiles(ConstructionPhaseManager manager): Retrieves a player's reserved tiles.
 *
 * - handlePlaceReservedTile(JsonObject jsonRequest, ConstructionPhaseManager manager):
 *   Processes the placement of a reserved tile.
 *
 * - handlePeekEventPile(JsonObject jsonRequest): Handles requests to preview the event pile.
 *
 * - getPlayerFullStateJson(): Produces a JSON representation of the player's full state.
 *
 * - tileToJson(Tile tile, boolean isInHand): Converts a tile into a JSON format, optionally
 *   marking whether it is in-hand.
 *
 * - sendSuccessResponse(String message, String dataJsonString): Sends a success message with
 *   optional additional data to the client.
 *
 * - sendErrorResponse(String errorMessage): Sends an error message to notify the client of
 *   an issue or invalid action.
 *
 * - cleanup(): Releases allocated resources, closes the client socket, and performs cleanup
 *   operations when the client disconnects or communication ends.
 *
 * Superclasses:
 * - java.lang.Object
 * - java.lang.Runnable
 * - it.polimi.galaxy_trucker.controller.ClientNotifier
 */
public class ClientHandler implements Runnable, ClientNotifier {
    private final Socket clientSocket;
    private final GameController controller;
    private BufferedReader in;
    private PrintWriter out;
    private PlayerController playerController;
    private Gson gson = new Gson();

    public ClientHandler(Socket socket, GameController controller) {
        this.clientSocket = socket;
        this.controller = controller;
    }

    /**
     * Handles the execution of the main logic for managing client communication in a separate thread.
     * This method is responsible for processing incoming client requests and responding accordingly.
     * It sets up the environment for communication, including renaming the thread, initializing input and output streams,
     * and entering a loop to receive and handle client commands.
     *
     * The method processes incoming JSON commands, validates their structure, and executes corresponding actions
     * based on the commands provided. It manages various game-related tasks such as player registration ("join"),
     * retrieving game state, managing construction phase commands, and handling specific game operations.
     *
     * Commands are parsed and dispatched to appropriate handler methods. If a command is invalid, improperly structured,
     * or unexpected exceptions occur, the client is notified with an error response. The method also ensures thread-safety
     * when accessing shared resources through synchronization.
     *
     * In case of unexpected client disconnection or communication errors, the method handles exceptions gracefully,
     * logs necessary details, and performs cleanup operations to free resources.
     *
     * The following major steps are performed within this method:
     * - Renaming the thread for better traceability.
     * - Setting up input/output streams for client communication.
     * - Parsing incoming JSON requests to determine the command and its parameters.
     * - Validating the command and executing corresponding logic.
     * - Handling client disconnections, socket exceptions, and other I/O errors.
     * - Finalizing the communication by invoking cleanup operations to close the socket and release resources.
     *
     * Note: This method is invoked implicitly when the thread running this instance starts.
     *
     * @throws SocketException if a socket-related error occurs, typically indicating abrupt client disconnection.
     * @throws IOException if an I/O error occurs during client communication.
     * @throws JsonSyntaxException if the incoming JSON request syntax is invalid.
     * @throws IllegalStateException if the command JSON structure is corrupt or improperly formatted.
     * @throws IllegalArgumentException if specific game logic parameters are invalid.
     */
    @Override
    public void run() {
        String threadName = "ClientHandler-" + Thread.currentThread() + "-" + clientSocket.getInetAddress().getHostAddress()
            + ":" + clientSocket.getPort();
        Thread.currentThread().setName(threadName);
        System.out.println("[" + threadName + "] Handler started.");
        try {
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                System.out.println("[" + threadName + "] RAW INPUT: \"" + inputLine + "\"");
                if (inputLine.trim().isEmpty()) {
                    sendErrorResponse("Comando vuoto ricevuto. Inserisci un comando JSON valido.");
                    continue;
                }
                JsonObject jsonRequest;
                String command = null;
                try {
                    jsonRequest = JsonParser.parseString(inputLine).getAsJsonObject();
                    if (jsonRequest.has("command") && jsonRequest.get("command").isJsonPrimitive()) {
                        command = jsonRequest.get("command").getAsString();
                    } else {
                        sendErrorResponse("Attributo 'command' mancante o non valido nella richiesta JSON.");
                        continue;
                    }
                    System.out.println("[" + threadName + "] Parsed command: '" + command + "'");
                } catch (JsonSyntaxException jsonEx) {
                    sendErrorResponse("Formato JSON non valido: " + jsonEx.getMessage());
                    continue;
                } catch (IllegalStateException e) {
                    sendErrorResponse("Errore nel formato del comando JSON (non un oggetto valido): " + e.getMessage());
                    continue;
                } catch (Exception e) {
                    sendErrorResponse("Errore imprevisto nel parsing della richiesta JSON: " + e.getMessage());
                    e.printStackTrace();
                    continue;
                }
                try {
                    synchronized (controller) {
                        if (this.playerController == null && !command.equalsIgnoreCase("join")) {
                            sendErrorResponse("Giocatore non ancora registrato. Effettua prima il 'join'.");
                            continue;
                        }
                        ConstructionPhaseManager constructionManager = controller.getConstructionManager();
                        switch (command.toLowerCase()) {
                            case "join":
                                handleJoin(jsonRequest);
                                if (this.playerController != null) {
                                    this.playerController.setClientNotifier(this);
                                }
                                break;
                            case "getstate":
                                handleGetState();
                                break;
                            case "drawrandomtile":
                            case "placetile":
                            case "reservetile":
                            case "discardtile":
                            case "getdiscardedtiles":
                            case "takediscardedtile":
                            case "getreservedtiles":
                            case "placereservedtile":
                            case "finishconstruction":
                            case "peekeventpile":
                                if (constructionManager != null && controller.isConstructionPhaseActive()) {
                                    handleConstructionCommands(command.toLowerCase(), jsonRequest, constructionManager);
                                } else {
                                    sendErrorResponse("La fase di costruzione non è attiva o disponibile.");
                                }
                                break;
                            case "fliphourglass":
                                if (playerController != null && controller.isConstructionPhaseActive()) {
                                    controller.playerRequestsToFlipHourglass(this.playerController);
                                    sendSuccessResponse("Richiesta di capovolgere la clessidra inviata.", null);
                                } else {
                                }
                                break;
                            case "makechoice":
                                if (playerController != null
                                    && (controller.isConstructionPhaseActive() || controller.isFlightPhaseActive())) {
                                    handleMakeChoice(jsonRequest);
                                } else {
                                    sendErrorResponse("Non è il momento di fare una scelta o giocatore non valido.");
                                }
                                break;
                            default:
                                sendErrorResponse("Comando non riconosciuto: '" + command + "'");
                        }
                    }
                } catch (IllegalStateException | IllegalArgumentException ex) {
                    sendErrorResponse("Errore di gioco: " + ex.getMessage());
                    ex.printStackTrace();
                } catch (Exception e) {
                    System.err.println(
                        "[" + threadName + "] UNEXPECTED RUNTIME EXCEPTION during command '" + command + "': " + e.getMessage());
                    e.printStackTrace();
                    sendErrorResponse("Errore imprevisto del server: " + e.getMessage());
                }
            }
            System.out.println("[" + threadName + "] Client disconnected (readLine returned null).");
        } catch (SocketException se) {
            System.out.println(
                "[" + threadName + "] SocketException (Client likely disconnected abruptly: " + se.getMessage() + ")");
        } catch (IOException ioe) {
            if (!clientSocket.isClosed()) {
                System.err.println("[" + threadName + "] IOException in main run loop: " + ioe.getMessage());
            }
        } catch (Exception e) {
            System.err.println("[" + threadName + "] VERY UNEXPECTED error in run setup or loop: " + e.getMessage());
            e.printStackTrace();
        } finally {
            cleanup();
        }
    }

    /**
     * Handles construction phase commands sent by the client. Depending on the provided command,
     * this method delegates the handling of specific construction-related actions to appropriate helper methods.
     * It validates the player's initialization state and processes commands such as drawing tiles,
     * placing tiles, reserving tiles, managing discarded tiles, and finishing the construction phase.
     * If the command is not recognized, an error response is sent.
     *
     * @param command The construction command to process, e.g., "drawrandomtile", "placetile", "reservetile".
     * @param jsonRequest A JSON object containing additional details or parameters needed for certain commands.
     * @param manager The ConstructionPhaseManager responsible for overseeing the current construction phase.
     */
    private void handleConstructionCommands(String command, JsonObject jsonRequest, ConstructionPhaseManager manager) {
        if (this.playerController == null) {
            sendErrorResponse("Errore interno: giocatore non inizializzato per comandi di costruzione.");
            return;
        }
        switch (command) {
            case "drawrandomtile":
                handleDrawRandomTile(manager);
                break;
            case "placetile":
                handlePlaceTile(jsonRequest, manager);
                break;
            case "reservetile":
                handleReserveTile(manager);
                break;
            case "discardtile":
                handleDiscardTile(manager);
                break;
            case "getdiscardedtiles":
                handleGetDiscardedTiles(manager);
                break;
            case "takediscardedtile":
                handleTakeDiscardedTile(jsonRequest, manager);
                break;
            case "getreservedtiles":
                handleGetReservedTiles(manager);
                break;
            case "placereservedtile":
                handlePlaceReservedTile(jsonRequest, manager);
                break;
            case "finishconstruction":
                controller.playerFinishedConstruction(this.playerController);
                sendSuccessResponse("Richiesta di terminare la costruzione inviata.", getPlayerFullStateJson());
                break;
            case "peekeventpile":
                handlePeekEventPile(jsonRequest);
                break;
            default:
                sendErrorResponse("Comando di costruzione non riconosciuto internamente: " + command);
                break;
        }
    }

    /**
     * Handles the 'makeChoice' command from the client. This method processes a choice request
     * based on the provided JSON structure, validates the input, and executes the appropriate
     * logic depending on the choice type. Choices may include selecting a boolean value, an alien,
     * a planet, or a cargo item. Errors in the input data or unsupported choice types result in
     * error responses to the client.
     *
     * @param jsonRequest The JSON object containing the client's choice request. The required
     *                    fields vary depending on the choice type and may include:
     *                    - choiceContextId (String): The identifier of the choice context.
     *                    - choiceType (String): The type of choice being made (e.g., "BOOLEAN_CHOICE",
     *                      "ALIEN_SELECTION", "PLANET_SELECTION", "CARGO_SELECTION").
     *                    - responseBoolean (boolean): For "BOOLEAN_CHOICE", the boolean response.
     *                    - details (JsonObject): Additional details required for specific choice types.
     *                      Example details may include:
     *                        - alienColor (String): For "ALIEN_SELECTION", the color of the alien.
     *                        - planetId (int): For "PLANET_SELECTION", the ID of the selected planet.
     *                        - selectedCargo (JsonArray): For "CARGO_SELECTION", the list of cargo items.
     */
    private void handleMakeChoice(JsonObject jsonRequest) {
        if (playerController == null) {
            sendErrorResponse("Nessun giocatore associato a questo handler per 'makeChoice'.");
            return;
        }
        if (!jsonRequest.has("choiceContextId") || !jsonRequest.get("choiceContextId").isJsonPrimitive()
            || !jsonRequest.has("choiceType") || !jsonRequest.get("choiceType").isJsonPrimitive()) {
            sendErrorResponse("Comando 'makeChoice' richiede 'choiceContextId' e 'choiceType'.");
            return;
        }
        String choiceContextId = jsonRequest.get("choiceContextId").getAsString();
        String choiceType = jsonRequest.get("choiceType").getAsString().toUpperCase();
        System.out.println("[ClientHandler:" + playerController.getName() + "] Processing 'makeChoice': ContextID="
            + choiceContextId + ", Type=" + choiceType);
        try {
            switch (choiceType) {
                case "BOOLEAN_CHOICE":
                    if (!jsonRequest.has("responseBoolean") || !jsonRequest.get("responseBoolean").isJsonPrimitive()) {
                        sendErrorResponse("Dato 'responseBoolean' mancante o non valido per BOOLEAN_CHOICE.");
                        return;
                    }
                    boolean boolResponse = jsonRequest.get("responseBoolean").getAsBoolean();
                    playerController.resolveBooleanChoice(choiceContextId, boolResponse);
                    sendSuccessResponse("Scelta booleana registrata.", null);
                    break;
                case "ALIEN_SELECTION":
                    String alienColorName = null;
                    if (jsonRequest.has("details") && jsonRequest.getAsJsonObject("details").has("alienColor")) {
                        JsonElement alienColorElement = jsonRequest.getAsJsonObject("details").get("alienColor");
                        if (alienColorElement != null && !alienColorElement.isJsonNull() && alienColorElement.isJsonPrimitive()) {
                            alienColorName = alienColorElement.getAsString();
                        }
                    }
                    playerController.resolveAlienChoice(choiceContextId, alienColorName);
                    sendSuccessResponse("Scelta alieno registrata.", null);
                    break;
                case "PLANET_SELECTION":
                    if (!jsonRequest.has("details") || !jsonRequest.getAsJsonObject("details").has("planetId")
                        || !jsonRequest.getAsJsonObject("details").get("planetId").isJsonPrimitive()) {
                        sendErrorResponse("Dato 'details.planetId' mancante o non valido per PLANET_SELECTION.");
                        return;
                    }
                    int planetId = jsonRequest.getAsJsonObject("details").get("planetId").getAsInt();
                    playerController.resolvePlanetChoice(choiceContextId, planetId);
                    sendSuccessResponse("Scelta pianeta registrata.", null);
                    break;
                case "CARGO_SELECTION":
                    if (!jsonRequest.has("details") || !jsonRequest.getAsJsonObject("details").has("selectedCargo")
                        || !jsonRequest.getAsJsonObject("details").get("selectedCargo").isJsonArray()) {
                        sendErrorResponse("Dato 'details.selectedCargo' mancante o non valido per CARGO_SELECTION.");
                        return;
                    }
                    JsonArray cargoArray = jsonRequest.getAsJsonObject("details").getAsJsonArray("selectedCargo");
                    List<String> cargoNames = new ArrayList<>();
                    for (JsonElement el : cargoArray) {
                        if (el.isJsonPrimitive()) {
                            cargoNames.add(el.getAsString());
                        } else {
                            sendErrorResponse("Elemento non valido in 'selectedCargo' per CARGO_SELECTION.");
                            return;
                        }
                    }
                    playerController.resolveCargoChoice(choiceContextId, cargoNames);
                    sendSuccessResponse("Scelta cargo registrata.", null);
                    break;
                default:
                    sendErrorResponse("Tipo di scelta '" + choiceType + "' non riconosciuto o non gestito.");
            }
        } catch (JsonSyntaxException | IllegalStateException | ClassCastException e) {
            sendErrorResponse("Errore nel formato dei dati per la scelta '" + choiceType + "': " + e.getMessage());
            System.err.println("Exception in handleMakeChoice (data parsing) for " + choiceType + ": " + e.getMessage());
        } catch (Exception e) {
            sendErrorResponse("Errore durante l'elaborazione della scelta '" + choiceType + "': " + e.getMessage());
            System.err.println("Exception in handleMakeChoice for " + choiceType + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Sends a JSON-formatted request to the connected client. This method serializes the given JSON
     * object into a string, writes it to the output stream, and logs the operation. If the output
     * stream is unavailable or the socket is closed, an error message is logged.
     *
     * @param requestJson the JSON object representing the request to be sent to the client
     */
    private void sendRequestToClient(JsonObject requestJson) {
        if (out != null && !clientSocket.isClosed()) {
            String message = gson.toJson(requestJson);
            out.println(message);
            System.out.println("[ClientHandler:" + (playerController != null ? playerController.getName() : "N/A")
                + "] Sent to client: " + message);
        } else {
            System.err.println("[ClientHandler:" + (playerController != null ? playerController.getName() : "N/A")
                + "] Impossibile inviare richiesta al client: output stream non disponibile o socket chiuso.");
        }
    }

    /**
     * Sends a request to a player to make a boolean choice during the game. This method constructs a JSON
     * message with the specified parameters and delivers it to the respective player's client.
     *
     * @param playerId the unique identifier of the player receiving the choice request
     * @param choiceContextId a string identifying the context of the choice, used to correlate responses
     * @param prompt the message or instructions to be displayed to the player explaining the choice
     * @param targetDetails additional information or context related to the target of the choice
     */
    @Override
    public void requestBooleanChoice(String playerId, String choiceContextId, String prompt, String targetDetails) {
        JsonObject request = new JsonObject();
        request.addProperty("status", "info");
        request.addProperty("type", "CHOICE_REQUEST");
        request.addProperty("choiceContextId", choiceContextId);
        request.addProperty("promptMessage", prompt);
        request.addProperty("choiceFormat", "BOOLEAN_CHOICE");
        JsonObject details = new JsonObject();
        details.addProperty("target", targetDetails);
        request.add("options", details);
        sendRequestToClient(request);
    }

    /**
     * Sends a request to a player to make a choice involving selecting an alien color during the game.
     * This method constructs a JSON message with the specified parameters and delivers it to the
     * respective player's client for interaction.
     *
     * @param playerId the unique identifier of the player receiving the alien choice request
     * @param choiceContextId a string identifying the context of the choice, used to correlate responses
     * @param prompt the message or instructions to be displayed to the player explaining the choice
     * @param availableAlienColors a list of alien colors available for selection by the player
     * @param targetCabinDetailsJson a JSON-formatted string providing additional context or target
     *                               details related to the cabin for the choice
     */
    @Override
    public void requestAlienChoice(String playerId, String choiceContextId, String prompt,
                                   List<String> availableAlienColors, String targetCabinDetailsJson) {
        JsonObject request = new JsonObject();
        request.addProperty("status", "info");
        request.addProperty("type", "CHOICE_REQUEST");
        request.addProperty("choiceContextId", choiceContextId);
        request.addProperty("promptMessage", prompt);
        request.addProperty("choiceFormat", "ALIEN_SELECTION");
        JsonObject options = new JsonObject();
        JsonArray colorsArray = new JsonArray();
        if (availableAlienColors != null) {
            for (String color : availableAlienColors) {
                colorsArray.add(color);
            }
        }
        options.add("availableColors", colorsArray);
        if (targetCabinDetailsJson != null) {
            try {
                options.add("targetCabin", JsonParser.parseString(targetCabinDetailsJson));
            } catch (JsonSyntaxException e) {
                options.addProperty("targetCabinInfo", targetCabinDetailsJson);
            }
        }
        request.add("options", options);
        sendRequestToClient(request);
    }

    /**
     * Sends a request to a player to make a choice involving selecting a planet during the game.
     * This method constructs a JSON message with the provided parameters and delivers it
     * to the respective player's client for interaction.
     *
     * @param playerId the unique identifier of the player receiving the planet choice request
     * @param choiceContextId a string identifying the context of the choice, used to correlate responses
     * @param prompt the message or instructions to be displayed to the player explaining the choice
     * @param planetOptions a map where keys are planet IDs and values are lists of available cargo
     *                      options for each planet
     */
    @Override
    public void requestPlanetChoice(String playerId, String choiceContextId, String prompt,
                                    Map<Integer, List<CargoValue>> planetOptions) {
        JsonObject request = new JsonObject();
        request.addProperty("status", "info");
        request.addProperty("type", "CHOICE_REQUEST");
        request.addProperty("choiceContextId", choiceContextId);
        request.addProperty("promptMessage", prompt);
        request.addProperty("choiceFormat", "PLANET_SELECTION");
        JsonObject optionsJson = new JsonObject();
        if (planetOptions != null) {
            for (Map.Entry<Integer, List<CargoValue>> entry : planetOptions.entrySet()) {
                JsonArray cargoArray = new JsonArray();
                for (CargoValue cv : entry.getValue()) {
                    cargoArray.add(cv.name());
                }
                optionsJson.add(String.valueOf(entry.getKey()), cargoArray);
            }
        }
        request.add("options", optionsJson);
        sendRequestToClient(request);
    }

    /**
     * Sends a request to a player to make a choice involving the selection of cargo items during the game.
     * This method constructs a JSON message with the specified parameters and delivers it to the
     * respective player's client for interaction.
     *
     * @param playerId the unique identifier of the player receiving the cargo choice request
     * @param choiceContextId a string identifying the context of the choice, used to correlate responses
     * @param prompt the message or instructions to be displayed to the player explaining the choice
     * @param availableCargo a list of available cargo items that the player can select from
     * @param maxCanLoad the maximum number of cargo items the player is allowed to select
     */
    @Override
    public void requestCargoChoice(String playerId, String choiceContextId, String prompt,
                                   List<CargoValue> availableCargo, int maxCanLoad) {
        JsonObject request = new JsonObject();
        request.addProperty("status", "info");
        request.addProperty("type", "CHOICE_REQUEST");
        request.addProperty("choiceContextId", choiceContextId);
        request.addProperty("promptMessage", prompt);
        request.addProperty("choiceFormat", "CARGO_SELECTION");
        JsonObject options = new JsonObject();
        JsonArray cargoArray = new JsonArray();
        if (availableCargo != null) {
            for (CargoValue cv : availableCargo)
                cargoArray.add(cv.name());
        }
        options.add("availableCargo", cargoArray);
        options.addProperty("maxToLoad", maxCanLoad);
        request.add("options", options);
        sendRequestToClient(request);
    }

    /**
     * Handles the logic for a player attempting to join a game session.
     * Validates the player information and game parameters provided in the incoming JSON request.
     * If the player is the first to join, this method also sets the initial game configurations such as mode and maximum number of players.
     *
     * @param jsonRequest the JSON object containing the player's join request data. The data includes:
     *        - "name" (String, required): The player's nickname.
     *        - "color" (String, required): The desired player color, must match an enum value in PlayerColor.
     *        - "mode" (String, optional): The game mode preference, required for the first player, must match an enum value in GameMode.
     *        - "maxPlayers" (int, optional): The maximum number of players for the game, required for the first player. Must be between 1 and 4.
     *        - "initialCredits" (int, optional): The initial credits assigned to the player.
     */
    private void handleJoin(JsonObject jsonRequest) {
        String name = jsonRequest.has("name") ? jsonRequest.get("name").getAsString() : null;
        PlayerColor color = null;
        GameMode modePreference = null;
        int maxPlayersPreference = 0;
        int initialCredits = 0;
        boolean isFirstPlayer;
        if (this.playerController != null) {
            sendErrorResponse("Giocatore già registrato per questa connessione.");
            return;
        }
        if (name == null || name.trim().isEmpty()) {
            sendErrorResponse("Nickname mancante o vuoto.");
            return;
        }
        synchronized (controller) {
            isFirstPlayer = controller.getPlayers().isEmpty();
        }
        try {
            if (jsonRequest.has("color")) {
                color = PlayerColor.valueOf(jsonRequest.get("color").getAsString().toUpperCase());
            } else {
                sendErrorResponse("Colore giocatore mancante.");
                return;
            }
            if (isFirstPlayer) {
                if (jsonRequest.has("mode")) {
                    modePreference = GameMode.valueOf(jsonRequest.get("mode").getAsString().toUpperCase());
                } else {
                    sendErrorResponse("Modalità di gioco mancante (richiesta per il primo giocatore).");
                    return;
                }
                if (jsonRequest.has("maxPlayers")) {
                    maxPlayersPreference = jsonRequest.get("maxPlayers").getAsInt();
                    if (maxPlayersPreference < 1 || maxPlayersPreference > 4) {
                        sendErrorResponse("Numero massimo di giocatori non valido (1-4).");
                        return;
                    }
                } else {
                    sendErrorResponse("Numero massimo di giocatori mancante (richiesto per il primo giocatore).");
                    return;
                }
            }
            if (jsonRequest.has("initialCredits") && jsonRequest.get("initialCredits").isJsonPrimitive()) {
                initialCredits = jsonRequest.get("initialCredits").getAsInt();
            }
        } catch (IllegalArgumentException e) {
            sendErrorResponse("Valore non valido per colore, modalità, maxPlayers o crediti: " + e.getMessage());
            return;
        } catch (Exception e) {
            sendErrorResponse("Errore nel parsing dei dati di join: " + e.getMessage());
            return;
        }
        PlayerController newPlayerCandidate = new PlayerController(name);
        boolean broadcasterRegisteredThisHandler = false;
        try {
            ServerBroadcaster.register(out);
            broadcasterRegisteredThisHandler = true;
            synchronized (controller) {
                if (isFirstPlayer && modePreference != null && maxPlayersPreference > 0) {
                    if (controller.isGameModeSet() && controller.getGameMode() != modePreference) {
                        ServerBroadcaster.unregister(out);
                        sendErrorResponse("Conflitto: i parametri di gioco sono già stati impostati diversamente.");
                        return;
                    }
                    if (!controller.isGameModeSet()) {
                        controller.setInitialGameParameters(modePreference, maxPlayersPreference, name);
                    }
                }
                controller.addPlayer(newPlayerCandidate, color, initialCredits);
            }
            this.playerController = newPlayerCandidate;
            this.playerController.setClientNotifier(this);
            sendSuccessResponse("Join completato. In attesa di altri giocatori o avvio partita...", getPlayerFullStateJson());
        } catch (IllegalStateException | IllegalArgumentException e) {
            if (broadcasterRegisteredThisHandler) {
                ServerBroadcaster.unregister(out);
            }
            sendErrorResponse("Errore durante il join: " + e.getMessage());
            this.playerController = null;
        } catch (Exception e) {
            if (broadcasterRegisteredThisHandler) {
                ServerBroadcaster.unregister(out);
            }
            sendErrorResponse("Errore imprevisto durante il join: " + e.getMessage());
            this.playerController = null;
            System.err.println("[" + Thread.currentThread().getName() + "] Exception during join: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleGetState() {
        if (playerController != null) {
            sendSuccessResponse("Stato attuale del gioco.", getPlayerFullStateJson());
        } else {
            sendErrorResponse("Giocatore non registrato (getState).");
        }
    }

    private void handleDrawRandomTile(ConstructionPhaseManager manager) {
        try {
            Tile drawnTile = manager.drawRandomTile(this.playerController);
            if (drawnTile != null) {
                JsonObject drawnTileJson = tileToJson(drawnTile, true);
                sendSuccessResponse("Tessera pescata.", drawnTileJson != null ? gson.toJson(drawnTileJson) : null);
            } else {
                sendSuccessResponse("Nessuna tessera pescata (mazzo comune vuoto).", null);
            }
        } catch (IllegalStateException e) {
            sendErrorResponse(e.getMessage());
        }
    }

    /**
     * Handles the logic for placing a tile on the game board. Validates the input data,
     * executes the placement using the provided manager, and sends appropriate responses
     * based on the operation's success or failure.
     *
     * @param jsonRequest the JSON object containing the placement data. It must include:
     *                    - "x": the x-coordinate of the placement (integer value).
     *                    - "y": the y-coordinate of the placement (integer value).
     *                    - "orientation": the direction/orientation of the tile as a string.
     * @param manager the ConstructionPhaseManager responsible for managing the tile placement
     *                logic and game state updates.
     */
    private void handlePlaceTile(JsonObject jsonRequest, ConstructionPhaseManager manager) {
        try {
            if (!jsonRequest.has("x") || !jsonRequest.get("x").isJsonPrimitive() || !jsonRequest.has("y")
                || !jsonRequest.get("y").isJsonPrimitive() || !jsonRequest.has("orientation")
                || !jsonRequest.get("orientation").isJsonPrimitive()) {
                sendErrorResponse("Dati mancanti o non validi per piazzare (x, y, orientation).");
                return;
            }
            int x = jsonRequest.get("x").getAsInt();
            int y = jsonRequest.get("y").getAsInt();
            Orientation orientation = Orientation.valueOf(jsonRequest.get("orientation").getAsString().toUpperCase());
            boolean success = manager.placeTile(this.playerController, new Coordinate(x, y), orientation);
            if (success) {
                sendSuccessResponse("Tessera piazzata.", getPlayerFullStateJson());
            } else {
                sendErrorResponse("Piazzamento fallito (posizione/connessioni non valide o nessuna tessera in mano).");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            sendErrorResponse(e.getMessage());
        } catch (Exception e) {
            sendErrorResponse("Errore imprevisto durante il piazzamento: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleReserveTile(ConstructionPhaseManager manager) {
        try {
            boolean success = manager.reserveCurrentTile(this.playerController);
            if (success) {
                sendSuccessResponse("Tessera prenotata.", getPlayerFullStateJson());
            } else {
                sendErrorResponse("Impossibile prenotare (limite prenotazioni raggiunto).");
            }
        } catch (IllegalStateException e) {
            sendErrorResponse(e.getMessage());
        }
    }

    private void handleDiscardTile(ConstructionPhaseManager manager) {
        try {
            if (!manager.hasTileInHand(this.playerController)) {
                sendErrorResponse("Nessuna tessera in mano da scartare.");
                return;
            }
            manager.discardCurrentTileToFaceUpPile(this.playerController);
            sendSuccessResponse("Tessera scartata nel mucchio comune.", getPlayerFullStateJson());
        } catch (IllegalStateException e) {
            sendErrorResponse(e.getMessage());
        }
    }

    private void handleGetDiscardedTiles(ConstructionPhaseManager manager) {
        List<Tile> discarded = manager.getDiscardedFaceUpTiles();
        JsonArray tilesJsonArray = new JsonArray();
        for (Tile tile : discarded) {
            tilesJsonArray.add(tileToJson(tile, false));
        }
        JsonObject data = new JsonObject();
        data.add("discardedTiles", tilesJsonArray);
        sendSuccessResponse("Lista tessere scartate pubblicamente.", gson.toJson(data));
    }

    private void handleTakeDiscardedTile(JsonObject jsonRequest, ConstructionPhaseManager manager) {
        try {
            if (!jsonRequest.has("tileImage") || !jsonRequest.get("tileImage").isJsonPrimitive()) {
                sendErrorResponse("Identificativo tessera ('tileImage') mancante o non valido per takeDiscardedTile.");
                return;
            }
            String tileImageToTake = jsonRequest.get("tileImage").getAsString();
            Tile foundTile = manager.getDiscardedFaceUpTiles().stream().filter(t -> t.getImage().equals(tileImageToTake))
                .findFirst().orElse(null);
            if (foundTile == null) {
                sendErrorResponse("Tessera specificata ('" + tileImageToTake + "') non trovata tra gli scarti.");
                return;
            }
            Tile takenTile = manager.takeDiscardedTile(this.playerController, foundTile);
            if (takenTile != null) {
                JsonObject takenTileJson = tileToJson(takenTile, true);
                sendSuccessResponse("Tessera presa dagli scarti e messa in mano.",
                    takenTileJson != null ? gson.toJson(takenTileJson) : null);
            } else {
                sendErrorResponse(
                    "Impossibile prendere la tessera scartata (es. non trovata dopo controllo iniziale o errore imprevisto).");
            }
        } catch (IllegalStateException e) {
            sendErrorResponse(e.getMessage());
        }
    }

    private void handleGetReservedTiles(ConstructionPhaseManager manager) {
        if (this.playerController == null) {
            sendErrorResponse("Giocatore non valido per getReservedTiles.");
            return;
        }
        List<Tile> reserved = manager.getReservedTiles(this.playerController);
        JsonArray tilesJsonArray = new JsonArray();
        for (Tile tile : reserved) {
            tilesJsonArray.add(tileToJson(tile, false));
        }
        JsonObject data = new JsonObject();
        data.add("reservedTiles", tilesJsonArray);
        sendSuccessResponse("Lista delle tue tessere prenotate.", gson.toJson(data));
    }

    private void handlePlaceReservedTile(JsonObject jsonRequest, ConstructionPhaseManager manager) {
        try {
            if (!jsonRequest.has("tileImage") || !jsonRequest.get("tileImage").isJsonPrimitive() || !jsonRequest.has("x")
                || !jsonRequest.get("x").isJsonPrimitive() || !jsonRequest.has("y") || !jsonRequest.get("y").isJsonPrimitive()
                || !jsonRequest.has("orientation") || !jsonRequest.get("orientation").isJsonPrimitive()) {
                sendErrorResponse("Dati mancanti o non validi (tileImage, x, y, orientation).");
                return;
            }
            String tileImageToPlace = jsonRequest.get("tileImage").getAsString();
            int x = jsonRequest.get("x").getAsInt();
            int y = jsonRequest.get("y").getAsInt();
            Orientation orientation = Orientation.valueOf(jsonRequest.get("orientation").getAsString().toUpperCase());
            Tile foundTile = manager.getReservedTiles(this.playerController).stream()
                .filter(t -> t.getImage().equals(tileImageToPlace)).findFirst().orElse(null);
            if (foundTile == null) {
                sendErrorResponse("Tessera prenotata ('" + tileImageToPlace + "') non trovata.");
                return;
            }
            boolean success = manager.placeReservedTile(this.playerController, foundTile, new Coordinate(x, y), orientation);
            if (success) {
                sendSuccessResponse("Tessera prenotata piazzata.", getPlayerFullStateJson());
            } else {
                sendErrorResponse("Piazzamento tessera prenotata fallito (regole di piazzamento non rispettate).");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            sendErrorResponse(e.getMessage());
        } catch (Exception e) {
            sendErrorResponse("Errore imprevisto durante il piazzamento della tessera prenotata: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handlePeekEventPile(JsonObject jsonRequest) {
        if (!jsonRequest.has("pileIndex") || !jsonRequest.get("pileIndex").isJsonPrimitive()) {
            sendErrorResponse("Specificare 'pileIndex' (0, 1, o 2) come numero.");
            return;
        }
        try {
            int pileIndex = jsonRequest.get("pileIndex").getAsInt();
            List<Event> pileContents = controller.playerRequestsToPeekPile(this.playerController, pileIndex);
            JsonArray eventsArray = new JsonArray();
            for (Event event : pileContents) {
                JsonObject eventJson = new JsonObject();
                eventJson.addProperty("eventType", event.getClass().getSimpleName());
                eventJson.addProperty("nameImage", event.getNameImage());
                eventsArray.add(eventJson);
            }
            JsonObject data = new JsonObject();
            data.add("peekedPileContents", eventsArray);
            data.addProperty("pileIndex", pileIndex);
            sendSuccessResponse("Contenuto pila sbirciata.", gson.toJson(data));
        } catch (NumberFormatException e) {
            sendErrorResponse("'pileIndex' deve essere un numero.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            sendErrorResponse(e.getMessage());
        }
    }

    private String getPlayerFullStateJson() {
        if (playerController == null)
            return "{}";
        return gson.toJson(playerController.toNetworkStateWithShip());
    }

    private JsonObject tileToJson(Tile tile, boolean isInHand) {
        if (tile == null)
            return null;
        JsonObject obj = new JsonObject();
        obj.addProperty("type", tile.getType().toString());
        obj.addProperty("image", tile.getImage());
        obj.addProperty("orientation", tile.getOrientation().toString());
        JsonObject connectors = new JsonObject();
        connectors.addProperty("top", tile.getTopConnector().toString());
        connectors.addProperty("right", tile.getRightConnector().toString());
        connectors.addProperty("bottom", tile.getBottomConnector().toString());
        connectors.addProperty("left", tile.getLeftConnector().toString());
        obj.add("connectors", connectors);
        return obj;
    }

    private void sendSuccessResponse(String message, String dataJsonString) {
        JsonObject response = new JsonObject();
        response.addProperty("status", "ok");
        response.addProperty("message", message);
        if (dataJsonString != null && !dataJsonString.isEmpty() && !dataJsonString.equals("{}")) {
            try {
                response.add("data", JsonParser.parseString(dataJsonString));
            } catch (JsonSyntaxException e) {
                response.addProperty("data_string", dataJsonString);
                System.err.println("[" + Thread.currentThread().getName()
                    + "] Warning: dataJsonString was not valid JSON for success response. Sent as string. Data: "
                    + dataJsonString);
            }
        }
        if (out != null && !clientSocket.isClosed()) {
            out.println(response.toString());
            System.out.println("[" + Thread.currentThread().getName() + "] Sent OK: " + message);
        }
    }

    private void sendErrorResponse(String errorMessage) {
        JsonObject response = new JsonObject();
        response.addProperty("status", "error");
        response.addProperty("message", errorMessage);
        if (out != null && !clientSocket.isClosed()) {
            out.println(response.toString());
        }
        System.out.println("[" + Thread.currentThread().getName() + "] Sent ERROR: " + errorMessage);
    }

    /**
     * Performs cleanup operations for a client connection.
     *
     * This method ensures that all resources related to the client connection
     * are properly released and closed. It handles the following:
     * 1. Logs the start of the cleanup process and identifies the client based
     *    on the playerController name or the client's remote socket address.
     * 2. Notifies the controller of a player disconnection if the playerController
     *    is set, and cleans up the reference to the playerController.
     * 3. Unregisters the output stream (out) from the ServerBroadcaster if it
     *    exists.
     * 4. Safely closes any input and output streams associated with the client
     *    connection, handling any exceptions that may occur during the process.
     * 5. Closes the client socket if it is not already closed and handles any
     *    exceptions that may arise while closing the socket.
     * 6. Logs the successful completion of the cleanup process.
     *
     * This method is essential for releasing system resources and maintaining
     * the stability of the server by properly managing client disconnections.
     */
    private void cleanup() {
        String threadName = Thread.currentThread().getName();
        System.out.println("[" + threadName + "] Cleaning up for "
            + (playerController != null ? playerController.getName() : clientSocket.getRemoteSocketAddress()));
        if (this.playerController != null) {
            controller.playerDisconnected(this.playerController);
            this.playerController = null;
        }
        if (out != null) {
            ServerBroadcaster.unregister(out);
        }
        try {
            if (in != null)
                in.close();
        } catch (IOException e) {
            System.err.println("[" + threadName + "] Error closing BufferedReader: " + e.getMessage());
        }
        if (out != null) {
            out.close();
        }
        try {
            if (clientSocket != null && !clientSocket.isClosed())
                clientSocket.close();
        } catch (IOException e) {
            System.err.println("[" + threadName + "] Error closing client socket: " + e.getMessage());
        }
        System.out.println("[" + threadName + "] Cleanup complete.");
    }
}