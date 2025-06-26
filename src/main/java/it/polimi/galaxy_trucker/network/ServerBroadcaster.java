package it.polimi.galaxy_trucker.network;

import java.io.PrintWriter;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The ServerBroadcaster class is a utility class designed to manage and broadcast messages to a set
 * of connected clients. It maintains a synchronized set of client output streams and provides
 * methods to register, unregister, and send messages to all connected clients.
 *
 * This class is thread-safe, ensuring that updates to the client list and broadcasting messages
 * can be safely performed in a concurrent environment.
 */
public class ServerBroadcaster {
    private static Set<PrintWriter> clients = Collections.synchronizedSet(new HashSet<>());

    public static void register(PrintWriter out) {
        clients.add(out);
    }

    public static void unregister(PrintWriter out) {
        clients.remove(out);
    }

    public static void broadcast(String message) {
        synchronized (clients) {
            for (PrintWriter out : clients) {
                out.println(message);
            }
        }
    }
}