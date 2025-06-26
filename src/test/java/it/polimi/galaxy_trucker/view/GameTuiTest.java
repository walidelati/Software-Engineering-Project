package it.polimi.galaxy_trucker.view;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GameTuiTest {
    private final PrintStream originalOut = System.out;
    private final InputStream originalIn = System.in;
    private ByteArrayOutputStream outContent;
    private GameTui.ServerListener serverListenerInstance;
    @Mock
    private BufferedReader mockServerInput;

    @BeforeEach
    void setUp() throws Exception {
        outContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent, true, StandardCharsets.UTF_8));
        TestUtils.setInternalState(GameTui.class, "localPlayerState", null);
        TestUtils.setInternalState(GameTui.class, "running", true);
        TestUtils.setInternalState(GameTui.class, "clientIdentifier", "TestClient");
        serverListenerInstance = new GameTui.ServerListener(mockServerInput, "TestClientListener");
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
        System.setIn(originalIn);
        try {
            TestUtils.setInternalState(GameTui.class, "running", true);
        } catch (Exception e) {
        }
    }

    private String getCapturedOutput() {
        return outContent.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void testPrintTileDetails_NullTile() throws Exception {
        TestUtils.invokePrivateMethod(GameTui.class, "printTileDetails", (JsonObject) null);
        String output = getCapturedOutput();
        assertTrue(output.contains("(Nessun dettaglio tessera disponibile)"), "Output: " + output);
    }

    @Test
    void testPrintTileDetails_ValidTile() throws Exception {
        JsonObject tileJson = new JsonObject();
        tileJson.addProperty("type", "Cannon");
        tileJson.addProperty("image", "4.png");
        tileJson.addProperty("orientation", "UP");
        JsonObject connectors = new JsonObject();
        connectors.addProperty("top", "NONE");
        connectors.addProperty("right", "SINGLE");
        connectors.addProperty("bottom", "DOUBLE");
        connectors.addProperty("left", "UNIVERSAL");
        tileJson.add("connectors", connectors);
        TestUtils.invokePrivateMethod(GameTui.class, "printTileDetails", tileJson);
        String output = getCapturedOutput();
        assertTrue(output.contains("Tessera: Cannon"), "Output: " + output);
        assertTrue(output.contains("Img: 4.png"), "Output: " + output);
        assertTrue(output.contains("Orient: UP"), "Output: " + output);
        assertTrue(output.contains("Conn: [T:  R:S B:D L:U]"), "Output: " + output);
    }

    @Test
    void testDisplayShipState_NoLocalState() throws Exception {
        TestUtils.setInternalState(GameTui.class, "localPlayerState", null);
        TestUtils.invokePrivateMethod(GameTui.class, "displayShipState");
        String output = getCapturedOutput();
        assertTrue(output.contains("Nessun dato sulla nave disponibile localmente"), "Output: " + output);
    }

    @Test
    void testDisplayShipState_WithBasicLocalState() throws Exception {
        JsonObject playerState = new JsonObject();
        playerState.addProperty("name", "P1");
        playerState.addProperty("color", "BLUE");
        playerState.addProperty("credits", 10);
        playerState.addProperty("flightPosition", 5);
        playerState.addProperty("crewCount", 2);
        playerState.addProperty("humanCrew", 2);
        playerState.addProperty("alienCrew", 0);
        playerState.addProperty("cargoCount", 0);
        playerState.add("tileInHandDetailed", JsonParser.parseString("null"));
        playerState.addProperty("reservedTilesCount", 0);
        playerState.add("reservedTilesDetailed", new JsonArray());
        TestUtils.setInternalState(GameTui.class, "localPlayerState", playerState);
        TestUtils.invokePrivateMethod(GameTui.class, "displayShipState");
        String output = getCapturedOutput();
        assertTrue(output.contains("STATO NAVE (TestClient)"), "Output: " + output);
        assertTrue(output.contains("Nome: P1"), "Output: " + output);
    }

    @Test
    void testServerListener_HandleServerMessage_SimpleOK() throws Exception {
        String jsonMessage = "{\"status\":\"ok\",\"message\":\"Operation successful\"}";
        TestUtils.invokePrivateMethod(serverListenerInstance, "handleServerMessage", jsonMessage);
        String output = getCapturedOutput();
        assertTrue(output.contains("<- SERVER (OK):"), "Output: " + output);
        assertTrue(output.contains("Operation successful"), "Output: " + output);
    }

    @Test
    void testServerListener_HandleServerMessage_Error() throws Exception {
        String jsonMessage = "{\"status\":\"error\",\"message\":\"Something went wrong\"}";
        TestUtils.invokePrivateMethod(serverListenerInstance, "handleServerMessage", jsonMessage);
        String output = getCapturedOutput();
        assertTrue(output.contains("<- SERVER (ERROR):"), "Output: " + output);
        assertTrue(output.contains("Something went wrong"), "Output: " + output);
    }

    @Test
    void testServerListener_HandleServerMessage_ChoiceRequest() throws Exception {
        String jsonMessage = "{\"status\":\"info\",\"type\":\"CHOICE_REQUEST\",\"promptMessage\":\"Choose now!\",\"options\":{},\"choiceFormat\":\"BOOLEAN_CHOICE\",\"choiceContextId\":\"id123\"}";
        TestUtils.invokePrivateMethod(serverListenerInstance, "handleServerMessage", jsonMessage);
        String output = getCapturedOutput();
        assertTrue(output.contains("RICHIESTA DI SCELTA"), "Output: " + output);
    }

    @Test
    void testServerListener_HandleServerMessage_PlayerStateUpdate_LocalPlayer() throws Exception {
        String jsonMessage = "{\"status\":\"update\",\"type\":\"PLAYER_STATE_UPDATE\",\"playerData\":{\"name\":\"TestClient\",\"credits\":100}}";
        TestUtils.invokePrivateMethod(serverListenerInstance, "handleServerMessage", jsonMessage);
    }

    @Test
    void testServerListener_HandleServerMessage_PlayerStateUpdate_OtherPlayer() throws Exception {
        String jsonMessage = "{\"status\":\"update\",\"type\":\"PLAYER_STATE_UPDATE\",\"playerData\":{\"name\":\"OtherP\",\"credits\":50}}";
        TestUtils.invokePrivateMethod(serverListenerInstance, "handleServerMessage", jsonMessage);
    }

    @Test
    void testServerListener_HandleServerMessage_OkWithTileDrawnData() throws Exception {
    }

    @Test
    void testMain_SimulatedExit() throws Exception {
        String simulatedUserInput = "TestP\nexit\n";
        System.setIn(new ByteArrayInputStream(simulatedUserInput.getBytes(StandardCharsets.UTF_8)));
        try (MockedConstruction<Socket> mockedConstruction = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            assertEquals("localhost", context.arguments().get(0));
            assertEquals(12345, context.arguments().get(1));
            when(mock.getInputStream()).thenThrow(new IOException("Simulated connection end for test"));
            lenient().when(mock.getOutputStream()).thenReturn(new ByteArrayOutputStream());
        })) {
            GameTui.main(new String[]{});
            assertEquals(1, mockedConstruction.constructed().size());
            Socket constructedSocket = mockedConstruction.constructed().get(0);
            verify(constructedSocket).getInputStream();
        }
        String output = getCapturedOutput();
        assertTrue(output.contains("BENVENUTO AL CLIENT GALAXY TRUCKER TUI"), "Output: " + output);
        assertTrue(output.contains("Inserisci un identificatore per questo client"), "Output: " + output);
        assertTrue(output.contains("Client terminato"), "Output: " + output);
    }

    @Test
    void testMain_SimulatedShipCommand() throws Exception {
        String simulatedUserInput = "MyTester\nship\nexit\n";
        System.setIn(new ByteArrayInputStream(simulatedUserInput.getBytes(StandardCharsets.UTF_8)));
        try (MockedConstruction<Socket> mockedConstruction = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            assertEquals("localhost", context.arguments().get(0));
            assertEquals(12345, context.arguments().get(1));
            when(mock.getInputStream()).thenReturn(new ByteArrayInputStream("".getBytes()));
            when(mock.getOutputStream()).thenReturn(new ByteArrayOutputStream());
        })) {
            GameTui.main(new String[]{});
            assertEquals(1, mockedConstruction.constructed().size());
            Socket constructedSocket = mockedConstruction.constructed().get(0);
            verify(constructedSocket).getInputStream();
            verify(constructedSocket).getOutputStream();
        }
        String output = getCapturedOutput();
        assertTrue(output.contains("STATO NAVE (MyTester)"), "Output: " + output);
        assertTrue(output.contains("Nessun dato sulla nave disponibile localmente"), "Output: " + output);
        assertTrue(output.contains("Client terminato"), "Output: " + output);
    }
}

