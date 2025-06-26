package it.polimi.galaxy_trucker.network;

import it.polimi.galaxy_trucker.controller.GameController;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * The GameServer class is responsible for starting and managing a game server.
 * It listens for client connections on a specified port, accepts incoming clients,
 * and assigns a dedicated handler thread to handle each client.
 *
 * This class uses a GameController instance to manage the game's state and logic
 * and coordinates interactions between the clients and the game controller.
 */
public class GameServer {
    private final GameController gameController;

    public GameServer() {
        this.gameController = new GameController();
    }

    public static void main(String[] args) {
        GameServer server = new GameServer();
        server.start(12345);
    }

    public void start(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server in ascolto sulla porta " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Nuovo client connesso: " + clientSocket);
                ClientHandler handler = new ClientHandler(clientSocket, gameController);
                Thread thread = new Thread(handler);
                thread.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}