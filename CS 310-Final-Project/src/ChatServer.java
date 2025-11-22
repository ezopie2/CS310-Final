import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;

public class ChatServer {
    private static final int PORT = 12345;
    private static final int MAX_CLIENTS = 10; // limit for semaphore
    private static final Set<ClientHandler> clientHandlers = new HashSet<>();
    private static final ReentrantLock lock = new ReentrantLock();
    private static final Semaphore connectionLimit = new Semaphore(MAX_CLIENTS);

    public static void main(String[] args) {
        System.out.println("Chat Server running on port " + PORT + "...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();

                if (connectionLimit.tryAcquire()) {
                    ClientHandler clientHandler = new ClientHandler(
                        socket, ChatServer::broadcastMessage,
                        ChatServer::removeClient, ChatServer::sendPrivateMessage
                    );
                    lock.lock();
                    try {
                        clientHandlers.add(clientHandler);
                    } finally {
                        lock.unlock();
                    }
                    new Thread(clientHandler).start();
                } else {
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    out.println("Server full. Try again later.");
                    socket.close();
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Broadcast message to all connected clients except sender
    public static void broadcastMessage(String message, ClientHandler sender) {
        lock.lock();
        try {
            for (ClientHandler client : clientHandlers) {
                if (client != sender) {
                    client.sendMessage(message);
                }
            }
        } finally {
            lock.unlock();
        }
    }

    // Send private message by username
    public static void sendPrivateMessage(String recipientUsername, String message, ClientHandler sender) {
        lock.lock();
        try {
            for (ClientHandler client : clientHandlers) {
                if (client.getUsername() != null && client.getUsername().equalsIgnoreCase(recipientUsername)) {
                    client.sendMessage("[Private from " + sender.getUsername() + "]: " + message);
                    sender.sendMessage("[Private to " + recipientUsername + "]: " + message);
                    return;
                }
            }
            sender.sendMessage("User '" + recipientUsername + "' not found.");
        } finally {
            lock.unlock();
        }
    }

    // Remove client from active list and release semaphore
    public static void removeClient(ClientHandler clientHandler) {
        lock.lock();
        try {
            clientHandlers.remove(clientHandler);
            if (clientHandler.getUsername() != null) {
                broadcastMessage("** " + clientHandler.getUsername() + " has left the chat. **", clientHandler);
                System.out.println(clientHandler.getUsername() + " disconnected: " + clientHandler.getSocket());
            } else {
                System.out.println("A client disconnected: " + clientHandler.getSocket());
            }
        } finally {
            lock.unlock();
            connectionLimit.release();
        }
    }
}
