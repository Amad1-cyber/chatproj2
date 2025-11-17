package org.example;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.*;
import java.awt.*;
import java.net.URI;

public class ChatClient extends JFrame {

    private JTextArea chatArea;
    private JTextField inputField;
    private JComboBox<String> sectionSelector;
    private JButton sendButton;
    private WebSocketClient webSocketClient;
    private String userName;
    private Color userColor;

    public ChatClient() {
        initializeUI();
        initializeUser();
        initializeWebSocket();
        initializeListeners();
    }

    // UI setup
    private void initializeUI() {
        setTitle("🌍 Global Chat Client");
        setSize(500, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(chatArea);

        inputField = new JTextField();
        sendButton = new JButton("Send");

        sectionSelector = new JComboBox<>(new String[]{
                "#1 Jobs", "#2 Needs", "#3 Complaints", "#4 Small-Talk"
        });

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(sectionSelector, BorderLayout.NORTH);
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
    }

    // Prompt user for name and color
    private void initializeUser() {
        String firstName = JOptionPane.showInputDialog(this, "Enter First Name:");
        String lastName = JOptionPane.showInputDialog(this, "Enter Last Name:");
        userName = firstName + " " + lastName;
        userColor = JColorChooser.showDialog(this, "Choose Your Chat Color", Color.BLACK);
        appendSystemMessage("Welcome to the Global Chatroom, " + userName + "!");
    }

    // Connect to WebSocket server
    private void initializeWebSocket() {
        try {
            webSocketClient = new WebSocketClient(new URI("wss://chatproj2.onrender.com")) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    appendSystemMessage("Connected to server.");
                }

                @Override
                public void onMessage(String message) {
                    chatArea.append(message + "\n");
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    appendSystemMessage("Disconnected from server.");
                }

                @Override
                public void onError(Exception ex) {
                    appendSystemMessage("Error: " + ex.getMessage());
                }
            };
            webSocketClient.connect();
        } catch (Exception e) {
            appendSystemMessage("Connection failed: " + e.getMessage());
        }
    }

    // Send message on button click
    private void initializeListeners() {
        sendButton.addActionListener(e -> {
            String messageText = inputField.getText().trim();
            if (!messageText.isEmpty()) {
                String section = sectionSelector.getSelectedItem().toString();
                String time = java.time.LocalTime.now().withNano(0).toString();
                String hexColor = "#" + Integer.toHexString(userColor.getRGB()).substring(2);
                String formattedMessage = String.format("[%s] %s - %s: %s", time, section, userName, messageText);
                webSocketClient.send(formattedMessage);
                inputField.setText("");
            }
        });
    }

    // Display system messages
    private void appendSystemMessage(String msg) {
        chatArea.append("[System] " + msg + "\n");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClient().setVisible(true));
    }
}