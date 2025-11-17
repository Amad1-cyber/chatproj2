package org.example;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.sound.sampled.*;
import javax.swing.*;
import javax.swing.event.HyperlinkEvent;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import javax.imageio.ImageIO;

public class OthmanEnterpriseChatroom {

    private JFrame frame;
    private JEditorPane chatPane;     // HTML for clickable links
    private JTextField inputField;
    private JButton sendButton;
    private WebSocketClient client;

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OthmanEnterpriseChatroom().start());
    }

    private void start() {
        buildUI();
        initializeWebSocket();
    }

    private void buildUI() {
        frame = new JFrame("Othman Enterprise Chatroom");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);

        chatPane = new JEditorPane();
        chatPane.setContentType("text/html");
        chatPane.setEditable(false);
        chatPane.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                try { Desktop.getDesktop().browse(e.getURL().toURI()); }
                catch (Exception ex) { ex.printStackTrace(); }
            }
        });

        JScrollPane chatScroll = new JScrollPane(chatPane);

        inputField = new JTextField();
        sendButton = new JButton("Send");

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);

        frame.setLayout(new BorderLayout());
        frame.add(chatScroll, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);
        frame.setVisible(true);

        // Paste images via clipboard
        inputField.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(DataFlavor.imageFlavor);
            }
            @Override
            public boolean importData(TransferSupport support) {
                try {
                    if (support.isDataFlavorSupported(DataFlavor.imageFlavor)) {
                        BufferedImage img = (BufferedImage) support.getTransferable().getTransferData(DataFlavor.imageFlavor);
                        sendImage(img);
                        appendHtmlMessage(stamp("Me", "[Image sent]"));
                        playSound("/sounds/send.wav");
                        return true;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return false;
            }
        });

        sendButton.addActionListener(e -> sendText());
        inputField.addActionListener(e -> sendText());
    }

    private void initializeWebSocket() {
        try {
            // Local: ws://localhost:8080/ws
            // Render: wss://chatproj2.onrender.com/ws
            String url = System.getenv().getOrDefault("WS_URL", "ws://localhost:8080/ws");
            client = new WebSocketClient(new URI(url)) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    appendHtmlMessage(stamp("System", "Connected to " + url));
                }
                @Override
                public void onMessage(String message) {
                    appendHtmlMessage(linkify(message));
                    playSound("/sounds/receive.wav");
                }
                @Override
                public void onMessage(ByteBuffer bytes) {
                    // Display images received
                    try {
                        byte[] arr = new byte[bytes.remaining()];
                        bytes.get(arr);
                        Image img = Toolkit.getDefaultToolkit().createImage(arr);
                        ImageIcon icon = new ImageIcon(img);
                        appendHtmlImage(icon);
                        playSound("/sounds/receive.wav");
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                @Override
                public void onClose(int code, String reason, boolean remote) {
                    appendHtmlMessage(stamp("System", "Disconnected: " + reason));
                }
                @Override
                public void onError(Exception ex) {
                    appendHtmlMessage(stamp("System", "Error: " + ex.getMessage()));
                    ex.printStackTrace();
                }
            };
            client.connect();

        } catch (Exception e) {
            appendHtmlMessage(stamp("System", "Connect error: " + e.getMessage()));
            e.printStackTrace();
        }
    }

    private void sendText() {
        String text = inputField.getText().trim();
        if (text.isEmpty() || client == null || !client.isOpen()) return;

        String stamped = stamp("Me", text);
        client.send(text);
        appendHtmlMessage(linkify(stamped));
        playSound("/sounds/send.wav");
        inputField.setText("");
    }

    private void sendImage(BufferedImage img) {
        if (client == null || !client.isOpen()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", baos);
            baos.flush();
            byte[] bytes = baos.toByteArray();
            client.send(bytes);
        } catch (Exception e) {
            appendHtmlMessage(stamp("System", "Failed to send image: " + e.getMessage()));
            e.printStackTrace();
        }
    }

    private String stamp(String who, String text) {
        return "[" + ZonedDateTime.now().format(TS) + "] " + who + ": " + text;
    }

    private String linkify(String text) {
        return text.replaceAll("(https?://\\S+)", "<a href=\"$1\">$1</a>");
    }

    private void appendHtmlMessage(String text) {
        SwingUtilities.invokeLater(() -> {
            String current = chatPane.getText();
            String block = "<div style='font-family:Segoe UI, sans-serif;'>" + escapeHtml(text) + "</div>";
            chatPane.setText(current + block);
            chatPane.setCaretPosition(chatPane.getDocument().getLength());
        });
    }

    private void appendHtmlImage(ImageIcon icon) {
        SwingUtilities.invokeLater(() -> {
            JLabel label = new JLabel(icon);
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.add(label, BorderLayout.WEST);

            // Render as HTML append by embedding data URL if desired. For simplicity, show a dialog:
            JOptionPane.showMessageDialog(frame, label, "Image received", JOptionPane.PLAIN_MESSAGE);
        });
    }

    private String escapeHtml(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }

    private void playSound(String resource) {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(getClass().getResource(resource))) {
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            clip.start();
        } catch (Exception e) {
            // Non-fatal if sound missing
        }
    }
}