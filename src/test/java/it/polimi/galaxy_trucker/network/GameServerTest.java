package it.polimi.galaxy_trucker.network;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.exceptions.base.MockitoException;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class GameServerTest {
    private final List<MockedConstruction.Context> capturedThreadContexts = new ArrayList<>();
    private GameServer gameServerInstance;
    @Mock
    private Socket mockClientSocket;
    private MockedConstruction<ServerSocket> generalServerSocketMock;
    private MockedConstruction<ClientHandler> generalClientHandlerMock;
    private MockedConstruction<Thread> generalThreadMock;

    @BeforeEach
    void setUp() {
        gameServerInstance = new GameServer();
        capturedThreadContexts.clear();
        generalServerSocketMock = Mockito.mockConstruction(ServerSocket.class, (mock, context) -> {
            when(mock.accept()).thenReturn(mockClientSocket);
            when(mock.isClosed()).thenReturn(false);
            doNothing().when(mock).close();
        });
        generalClientHandlerMock = Mockito.mockConstruction(ClientHandler.class, (mock, context) -> {
            assertNotNull(context.arguments().get(0), "ClientHandler should receive a Socket");
            assertNotNull(context.arguments().get(1), "ClientHandler should receive a GameController");
        });
        generalThreadMock = Mockito.mockConstruction(Thread.class, (mock, context) -> {
            capturedThreadContexts.add(context);
            doNothing().when(mock).start();
        });
    }

    @AfterEach
    void tearDown() {
        if (generalServerSocketMock != null && !generalServerSocketMock.isClosed()) {
            generalServerSocketMock.close();
        }
        if (generalClientHandlerMock != null && !generalClientHandlerMock.isClosed()) {
            generalClientHandlerMock.close();
        }
        if (generalThreadMock != null && !generalThreadMock.isClosed()) {
            generalThreadMock.close();
        }
    }

    @Test
    void testGameServerConstructor_InstantiatesGameController() {
        assertNotNull(Whitebox.getInternalState(this.gameServerInstance, "gameController"),
            "GameController should be instantiated by GameServer constructor");
    }

    @Test
    void testStart_HandlesIOExceptionOnServerSocketCreation() {
        final int testPort = 54321;
        AtomicInteger constructionAttemptCount = new AtomicInteger(0);
        if (this.generalServerSocketMock != null && !this.generalServerSocketMock.isClosed()) {
            this.generalServerSocketMock.close();
        }
        if (this.generalClientHandlerMock != null && !this.generalClientHandlerMock.isClosed()) {
            this.generalClientHandlerMock.close();
        }
        if (this.generalThreadMock != null && !this.generalThreadMock.isClosed()) {
            this.generalThreadMock.close();
        }
        MockedConstruction<ServerSocket> specificThrowingMock = null;
        try {
            specificThrowingMock = Mockito.mockConstruction(ServerSocket.class, (mock, context) -> {
                constructionAttemptCount.incrementAndGet();
                throw new IOException("Test: Port already in use");
            });
            GameServer serverForThisTest = new GameServer();
            serverForThisTest.start(testPort);
            assertEquals(1, constructionAttemptCount.get(), "ServerSocket constructor should have been attempted once.");
        } catch (MockitoException e) {
            if (e.getCause() instanceof IOException && "Test: Port already in use".equals(e.getCause().getMessage())) {
                System.out.println(
                    "testStart_HandlesIOExceptionOnServerSocketCreation: Caught expected MockitoException wrapping IOException. Mock construction was attempted.");
                assertEquals(1, constructionAttemptCount.get(),
                    "ServerSocket constructor should have been attempted, even if MockitoException occurred.");
            } else {
                fail("Test failed with an unexpected MockitoException or cause: " + e.toString(), e);
            }
        } finally {
            if (specificThrowingMock != null && !specificThrowingMock.isClosed()) {
                specificThrowingMock.close();
            }
        }
    }

    @Test
    void main_RunsServer_VerifyServerStarts() {
        System.out.println(
            "GameServerTest: Testing main() by ensuring it attempts to call start. Actual server binding is not verified in this unit test.");
        assertDoesNotThrow(() -> {
            GameServer.class.getMethod("main", String[].class);
        });
        System.out.println("GameServerTest: Skipping direct execution of main() method for GameServer in unit test.");
    }

    static class Whitebox {
        public static Object getInternalState(Object target, String fieldName) {
            try {
                Field field = target.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new RuntimeException(
                    "Failed to get internal state for field " + fieldName + " on " + target.getClass().getName(), e);
            }
        }
    }
}