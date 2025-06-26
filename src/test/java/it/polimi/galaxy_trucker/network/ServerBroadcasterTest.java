package it.polimi.galaxy_trucker.network;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class ServerBroadcasterTest {
    @Mock
    private PrintWriter mockClient1;
    @Mock
    private PrintWriter mockClient2;
    private Set<PrintWriter> originalClientsSet;
    private Field clientsField;

    @BeforeEach
    void setUp() throws NoSuchFieldException, IllegalAccessException {
        clientsField = ServerBroadcaster.class.getDeclaredField("clients");
        clientsField.setAccessible(true);
        originalClientsSet = (Set<PrintWriter>) clientsField.get(null);
        clientsField.set(null, Collections.synchronizedSet(new HashSet<PrintWriter>()));
    }

    @AfterEach
    void tearDown() throws NoSuchFieldException, IllegalAccessException {
        clientsField.set(null, originalClientsSet);
    }

    @Test
    void testRegisterClient() {
        ServerBroadcaster.register(mockClient1);
        String message = "Hello Test";
        ServerBroadcaster.broadcast(message);
        verify(mockClient1).println(message);
    }

    @Test
    void testUnregisterClient() {
        ServerBroadcaster.register(mockClient1);
        ServerBroadcaster.register(mockClient2);
        ServerBroadcaster.unregister(mockClient1);
        String message = "Test Message";
        ServerBroadcaster.broadcast(message);
        verify(mockClient1, never()).println(message);
        verify(mockClient2).println(message);
    }

    @Test
    void testBroadcastToMultipleClients() {
        ServerBroadcaster.register(mockClient1);
        ServerBroadcaster.register(mockClient2);
        String message = "Broadcast to all";
        ServerBroadcaster.broadcast(message);
        verify(mockClient1).println(message);
        verify(mockClient2).println(message);
    }

    @Test
    void testBroadcastToNoClients() {
        String message = "No one to hear this";
        ServerBroadcaster.broadcast(message);
    }

    @Test
    void testUnregisterNonExistentClient() {
        ServerBroadcaster.register(mockClient1);
        ServerBroadcaster.unregister(mockClient2);
        String message = "Test after unregistering non-existent";
        ServerBroadcaster.broadcast(message);
        verify(mockClient1).println(message);
        verify(mockClient2, never()).println(message);
    }
}