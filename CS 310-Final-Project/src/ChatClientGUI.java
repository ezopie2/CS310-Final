import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ChatClientGUI extends JFrame {
    private final JTextArea chatArea;
    private final JTextField inputField;
    private final JTextField hostField;
    private final JTextField portField;
    private final JTextField usernameField;
    private final JButton connectButton;
    private final JButton sendButton;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread listenerThread;

    public ChatClientGUI() {
        super("Chat Client GUI");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(600, 400);
        setLayout(new BorderLayout());

        // Top panel for connection info
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        hostField = new JTextField("localhost", 10);
        portField = new JTextField("12345", 6);
        usernameField = new JTextField("", 10);
        connectButton = new JButton("Connect");

        topPanel.add(new JLabel("Host:"));
        topPanel.add(hostField);
        topPanel.add(new JLabel("Port:"));
        topPanel.add(portField);
        topPanel.add(new JLabel("Username:"));
        topPanel.add(usernameField);
        topPanel.add(connectButton);
        add(topPanel, BorderLayout.NORTH);

        // Center for chat display
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(chatArea);
        add(scrollPane, BorderLayout.CENTER);

        // Bottom for text input
        JPanel bottomPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        sendButton = new JButton("Send");
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // Action listeners
        connectButton.addActionListener(e -> {
            if (socket == null || socket.isClosed()) {
                connect();
            } else {
                disconnect();
            }
        });

        sendButton.addActionListener(e -> sendMessageFromField());
        inputField.addActionListener(e -> sendMessageFromField());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });

        setVisible(true);
    }

    private void connect() {
        String host = hostField.getText().trim();
        int port = Integer.parseInt(portField.getText().trim());
        String username = usernameField.getText().trim();

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a username before connecting.");
            return;
        }

        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // 🔥 NEW FIX: Wait for server prompt "Enter username:"
            String prompt = in.readLine();
            if (prompt != null) {
                chatArea.append(prompt + "\n");
            }

            // 🔥 Send username AFTER receiving the prompt
            out.println(username);

            // Start background listener
            listenerThread = new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        final String msg = line;
                        SwingUtilities.invokeLater(() -> chatArea.append(msg + "\n"));
                    }
                } catch (IOException ex) {
                    SwingUtilities.invokeLater(() ->
                            chatArea.append("Disconnected from server.\n")
                    );
                } finally {
                    disconnect();
                }
            });
            listenerThread.start();

            chatArea.append("Connected as: " + username + "\n");
            connectButton.setText("Disconnect");

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not connect: " + ex.getMessage());
        }
    }

    private void disconnect() {
        try {
            if (out != null) {
                out.println("exit");
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        } finally {
            socket = null;
            out = null;
            in = null;
            connectButton.setText("Connect");
        }
    }

        private void sendMessageFromField() {
            String text = inputField.getText().trim();
            if (text.isEmpty() || out == null) return;
            out.println(text);
            inputField.setText("");
        } 
    
    }