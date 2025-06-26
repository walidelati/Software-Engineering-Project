package it.polimi.galaxy_trucker.view;

import com.google.gson.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketException;
import java.util.Scanner;

/**
 * The GameTui class provides a text-based user interface for interacting with the Galaxy Trucker game client.
 * It contains methods for displaying game information, handling user input, and rendering game states in a
 * terminal-based environment using ANSI escape codes for styling.
 *
 * Fields:
 * - ANSI_RESET: ANSI escape code to reset text formatting.
 * - ANSI_RED: ANSI escape code for red text.
 * - ANSI_GREEN: ANSI escape code for green text.
 * - ANSI_YELLOW: ANSI escape code for yellow text.
 * - ANSI_BLUE: ANSI escape code for blue text.
 * - ANSI_CYAN: ANSI escape code for cyan text.
 * - ANSI_WHITE: ANSI escape code for white text.
 * - ANSI_BOLD: ANSI escape code for bold text.
 * - running: A boolean flag indicating whether the TUI is currently active.
 * - clientIdentifier: A unique identifier for the client in the game.
 * - localPlayerState: Stores state information about the local player in the game.
 *
 * Methods:
 *
 * - printTileDetails(JsonObject tileJson):
 *     Private static method to display detailed information about a game tile in a formatted text representation.
 *
 * - displayWelcomeMessage():
 *     Private static method to display a welcome message with instructions and example commands for the user
 *     when they open the game client.
 *
 * - displayShipState():
 *     Private static method to display the current state of the ship for the local player, if available.
 *
 * - main(String[] args):
 *     Public static method serving as the entry point for the application. It initializes and manages the TUI
 *     experience for the Galaxy Trucker game. This method handles program flow and user interaction.
 *
 * Superclass:
 * - Inherits directly from java.lang.Object.
 */
public class GameTui {
    public static final String ANSI_RESET = "\u001B[0m";
    public static final String ANSI_RED = "\u001B[31m";
    public static final String ANSI_GREEN = "\u001B[32m";
    public static final String ANSI_YELLOW = "\u001B[33m";
    public static final String ANSI_BLUE = "\u001B[34m";
    public static final String ANSI_CYAN = "\u001B[36m";
    public static final String ANSI_WHITE = "\u001B[37m";
    public static final String ANSI_BOLD = "\u001B[1m";
    private static volatile boolean running = true;
    private static String clientIdentifier = "Client";
    private static JsonObject localPlayerState = null;

    /**
     * Prints detailed information about a tile based on the provided JSON object. The details include
     * the type, image, orientation, and connectors (top, right, bottom, left) of the tile.
     *
     * @param tileJson the JSON object representing the tile. It is expected to contain fields such as
     *                 "type", "image", "orientation", and "connectors". If the object is null or does
     *                 not contain these fields, default values will be displayed.
     */
    private static void printTileDetails(JsonObject tileJson) {
        if (tileJson == null || tileJson.isJsonNull()) {
            System.out
                .println(ANSI_BLUE + "║   " + ANSI_YELLOW + " (Nessun dettaglio tessera disponibile)" + ANSI_RESET);
            return;
        }
        String type = tileJson.has("type") ? tileJson.get("type").getAsString() : "N/D";
        String image = tileJson.has("image") ? tileJson.get("image").getAsString() : "N/D";
        String orientation = tileJson.has("orientation") ? tileJson.get("orientation").getAsString() : "N/D";
        String connectorsStr = "N/D";
        if (tileJson.has("connectors") && tileJson.get("connectors").isJsonObject()) {
            JsonObject conns = tileJson.getAsJsonObject("connectors");
            connectorsStr = String
                .format("T:%-1s R:%-1s B:%-1s L:%-1s",
                    conns.has("top")
                        ? conns.get("top").getAsString().substring(0,
                        Math.min(1, conns.get("top").getAsString().length()))
                        : "?",
                    conns.has("right") ? conns.get("right").getAsString().substring(0,
                        Math.min(1, conns.get("right").getAsString().length())) : "?",
                    conns.has("bottom")
                        ? conns.get("bottom").getAsString().substring(0,
                        Math.min(1, conns.get("bottom").getAsString().length()))
                        : "?",
                    conns.has("left") ? conns.get("left").getAsString().substring(0,
                        Math.min(1, conns.get("left").getAsString().length())) : "?")
                .replace("U", "U").replace("N", " ").replace("S", "S").replace("D", "D");
        }
        System.out.println(
            ANSI_BLUE + "║   " + ANSI_GREEN + String.format("Tessera: %-12s (Img: %-6s), Orient: %-5s, Conn: [%s]",
                type, image, orientation, connectorsStr) + ANSI_RESET);
    }