class TestUtils {
    public static void setInternalState(Class<?> clazz, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(null, value);
    }

    public static Object getInternalState(Class<?> clazz, String fieldName) throws Exception {
        java.lang.reflect.Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(null);
    }

    public static void invokePrivateMethod(Object targetInstance, String methodName, Object... args) throws Exception {
        Class<?>[] argTypes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            argTypes[i] = args[i] == null ? Object.class : args[i].getClass();
            if (args[i] instanceof JsonObject)
                argTypes[i] = JsonObject.class;
        }
        java.lang.reflect.Method method = findMethod(targetInstance.getClass(), methodName, argTypes);
        method.setAccessible(true);
        method.invoke(targetInstance, args);
    }

    public static void invokePrivateMethod(Class<?> targetClass, String methodName, Object... args) throws Exception {
        Class<?>[] argTypes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            if (args[i] == null) {
                if (methodName.equals("printTileDetails") && args[i] == null) {
                    argTypes[i] = JsonObject.class;
                } else {
                    argTypes[i] = Object.class;
                }
            } else {
                argTypes[i] = args[i].getClass();
                if (args[i] instanceof JsonObject)
                    argTypes[i] = JsonObject.class;
            }
        }
        java.lang.reflect.Method method = findMethod(targetClass, methodName, argTypes);
        method.setAccessible(true);
        method.invoke(null, args);
    }

    private static java.lang.reflect.Method findMethod(Class<?> clazz, String methodName, Class<?>... paramTypes)
        throws NoSuchMethodException {
        try {
            return clazz.getDeclaredMethod(methodName, paramTypes);
        } catch (NoSuchMethodException e) {
            for (java.lang.reflect.Method method : clazz.getDeclaredMethods()) {
                if (method.getName().equals(methodName) && method.getParameterCount() == paramTypes.length) {
                    boolean match = true;
                    Class<?>[] actualParamTypes = method.getParameterTypes();
                    for (int i = 0; i < paramTypes.length; i++) {
                        if (paramTypes[i] == Object.class && actualParamTypes[i].isPrimitive()) {
                            match = false;
                            break;
                        }
                        if (paramTypes[i] != null && !actualParamTypes[i].isAssignableFrom(paramTypes[i])) {
                            if (actualParamTypes[i] == com.google.gson.JsonElement.class
                                && paramTypes[i] == com.google.gson.JsonObject.class) {
                            } else {
                                match = false;
                                break;
                            }
                        }
                    }
                    if (match) {
                        return method;
                    }
                }
            }
            throw e;
        }
    }
}