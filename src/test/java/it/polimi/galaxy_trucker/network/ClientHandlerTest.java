package it.polimi.galaxy_trucker.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.polimi.galaxy_trucker.controller.ConstructionPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.*;
import it.polimi.galaxy_trucker.model.event.Event;
import it.polimi.galaxy_trucker.model.event.OpenSpace;
import it.polimi.galaxy_trucker.model.ship.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.*;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ClientHandlerTest {
    @Captor
    ArgumentCaptor<String> stringArgumentCaptor;
    @Captor
    ArgumentCaptor<PlayerController> playerControllerCaptor;
    @Captor
    ArgumentCaptor<PlayerColor> playerColorCaptor;
    @Mock
    private Socket mockSocket;
    @Mock
    private GameController mockGameController;
    @Mock
    private PlayerController mockPlayerController;
    @Mock
    private ConstructionPhaseManager mockConstructionManager;
    private ByteArrayOutputStream outputStreamCaptor;
    private PrintWriter testPrintWriter;
    private ClientHandler clientHandler;

    @BeforeEach
    void setUp() throws IOException {
        outputStreamCaptor = new ByteArrayOutputStream();
        testPrintWriter = new PrintWriter(new OutputStreamWriter(outputStreamCaptor, StandardCharsets.UTF_8), true);
        when(mockSocket.getOutputStream()).thenReturn(outputStreamCaptor);
        when(mockSocket.isClosed()).thenReturn(false);
        InetAddress mockInetAddress = mock(InetAddress.class);
        when(mockInetAddress.getHostAddress()).thenReturn("127.0.0.1");
        when(mockSocket.getInetAddress()).thenReturn(mockInetAddress);
        when(mockSocket.getPort()).thenReturn(12345);
        when(mockGameController.getConstructionManager()).thenReturn(mockConstructionManager);
        when(mockPlayerController.getName()).thenReturn("TestPlayer");
    }

    private void initializeClientHandlerWithInput(String input) throws IOException {
        ByteArrayInputStream inputStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        when(mockSocket.getInputStream()).thenReturn(inputStream);
        clientHandler = new ClientHandler(mockSocket, mockGameController);
        TestUtils.setInternalState(clientHandler, "out", testPrintWriter);
    }

    private void setInternalPlayerForHandler(PlayerController player) {
        TestUtils.setInternalState(clientHandler, "playerController", player);
        if (player != null) {
            player.setClientNotifier(clientHandler);
        }
    }

    @Test
    void testHandleJoin_Success_FirstPlayer() throws IOException {
        String joinCommand = "{\"command\":\"join\",\"name\":\"P1\",\"color\":\"RED\",\"mode\":\"TEST_FLIGHT\",\"maxPlayers\":2}\n";
        when(mockGameController.getPlayers()).thenReturn(Collections.emptyList());
        when(mockGameController.isGameModeSet()).thenReturn(false);
        doNothing().when(mockGameController).setInitialGameParameters(GameMode.TEST_FLIGHT, 2, "P1");
        doNothing().when(mockGameController).addPlayer(any(PlayerController.class), eq(PlayerColor.RED), anyInt());
        initializeClientHandlerWithInput(joinCommand);
        clientHandler.run();
        verify(mockGameController).setInitialGameParameters(GameMode.TEST_FLIGHT, 2, "P1");
        verify(mockGameController).addPlayer(playerControllerCaptor.capture(), eq(PlayerColor.RED), eq(0));
        assertEquals("P1", playerControllerCaptor.getValue().getName());
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""), "Response: " + serverResponse);
        assertTrue(serverResponse.contains("\"message\":\"Join completato"), "Response: " + serverResponse);
    }

    @Test
    void testHandleJoin_Success_SecondPlayer() throws IOException {
        String joinCommand = "{\"command\":\"join\",\"name\":\"P2\",\"color\":\"BLUE\",\"initialCredits\":10}\n";
        PlayerController mockExistingPlayer = mock(PlayerController.class);
        when(mockGameController.getPlayers()).thenReturn(List.of(mockExistingPlayer));
        when(mockGameController.isGameModeSet()).thenReturn(true);
        when(mockGameController.getGameMode()).thenReturn(GameMode.TEST_FLIGHT);
        doNothing().when(mockGameController).addPlayer(any(PlayerController.class), eq(PlayerColor.BLUE), eq(10));
        initializeClientHandlerWithInput(joinCommand);
        clientHandler.run();
        verify(mockGameController, never()).setInitialGameParameters(any(), anyInt(), anyString());
        verify(mockGameController).addPlayer(playerControllerCaptor.capture(), eq(PlayerColor.BLUE), eq(10));
        assertEquals("P2", playerControllerCaptor.getValue().getName());
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""), "Response: " + serverResponse);
    }

    @Test
    void testHandleJoin_NameTaken() throws IOException {
        String joinCommand = "{\"command\":\"join\",\"name\":\"P1\",\"color\":\"BLUE\",\"mode\":\"TEST_FLIGHT\",\"maxPlayers\":2}\n";
        PlayerController mockExistingPlayer = mock(PlayerController.class);
        when(mockGameController.getPlayers()).thenReturn(List.of(mockExistingPlayer));
        when(mockGameController.isGameModeSet()).thenReturn(true);
        when(mockGameController.getGameMode()).thenReturn(GameMode.TEST_FLIGHT);
        doThrow(new IllegalArgumentException("Nickname 'P1' già in uso.")).when(mockGameController)
            .addPlayer(any(PlayerController.class), eq(PlayerColor.BLUE), anyInt());
        initializeClientHandlerWithInput(joinCommand);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""), "Response: " + serverResponse);
        assertTrue(serverResponse.contains("Errore durante il join: Nickname 'P1' già in uso."),
            "Response: " + serverResponse);
        verify(mockGameController).addPlayer(any(PlayerController.class), eq(PlayerColor.BLUE), anyInt());
    }

    @Test
    void testHandleCommand_EmptyCommand() throws IOException {
        initializeClientHandlerWithInput("\n");
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Comando vuoto ricevuto."));
    }

    @Test
    void testHandleCommand_InvalidJson() throws IOException {
        initializeClientHandlerWithInput("This is not JSON\n");
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Formato JSON non valido"));
    }

    @Test
    void testHandleCommand_MissingCommandField() throws IOException {
        initializeClientHandlerWithInput("{\"name\":\"P1\"}\n");
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Attributo 'command' mancante"));
    }

    @Test
    void testHandleCommand_PlayerNotJoined_NonJoinCommand() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"getstate\"}\n");
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Giocatore non ancora registrato. Effettua prima il 'join'."));
    }

    private void setupPlayerAndConstructionPhase() {
        setInternalPlayerForHandler(mockPlayerController);
        when(mockGameController.isConstructionPhaseActive()).thenReturn(true);
    }

    @Test
    void testHandleConstructionCommand_DrawRandomTile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"drawrandomtile\"}\n");
        setupPlayerAndConstructionPhase();
        Tile mockTile = mock(Tile.class);
        when(mockTile.getType()).thenReturn(TileType.CANNON);
        when(mockTile.getImage()).thenReturn("cannon.png");
        when(mockTile.getOrientation()).thenReturn(Orientation.UP);
        when(mockTile.getTopConnector()).thenReturn(Connector.NONE);
        when(mockTile.getRightConnector()).thenReturn(Connector.NONE);
        when(mockTile.getBottomConnector()).thenReturn(Connector.SINGLE);
        when(mockTile.getLeftConnector()).thenReturn(Connector.NONE);
        when(mockConstructionManager.drawRandomTile(mockPlayerController)).thenReturn(mockTile);
        clientHandler.run();
        verify(mockConstructionManager).drawRandomTile(mockPlayerController);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera pescata.\""));
        assertTrue(serverResponse.contains("\"type\":\"CANNON\""));
    }

    @Test
    void testHandleConstructionCommand_DrawRandomTile_NoTilesAvailable() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"drawrandomtile\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.drawRandomTile(mockPlayerController)).thenReturn(null);
        clientHandler.run();
        verify(mockConstructionManager).drawRandomTile(mockPlayerController);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Nessuna tessera pescata (mazzo comune vuoto).\""));
    }

    @Test
    void testHandleConstructionCommand_PlaceTile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"placetile\", \"x\":1, \"y\":2, \"orientation\":\"DOWN\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.placeTile(eq(mockPlayerController), any(Coordinate.class), eq(Orientation.DOWN)))
            .thenReturn(true);
        clientHandler.run();
        verify(mockConstructionManager).placeTile(mockPlayerController, new Coordinate(1, 2), Orientation.DOWN);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera piazzata.\""));
    }

    @Test
    void testHandleConstructionCommand_PlaceTile_Failure() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"placetile\", \"x\":1, \"y\":2, \"orientation\":\"UP\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.placeTile(eq(mockPlayerController), any(Coordinate.class), eq(Orientation.UP)))
            .thenReturn(false);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Piazzamento fallito"));
    }

    @Test
    void testHandleConstructionCommand_PlaceTile_MissingArgs() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"placetile\", \"x\":1}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Dati mancanti o non validi per piazzare"));
    }

    @Test
    void testHandleConstructionCommand_ReserveTile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"reservetile\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.reserveCurrentTile(mockPlayerController)).thenReturn(true);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera prenotata.\""));
    }

    @Test
    void testHandleConstructionCommand_ReserveTile_LimitReached() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"reservetile\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.reserveCurrentTile(mockPlayerController)).thenReturn(false);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Impossibile prenotare (limite prenotazioni raggiunto)."));
    }

    @Test
    void testHandleConstructionCommand_DiscardTile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"discardtile\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.hasTileInHand(mockPlayerController)).thenReturn(true);
        doNothing().when(mockConstructionManager).discardCurrentTileToFaceUpPile(mockPlayerController);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera scartata nel mucchio comune.\""));
    }

    @Test
    void testHandleConstructionCommand_DiscardTile_NoTileInHand() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"discardtile\"}\n");
        setupPlayerAndConstructionPhase();
        when(mockConstructionManager.hasTileInHand(mockPlayerController)).thenReturn(false);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Nessuna tessera in mano da scartare."));
    }

    @Test
    void testHandleConstructionCommand_GetDiscardedTiles() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"getdiscardedtiles\"}\n");
        setupPlayerAndConstructionPhase();
        List<Tile> discardedList = new ArrayList<>();
        Tile mockTile1 = mock(Tile.class);
        when(mockTile1.getType()).thenReturn(TileType.ENGINE);
        when(mockTile1.getImage()).thenReturn("e1.png");
        when(mockTile1.getOrientation()).thenReturn(Orientation.UP);
        when(mockTile1.getTopConnector()).thenReturn(Connector.NONE);
        when(mockTile1.getRightConnector()).thenReturn(Connector.NONE);
        when(mockTile1.getBottomConnector()).thenReturn(Connector.SINGLE);
        when(mockTile1.getLeftConnector()).thenReturn(Connector.NONE);
        discardedList.add(mockTile1);
        when(mockConstructionManager.getDiscardedFaceUpTiles()).thenReturn(discardedList);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Lista tessere scartate pubblicamente.\""));
        assertTrue(serverResponse.contains("\"type\":\"ENGINE\""));
        assertTrue(serverResponse.contains("\"image\":\"e1.png\""));
    }

    @Test
    void testHandleConstructionCommand_TakeDiscardedTile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"takediscardedtile\", \"tileImage\":\"e1.png\"}\n");
        setupPlayerAndConstructionPhase();
        Tile mockTileToTake = mock(Tile.class);
        when(mockTileToTake.getImage()).thenReturn("e1.png");
        when(mockTileToTake.getType()).thenReturn(TileType.ENGINE);
        when(mockTileToTake.getOrientation()).thenReturn(Orientation.UP);
        when(mockTileToTake.getTopConnector()).thenReturn(Connector.NONE);
        when(mockTileToTake.getRightConnector()).thenReturn(Connector.NONE);
        when(mockTileToTake.getBottomConnector()).thenReturn(Connector.SINGLE);
        when(mockTileToTake.getLeftConnector()).thenReturn(Connector.NONE);
        List<Tile> discardedList = new ArrayList<>(List.of(mockTileToTake));
        when(mockConstructionManager.getDiscardedFaceUpTiles()).thenReturn(discardedList);
        when(mockConstructionManager.takeDiscardedTile(mockPlayerController, mockTileToTake))
            .thenReturn(mockTileToTake);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera presa dagli scarti e messa in mano.\""));
        assertTrue(serverResponse.contains("\"type\":\"ENGINE\""));
    }

    @Test
    void testHandleConstructionCommand_GetReservedTiles() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"getreservedtiles\"}\n");
        setupPlayerAndConstructionPhase();
        List<Tile> reservedList = new ArrayList<>();
        Tile mockTile1 = mock(Tile.class);
        when(mockTile1.getType()).thenReturn(TileType.CABIN);
        when(mockTile1.getImage()).thenReturn("c1.png");
        when(mockTile1.getOrientation()).thenReturn(Orientation.LEFT);
        when(mockTile1.getTopConnector()).thenReturn(Connector.NONE);
        when(mockTile1.getRightConnector()).thenReturn(Connector.NONE);
        when(mockTile1.getBottomConnector()).thenReturn(Connector.SINGLE);
        when(mockTile1.getLeftConnector()).thenReturn(Connector.NONE);
        reservedList.add(mockTile1);
        when(mockConstructionManager.getReservedTiles(mockPlayerController)).thenReturn(reservedList);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Lista delle tue tessere prenotate.\""));
        assertTrue(serverResponse.contains("\"type\":\"CABIN\""));
    }

    @Test
    void testHandleConstructionCommand_PlaceReservedTile_Success() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"placereservedtile\", \"tileImage\":\"c1.png\", \"x\":0, \"y\":0, \"orientation\":\"RIGHT\"}\n");
        setupPlayerAndConstructionPhase();
        Tile mockTileToPlace = mock(Tile.class);
        when(mockTileToPlace.getImage()).thenReturn("c1.png");
        List<Tile> reservedList = new ArrayList<>(List.of(mockTileToPlace));
        when(mockConstructionManager.getReservedTiles(mockPlayerController)).thenReturn(reservedList);
        when(mockConstructionManager.placeReservedTile(mockPlayerController, mockTileToPlace, new Coordinate(0, 0),
            Orientation.RIGHT)).thenReturn(true);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Tessera prenotata piazzata.\""));
    }

    @Test
    void testHandleConstructionCommand_FinishConstruction() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"finishconstruction\"}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockGameController).playerFinishedConstruction(mockPlayerController);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Richiesta di terminare la costruzione inviata.\""));
    }

    @Test
    void testHandleConstructionCommand_PeekEventPile_Success() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"peekeventpile\", \"pileIndex\":0}\n");
        setupPlayerAndConstructionPhase();
        List<Event> peekedEvents = new ArrayList<>();
        OpenSpace mockOpenSpaceEvent = mock(OpenSpace.class);
        when(mockOpenSpaceEvent.getNameImage()).thenReturn("event.png");
        peekedEvents.add(mockOpenSpaceEvent);
        when(mockGameController.playerRequestsToPeekPile(mockPlayerController, 0)).thenReturn(peekedEvents);
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""), "Response: " + serverResponse);
        assertTrue(serverResponse.contains("\"message\":\"Contenuto pila sbirciata.\""), "Response: " + serverResponse);
        assertTrue(serverResponse.contains("\"eventType\":\"OpenSpace\""), "Response: " + serverResponse);
    }

    @Test
    void testHandleConstructionCommand_FlipHourglass() throws IOException {
        initializeClientHandlerWithInput("{\"command\":\"fliphourglass\"}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockGameController).playerRequestsToFlipHourglass(mockPlayerController);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Richiesta di capovolgere la clessidra inviata.\""));
    }

    @Test
    void testHandleMakeChoice_Boolean() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"makeChoice\", \"choiceContextId\":\"ctx1\", \"choiceType\":\"BOOLEAN_CHOICE\", \"responseBoolean\":true}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockPlayerController).resolveBooleanChoice("ctx1", true);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Scelta booleana registrata.\""));
    }

    @Test
    void testHandleMakeChoice_AlienSelection() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"makeChoice\", \"choiceContextId\":\"ctx2\", \"choiceType\":\"ALIEN_SELECTION\", \"details\":{\"alienColor\":\"PURPLE\"}}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockPlayerController).resolveAlienChoice("ctx2", "PURPLE");
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Scelta alieno registrata.\""));
    }

    @Test
    void testHandleMakeChoice_PlanetSelection() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"makeChoice\", \"choiceContextId\":\"ctx3\", \"choiceType\":\"PLANET_SELECTION\", \"details\":{\"planetId\":1}}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockPlayerController).resolvePlanetChoice("ctx3", 1);
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Scelta pianeta registrata.\""));
    }

    @Test
    void testHandleMakeChoice_CargoSelection() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"makeChoice\", \"choiceContextId\":\"ctx4\", \"choiceType\":\"CARGO_SELECTION\", \"details\":{\"selectedCargo\":[\"RED\",\"BLUE\"]}}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        verify(mockPlayerController).resolveCargoChoice("ctx4", List.of("RED", "BLUE"));
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"ok\""));
        assertTrue(serverResponse.contains("\"message\":\"Scelta cargo registrata.\""));
    }

    @Test
    void testHandleMakeChoice_InvalidChoiceType() throws IOException {
        initializeClientHandlerWithInput(
            "{\"command\":\"makeChoice\", \"choiceContextId\":\"ctx5\", \"choiceType\":\"INVALID_TYPE\"}\n");
        setupPlayerAndConstructionPhase();
        clientHandler.run();
        String serverResponse = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertTrue(serverResponse.contains("\"status\":\"error\""));
        assertTrue(serverResponse.contains("Tipo di scelta 'INVALID_TYPE' non riconosciuto"));
    }

    @Test
    void testClientNotifier_RequestBooleanChoice_SendsCorrectJson() throws IOException {
        initializeClientHandlerWithInput("");
        setInternalPlayerForHandler(mockPlayerController);
        clientHandler.requestBooleanChoice("TestPlayer", "choice123", "Yes or No?", "target_detail");
        String jsonSentToClient = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertFalse(jsonSentToClient.isEmpty(), "JSON output should not be empty for boolean choice request");
        JsonObject parsed = JsonParser.parseString(jsonSentToClient).getAsJsonObject();
        assertEquals("info", parsed.get("status").getAsString());
        assertEquals("CHOICE_REQUEST", parsed.get("type").getAsString());
        assertEquals("choice123", parsed.get("choiceContextId").getAsString());
        assertEquals("Yes or No?", parsed.get("promptMessage").getAsString());
        assertEquals("BOOLEAN_CHOICE", parsed.get("choiceFormat").getAsString());
        assertEquals("target_detail", parsed.getAsJsonObject("options").get("target").getAsString());
    }

    @Test
    void testClientNotifier_RequestAlienChoice_SendsCorrectJson() throws IOException {
        initializeClientHandlerWithInput("");
        setInternalPlayerForHandler(mockPlayerController);
        List<String> alienColors = List.of("PURPLE", "BROWN");
        String cabinDetails = "{\"x\":1, \"y\":1, \"type\":\"CABIN\"}";
        clientHandler.requestAlienChoice("TestPlayer", "alienChoice1", "Choose an alien", alienColors, cabinDetails);
        String jsonSentToClient = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertFalse(jsonSentToClient.isEmpty(), "JSON output should not be empty for alien choice request");
        JsonObject parsed = JsonParser.parseString(jsonSentToClient).getAsJsonObject();
        assertEquals("CHOICE_REQUEST", parsed.get("type").getAsString());
        assertEquals("ALIEN_SELECTION", parsed.get("choiceFormat").getAsString());
        assertEquals("alienChoice1", parsed.get("choiceContextId").getAsString());
        assertTrue(parsed.getAsJsonObject("options").getAsJsonArray("availableColors").toString().contains("PURPLE"));
        assertEquals(1, parsed.getAsJsonObject("options").getAsJsonObject("targetCabin").get("x").getAsInt());
    }

    @Test
    void testClientNotifier_RequestPlanetChoice_SendsCorrectJson() throws IOException {
        initializeClientHandlerWithInput("");
        setInternalPlayerForHandler(mockPlayerController);
        Map<Integer, List<CargoValue>> planetOptions = Map.of(1, List.of(CargoValue.RED, CargoValue.BLUE), 2,
            List.of(CargoValue.GREEN));
        clientHandler.requestPlanetChoice("TestPlayer", "planetChoice1", "Land on a planet?", planetOptions);
        String jsonSentToClient = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertFalse(jsonSentToClient.isEmpty(), "JSON output should not be empty for planet choice request");
        JsonObject parsed = JsonParser.parseString(jsonSentToClient).getAsJsonObject();
        assertEquals("CHOICE_REQUEST", parsed.get("type").getAsString());
        assertEquals("PLANET_SELECTION", parsed.get("choiceFormat").getAsString());
        assertTrue(parsed.getAsJsonObject("options").has("1"));
        assertTrue(parsed.getAsJsonObject("options").getAsJsonArray("1").toString().contains("RED"));
    }

    @Test
    void testClientNotifier_RequestCargoChoice_SendsCorrectJson() throws IOException {
        initializeClientHandlerWithInput("");
        setInternalPlayerForHandler(mockPlayerController);
        List<CargoValue> availableCargo = List.of(CargoValue.YELLOW, CargoValue.GREEN);
        clientHandler.requestCargoChoice("TestPlayer", "cargoChoice1", "Choose cargo", availableCargo, 2);
        String jsonSentToClient = outputStreamCaptor.toString(StandardCharsets.UTF_8).trim();
        assertFalse(jsonSentToClient.isEmpty(), "JSON output should not be empty for cargo choice request");
        JsonObject parsed = JsonParser.parseString(jsonSentToClient).getAsJsonObject();
        assertEquals("CHOICE_REQUEST", parsed.get("type").getAsString());
        assertEquals("CARGO_SELECTION", parsed.get("choiceFormat").getAsString());
        assertTrue(parsed.getAsJsonObject("options").getAsJsonArray("availableCargo").toString().contains("YELLOW"));
        assertEquals(2, parsed.getAsJsonObject("options").get("maxToLoad").getAsInt());
    }

    @Test
    void testCleanup_UnregistersBroadcasterAndClosesSocket() throws IOException {
        initializeClientHandlerWithInput("");
        try (var mockedServerBroadcaster = mockStatic(ServerBroadcaster.class)) {
            clientHandler.run();
            mockedServerBroadcaster.verify(() -> ServerBroadcaster.unregister(any(PrintWriter.class)), atLeastOnce());
            verify(mockSocket, atLeastOnce()).close();
        }
    }

    static class TestUtils {
        public static void setInternalState(Object target, String fieldName, Object value) {
            try {
                Field field = target.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new RuntimeException(
                    "Failed to set internal state for field " + fieldName + " on " + target.getClass().getName(),
                    e);
            }
        }
    }
}