    private static void displayWelcomeMessage() {
        System.out.println(ANSI_BOLD + ANSI_BLUE
            + "********************************************************************" + ANSI_RESET);
        System.out
            .println(ANSI_BOLD + ANSI_BLUE + "* BENVENUTO AL CLIENT GALAXY TRUCKER TUI             *" + ANSI_RESET);
        System.out.println(ANSI_BOLD + ANSI_BLUE
            + "********************************************************************" + ANSI_RESET);
        System.out.println(ANSI_YELLOW + "Comandi speciali:" + ANSI_RESET);
        System.out.println(ANSI_CYAN + "  'exit' " + ANSI_RESET + "- per uscire dal client.");
        System.out.println(ANSI_CYAN + "  'ship' " + ANSI_RESET
            + "- per visualizzare lo stato attuale della tua nave (se disponibile).");
        System.out.println(ANSI_YELLOW + "Puoi inviare comandi JSON al server." + ANSI_RESET);
        System.out.println(ANSI_GREEN + "Esempio di comando JOIN:" + ANSI_RESET);
        System.out.println(ANSI_WHITE
            + "  {\"command\": \"join\", \"name\": \"P1\", \"color\": \"BLUE\", \"mode\": \"LEVEL_2\", \"maxPlayers\": 2}"
            + ANSI_RESET);
        System.out.println(
            ANSI_BLUE + "--------------------------------------------------------------------" + ANSI_RESET);
    }

