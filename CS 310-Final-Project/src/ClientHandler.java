import java.io.*;
import java.net.*;
import java.util.Random;
import java.util.function.*;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final BiConsumer<String, ClientHandler> broadcastFunction;
    private final Consumer<ClientHandler> removeFunction;
    private final TriConsumer<String, String, ClientHandler> privateMessageFunction;

    private PrintWriter output;
    private BufferedReader input;
    private String username;

    public ClientHandler(Socket socket,
                         BiConsumer<String, ClientHandler> broadcastFunction,
                         Consumer<ClientHandler> removeFunction,
                         TriConsumer<String, String, ClientHandler> privateMessageFunction) {
        this.socket = socket;
        this.broadcastFunction = broadcastFunction;
        this.removeFunction = removeFunction;
        this.privateMessageFunction = privateMessageFunction;
    }

    public Socket getSocket() {
        return socket;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public void run() {
        try {
            input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            output = new PrintWriter(socket.getOutputStream(), true);

            output.println("Welcome to the Chat Server!");
            output.println("Please enter a username: ");
            username = input.readLine();

            if (username == null || username.isBlank()) {
                username = "User" + new Random().nextInt(1000);
            }

            output.println("Hello, " + username + "! You can now chat.");
            broadcastFunction.accept("** " + username + " has joined the chat. **", this);
            System.out.println(username + " connected.");

            String message;
            while ((message = input.readLine()) != null) {
                if (message.equalsIgnoreCase("exit")) break;

                if (message.startsWith("/msg ")) {
                    // Private message format: /msg username message
                    String[] parts = message.split(" ", 3);
                    if (parts.length < 3) {
                        output.println("Usage: /msg <username> <message>");
                    } else {
                        privateMessageFunction.accept(parts[1], parts[2], this);
                    }
                } else {
                    System.out.println("[" + username + "]: " + message);
                    broadcastFunction.accept("[" + username + "]: " + message, this);
                }
            }
        } catch (IOException e) {
            System.out.println("Error with client " + socket + ": " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    private void cleanup() {
        removeFunction.accept(this);
        try {
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void sendMessage(String message) {
        if (output != null) output.println(message);
    }

    // Custom functional interface for 3-argument lambda
    @FunctionalInterface
    public static interface TriConsumer<A, B, C> {
        void accept(A a, B b, C c);
    }
}