    /**
     * Displays the current state of the ship, including basic information about the player's ship,
     * its crew, cargo, reserved tiles, tile in hand, and the ship's layout in a grid format.
     * The output is formatted with ANSI color codes for improved readability in the terminal.
     *
     * The method relies on the `localPlayerState` JSON object to retrieve information. If no
     * local data is available, it informs the user that no ship data is accessible. Detailed
     * information is shown for reserved tiles, layouts, and tiles in hand if available.
     *
     * The displayed ship layout is represented as a grid, with specific markings denoting
     * different components such as cabins, engines, cannons, shields, and their orientations.
     * Legends explain the shorthand used in the layout display.
     *
     * If data for specific aspects (e.g., reserved tiles, ship layout) is missing or invalid,
     * the method indicates this in the output using placeholders or messages.
     *
     * This method outputs directly to the terminal and uses the method `printTileDetails` to
     * display detailed information about individual tiles when applicable.
     */
    private static void displayShipState() {
        System.out.println(ANSI_BLUE + "\n╔═══════════════════════ STATO NAVE (" + clientIdentifier
            + ") ═══════════════════════╗" + ANSI_RESET);
        if (localPlayerState == null) {
            System.out.println(
                ANSI_BLUE + "║ " + ANSI_YELLOW + "Nessun dato sulla nave disponibile localmente." + ANSI_RESET);
        } else {
            System.out.println(ANSI_BLUE + "║ " + ANSI_GREEN + "Nome: " + localPlayerState.get("name").getAsString()
                + " | Colore: "
                + (localPlayerState.has("color") ? localPlayerState.get("color").getAsString() : "N/D")
                + " | Crediti: " + localPlayerState.get("credits").getAsInt() + ANSI_RESET);
            System.out.println(ANSI_BLUE + "║ " + ANSI_GREEN + "Posizione Volo: "
                + localPlayerState.get("flightPosition").getAsInt() + " | Crew: "
                + localPlayerState.get("crewCount").getAsInt() + " (H:"
                + localPlayerState.get("humanCrew").getAsInt() + " A:"
                + localPlayerState.get("alienCrew").getAsInt() + ")" + " | Cargo: "
                + localPlayerState.get("cargoCount").getAsInt() + ANSI_RESET);
            System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "In Mano: " + ANSI_RESET);
            if (localPlayerState.has("tileInHandDetailed")
                && !localPlayerState.get("tileInHandDetailed").isJsonNull()) {
                printTileDetails(localPlayerState.getAsJsonObject("tileInHandDetailed"));
            } else {
                System.out.println(ANSI_BLUE + "║   " + ANSI_YELLOW + "Nessuna" + ANSI_RESET);
            }
            System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Riservate ("
                + localPlayerState.get("reservedTilesCount").getAsInt() + "): " + ANSI_RESET);
            if (localPlayerState.has("reservedTilesDetailed")
                && localPlayerState.get("reservedTilesDetailed").isJsonArray()) {
                JsonArray reservedArray = localPlayerState.getAsJsonArray("reservedTilesDetailed");
                if (reservedArray.isEmpty()) {
                    System.out.println(ANSI_BLUE + "║   " + ANSI_YELLOW + "Nessuna" + ANSI_RESET);
                } else {
                    reservedArray.forEach(t -> printTileDetails(t.getAsJsonObject()));
                }
            } else {
                System.out.println(ANSI_BLUE + "║   " + ANSI_YELLOW + "Nessuna" + ANSI_RESET);
            }
            if (localPlayerState.has("shipLayoutDetailed")) {
                System.out.println(ANSI_BLUE + "║--- Layout Nave ---" + ANSI_RESET);
                JsonElement layoutElement = localPlayerState.get("shipLayoutDetailed");
                if (layoutElement.isJsonArray()) {
                    final int GRID_WIDTH = 7;
                    final int GRID_HEIGHT = 5;
                    String[][] shipGrid = new String[GRID_HEIGHT][GRID_WIDTH];
                    for (int r = 0; r < GRID_HEIGHT; r++) {
                        for (int c = 0; c < GRID_WIDTH; c++) {
                            shipGrid[r][c] = " . ";
                        }
                    }
                    layoutElement.getAsJsonArray().forEach(tileElement -> {
                        JsonObject tile = tileElement.getAsJsonObject();
                        int x = tile.get("x").getAsInt();
                        int y = tile.get("y").getAsInt();
                        String typeInitial = tile.get("type").getAsString().substring(0,
                            Math.min(tile.get("type").getAsString().length(), 1));
                        String orientationChar = tile.get("orientation").getAsString().substring(0, 1);
                        if (x >= 0 && x < GRID_WIDTH && y >= 0 && y < GRID_HEIGHT) {
                            shipGrid[y][x] = ANSI_WHITE + typeInitial + orientationChar + " " + ANSI_RESET;
                            if (tile.get("type").getAsString().equals("STARTERCABIN")) {
                                shipGrid[y][x] = ANSI_BOLD + ANSI_YELLOW + typeInitial + orientationChar + "*"
                                    + ANSI_RESET;
                            }
                        }
                    });
                    for (int r = 0; r < GRID_HEIGHT; r++) {
                        System.out.print(ANSI_BLUE + "║ " + ANSI_RESET);
                        for (int c = 0; c < GRID_WIDTH; c++) {
                            System.out.print(shipGrid[r][c]);
                        }
                        System.out.println();
                    }
                    System.out.println(ANSI_BLUE
                        + "║ (Legenda: S=Starter, C=Cabin, E=Engine, N=Cannon(cN), H=CargoHold, L=Link, B=Battery, D=Shield, A=AlienCabin; U/D/L/R=Orient.)"
                        + ANSI_RESET);
                } else {
                    System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Dati layout nave non validi." + ANSI_RESET);
                }
            }
        }
        System.out.println(ANSI_BLUE + "╚════════════════════════════════════════════════════════════╝" + ANSI_RESET);
    }

    /**
     * The main method serves as the entry point for the client-side application. It establishes
     * a connection to the server, starts a listener thread to handle server responses, and processes
     * input commands from the user. Commands can include JSON messages sent to the server, or
     * special built-in commands such as 'exit' to terminate the client and 'ship' to display the
     * current ship state.
     *
     * @param args command-line arguments passed to the program. These are currently unused
     *             in this implementation.
     */
    public static void main(String[] args) {
        final String host = "localhost";
        final int port = 12345;
        displayWelcomeMessage();
        System.out.print(ANSI_CYAN + "Inserisci un identificatore per questo client (es. P1): " + ANSI_RESET);
        try (Scanner consoleScanner = new Scanner(System.in)) {
            String tempId = consoleScanner.nextLine().trim();
            if (!tempId.isEmpty()) {
                GameTui.clientIdentifier = tempId;
            }
            try (Socket socket = new Socket(host, port);
                 BufferedReader serverInput = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter serverOutput = new PrintWriter(socket.getOutputStream(), true)) {
                System.out.println(ANSI_GREEN + "[" + clientIdentifier + "] Connesso al server su " + host + ":" + port
                    + ANSI_RESET);
                Thread listenerThread = new Thread(new ServerListener(serverInput, clientIdentifier));
                listenerThread.setDaemon(true);
                listenerThread.start();
                while (running) {
                    System.out.print(ANSI_CYAN + "> " + clientIdentifier
                        + ", inserisci comando JSON (o 'exit'/'ship'): " + ANSI_RESET);
                    if (!consoleScanner.hasNextLine()) {
                        running = false;
                        break;
                    }
                    String userInput = consoleScanner.nextLine();
                    if (!running)
                        break;
                    if (userInput == null) {
                        running = false;
                        break;
                    }
                    String trimmedInput = userInput.trim();
                    if ("exit".equalsIgnoreCase(trimmedInput)) {
                        running = false;
                        break;
                    }
                    if ("ship".equalsIgnoreCase(trimmedInput)) {
                        displayShipState();
                        continue;
                    }
                    if (trimmedInput.isEmpty()) {
                        continue;
                    }
                    serverOutput.println(trimmedInput);
                }
                System.out.println(
                    ANSI_YELLOW + "[" + clientIdentifier + "] Uscita dal loop di input principale..." + ANSI_RESET);
                if (listenerThread.isAlive()) {
                    try {
                        System.out.println(ANSI_YELLOW + "[" + clientIdentifier
                            + "] In attesa che il listener thread termini..." + ANSI_RESET);
                        running = false;
                        if (socket != null && !socket.isClosed()) {
                            socket.close();
                        }
                        listenerThread.join(1000);
                    } catch (InterruptedException e) {
                        System.err.println(ANSI_RED + "[" + clientIdentifier
                            + "] Interrotto durante l'attesa del thread listener." + ANSI_RESET);
                        Thread.currentThread().interrupt();
                    } catch (IOException e) {
                        System.err.println(ANSI_RED + "[" + clientIdentifier + "] Errore chiusura socket: "
                            + e.getMessage() + ANSI_RESET);
                    }
                }
            } catch (SocketException e) {
                System.err.println(ANSI_RED + "[" + clientIdentifier + "] Impossibile connettersi al server " + host
                    + ":" + port + ". Server non attivo o raggiungibile?" + ANSI_RESET);
                System.err.println(ANSI_RED + "Dettagli: " + e.getMessage() + ANSI_RESET);
            } catch (IOException e) {
                System.err.println(ANSI_RED + "[" + clientIdentifier + "] Errore di connessione o comunicazione: "
                    + e.getMessage() + ANSI_RESET);
            }
        } finally {
            System.out.println(ANSI_BOLD + ANSI_BLUE + "[" + clientIdentifier + "] Client terminato." + ANSI_RESET);
        }
    }

    /**
     * The ServerListener class is a Runnable implementation responsible for handling
     * incoming messages from the server and processing them accordingly.
     * It listens for server communications in a separate thread and provides various
     * response logic depending on the message type or status received.
     */
    static class ServerListener implements Runnable {
        private final BufferedReader serverInput;
        private final String clientName;

        public ServerListener(BufferedReader serverInput, String clientName) {
            this.serverInput = serverInput;
            this.clientName = clientName;
        }

        @Override
        public void run() {
            String threadName = "ClientListener-" + clientName;
            Thread.currentThread().setName(threadName);
            try {
                String messageFromServer;
                while (running && (messageFromServer = serverInput.readLine()) != null) {
                    System.out.println();
                    handleServerMessage(messageFromServer);
                    System.out.print(ANSI_CYAN + "> " + clientName + ", inserisci comando JSON (o 'exit'/'ship'): "
                        + ANSI_RESET);
                }
            } catch (SocketException e) {
                if (running) {
                    System.out.println(
                        ANSI_RED + "\n<-- SERVER: Connessione con il server persa o resettata (SocketException)."
                            + ANSI_RESET);
                }
            } catch (IOException e) {
                if (running) {
                    System.err.println(ANSI_RED + "\n<-- SERVER: Errore durante la lettura dal server: "
                        + e.getMessage() + ANSI_RESET);
                }
            } finally {
                System.out.println(
                    ANSI_YELLOW + "\n[" + threadName + "] Thread di ascolto del server terminato." + ANSI_RESET);
                GameTui.running = false;
            }
        }

        private void handleServerMessage(String jsonMessage) {
            try {
                JsonObject parsedMessage = JsonParser.parseString(jsonMessage).getAsJsonObject();
                String status = parsedMessage.has("status") ? parsedMessage.get("status").getAsString() : "unknown";
                String type = parsedMessage.has("type") ? parsedMessage.get("type").getAsString() : "message";
                String serverMessageText = parsedMessage.has("message") ? parsedMessage.get("message").getAsString()
                    : jsonMessage;
                System.out.println(
                    ANSI_BLUE + "╔════════════════════════════════════════════════════════════════════════════╗"
                        + ANSI_RESET);
                System.out.print(ANSI_BLUE + "║ " + ANSI_BOLD + ANSI_WHITE + "<- SERVER (" + status.toUpperCase()
                    + "): " + ANSI_RESET);
                if ("error".equalsIgnoreCase(status)) {
                    System.out.println(ANSI_RED + serverMessageText + ANSI_RESET);
                } else if ("CHOICE_REQUEST".equalsIgnoreCase(type)) {
                    System.out.println(ANSI_YELLOW + "RICHIESTA DI SCELTA" + ANSI_RESET);
                    System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Prompt: "
                        + parsedMessage.get("promptMessage").getAsString() + ANSI_RESET);
                    if (parsedMessage.has("options")) {
                        System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Opzioni: "
                            + parsedMessage.get("options").toString() + ANSI_RESET);
                    }
                    System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Formato Atteso: "
                        + parsedMessage.get("choiceFormat").getAsString() + ANSI_RESET);
                    System.out.println(ANSI_BLUE + "║ " + ANSI_YELLOW + "Contesto ID: "
                        + parsedMessage.get("choiceContextId").getAsString()
                        + " (da usare nel comando 'makeChoice')" + ANSI_RESET);
                } else if ("PLAYER_STATE_UPDATE".equalsIgnoreCase(type) && parsedMessage.has("playerData")) {
                    JsonObject playerData = parsedMessage.getAsJsonObject("playerData");
                    if (playerData.has("name")
                        && playerData.get("name").getAsString().equals(GameTui.clientIdentifier)) {
                        localPlayerState = playerData;
                        System.out.println(ANSI_GREEN + "Stato del giocatore aggiornato." + ANSI_RESET);
                    } else if (playerData.has("name")) {
                        System.out.println(ANSI_GREEN + "Aggiornamento stato per "
                            + playerData.get("name").getAsString() + "." + ANSI_RESET);
                    } else {
                        System.out.println(ANSI_GREEN + serverMessageText + ANSI_RESET);
                    }
                } else if ("ok".equalsIgnoreCase(status)) {
                    System.out.println(ANSI_GREEN + serverMessageText + ANSI_RESET);
                    boolean dataWasSpecificallyHandled = false;
                    if (parsedMessage.has("data")) {
                        JsonElement dataElement = parsedMessage.get("data");
                        JsonObject dataObject = null;
                        if (dataElement.isJsonObject()) {
                            dataObject = dataElement.getAsJsonObject();
                        } else if (dataElement.isJsonPrimitive() && dataElement.getAsJsonPrimitive().isString()) {
                            try {
                                JsonElement parsedDataString = JsonParser.parseString(dataElement.getAsString());
                                if (parsedDataString.isJsonObject()) {
                                    dataObject = parsedDataString.getAsJsonObject();
                                }
                            } catch (Exception e) {
                            }
                        }
                        if (dataObject != null) {
                            if (dataObject.has("name")
                                && dataObject.get("name").getAsString().equals(GameTui.clientIdentifier)
                                && dataObject.has("shipLayoutDetailed")) {
                                localPlayerState = dataObject;
                                dataWasSpecificallyHandled = true;
                            }
                            if ("Tessera pescata.".equals(serverMessageText)) {
                                printTileDetails(dataObject);
                                dataWasSpecificallyHandled = true;
                            } else if (("Lista tessere scartate pubblicamente.".equals(serverMessageText)
                                || "Lista delle tue tessere prenotate.".equals(serverMessageText))) {
                                String arrayKey = "discardedTiles";
                                if ("Lista delle tue tessere prenotate.".equals(serverMessageText)) {
                                    arrayKey = "reservedTiles";
                                }
                                if (dataObject.has(arrayKey) && dataObject.get(arrayKey).isJsonArray()) {
                                    JsonArray tilesArray = dataObject.getAsJsonArray(arrayKey);
                                    if (tilesArray.isEmpty()) {
                                        System.out.println(ANSI_BLUE + "║   " + ANSI_YELLOW
                                            + "(Nessuna tessera nella lista)" + ANSI_RESET);
                                    } else {
                                        tilesArray.forEach(tileEl -> {
                                            if (tileEl.isJsonObject()) {
                                                printTileDetails(tileEl.getAsJsonObject());
                                            }
                                        });
                                    }
                                    dataWasSpecificallyHandled = true;
                                }
                            }
                            if (!dataWasSpecificallyHandled && !dataObject.isJsonNull() && dataObject.size() > 0) {
                                System.out.println(
                                    ANSI_BLUE + "║ Dati aggiuntivi: " + dataObject.toString() + ANSI_RESET);
                            }
                        } else if (!dataElement.isJsonNull()) {
                            System.out.println(ANSI_BLUE + "║ Dati aggiuntivi (non formattati specificamente): "
                                + dataElement.toString() + ANSI_RESET);
                        }
                    }
                } else {
                    System.out.println(ANSI_GREEN + serverMessageText + ANSI_RESET);
                }
                System.out.println(
                    ANSI_BLUE + "╚════════════════════════════════════════════════════════════════════════════╝"
                        + ANSI_RESET);
            } catch (JsonSyntaxException | IllegalStateException e) {
                System.out.println(ANSI_BLUE + "║ " + ANSI_GREEN + jsonMessage + ANSI_RESET);
                System.out.println(
                    ANSI_BLUE + "╚════════════════════════════════════════════════════════════════════════════╝"
                        + ANSI_RESET);
            }
        }
    }
}