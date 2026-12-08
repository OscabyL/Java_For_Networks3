package io.github.oscabyl.tp5.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/** Swing client for the lab's UTF-8 TCP Echo servers. */
public final class GUIClient extends JPanel {
    @java.io.Serial
    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;
    private static final int CONNECT_TIMEOUT_MS = 5_000;

    private final JTextField addressField = new JTextField(16);
    private final JTextField portField = new JTextField(5);
    private final JTextField messageField = new JTextField();
    private final JTextArea transcript = new JTextArea(14, 52);
    private final JLabel status = new JLabel();
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final JButton sendButton = new JButton("Send");

    // The current connection and all Swing components belong to the event dispatch thread.
    private transient Connection connection;

    GUIClient(String host, int port) {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        addressField.setName("address");
        addressField.setText(host);
        portField.setName("port");
        portField.setText(Integer.toString(port));
        messageField.setName("message");
        transcript.setName("transcript");
        transcript.getAccessibleContext().setAccessibleName("Server responses");
        transcript.setEditable(false);
        status.setName("status");

        JPanel settings = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        JLabel addressLabel = new JLabel("Server address");
        addressLabel.setLabelFor(addressField);
        settings.add(addressLabel);
        settings.add(addressField);
        JLabel portLabel = new JLabel("Port");
        portLabel.setLabelFor(portField);
        settings.add(portLabel);
        settings.add(portField);
        settings.add(connectButton);
        settings.add(disconnectButton);
        add(settings, BorderLayout.NORTH);
        add(new JScrollPane(transcript), BorderLayout.CENTER);

        JPanel input = new JPanel(new BorderLayout(6, 0));
        JLabel messageLabel = new JLabel("Message");
        messageLabel.setLabelFor(messageField);
        input.add(messageLabel, BorderLayout.WEST);
        input.add(messageField, BorderLayout.CENTER);
        input.add(sendButton, BorderLayout.EAST);

        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.add(input, BorderLayout.NORTH);
        footer.add(status, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        connectButton.addActionListener(event -> connect());
        disconnectButton.addActionListener(event -> disconnect());
        sendButton.addActionListener(event -> send());
        messageField.addActionListener(event -> send());
        updateControls("Disconnected", false);
    }

    private void connect() {
        try {
            String host = requireHost(addressField.getText());
            int port = parsePort(portField.getText());
            connection = new Connection(host, port);
            updateControls("Connecting to " + host + ":" + port, false);
            connection.start();
        } catch (IllegalArgumentException e) {
            updateControls("Disconnected", false);
            appendLine(e.getMessage());
        }
    }

    private void disconnect() {
        if (connection != null) {
            Connection previous = connection;
            connection = null;
            updateControls("Disconnected", false);
            Thread.startVirtualThread(() -> previous.finish("Disconnected."));
        }
    }

    private void send() {
        if (!sendButton.isEnabled()) {
            return;
        }
        String message = messageField.getText();
        if (connection.messages.offer(message)) {
            appendLine("You: " + message);
            messageField.setText("");
        } else {
            appendLine("The send queue is full. Try again in a moment.");
        }
    }

    private void appendLine(String line) {
        transcript.append(line + "\n");
        transcript.setCaretPosition(transcript.getDocument().getLength());
    }

    private void updateControls(String text, boolean connected) {
        boolean idle = connection == null;
        status.setText(text);
        addressField.setEnabled(idle);
        portField.setEnabled(idle);
        connectButton.setEnabled(idle);
        disconnectButton.setEnabled(!idle);
        messageField.setEnabled(connected);
        sendButton.setEnabled(connected);
    }

    private static String requireHost(String input) {
        String host = input.strip();
        if (host.isEmpty()) {
            throw new IllegalArgumentException("Enter a server address.");
        }
        return host;
    }

    private static int parsePort(String input) {
        int port;
        try {
            port = Integer.parseInt(input.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port must be an integer from 1 to 65535.", e);
        }
        if (port < 1 || port > 65_535) {
            throw new IllegalArgumentException("Port must be an integer from 1 to 65535.");
        }
        return port;
    }

    /**
     * Opens the client window, optionally with a preset server address and port.
     *
     * @param args optional host and port, in that order
     */
    public static void main(String[] args) {
        try {
            if (args.length > 2) {
                throw new IllegalArgumentException("Expected up to two arguments.");
            }
            String host = args.length > 0 ? requireHost(args[0]) : DEFAULT_HOST;
            int port = args.length > 1 ? parsePort(args[1]) : DEFAULT_PORT;
            SwingUtilities.invokeLater(() -> showWindow(host, port));
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println("Usage: java -jar tp5.jar gui [host] [port]");
        }
    }

    private static void showWindow(String host, int port) {
        GUIClient client = new GUIClient(host, port);
        JFrame window = new JFrame("TP5 TCP Echo Client");
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                client.disconnect();
            }
        });
        window.setContentPane(client);
        window.pack();
        window.setLocationByPlatform(true);
        window.setVisible(true);
    }

    /** Owns one socket and runs its reader and writer independently of Swing. */
    private final class Connection {
        private final String host;
        private final int port;
        private final Socket socket = new Socket();
        private final BlockingQueue<String> messages = new ArrayBlockingQueue<>(64);
        private final AtomicBoolean finished = new AtomicBoolean();
        private volatile Thread writerThread;

        private Connection(String host, int port) {
            this.host = host;
            this.port = port;
        }

        private void start() {
            Thread.startVirtualThread(this::readReplies);
        }

        private void readReplies() {
            try {
                socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                Thread writerWorker = Thread.ofVirtual().unstarted(() -> writeMessages(writer));
                writerThread = writerWorker;
                writerWorker.start();

                updateIfCurrent(() -> updateControls("Connected to " + host + ":" + port, true));
                String line;
                while ((line = reader.readLine()) != null) {
                    String response = line;
                    updateIfCurrent(() -> appendLine("Server: " + response));
                }
                finish("Server closed the connection.");
            } catch (IOException e) {
                finish("Connection error: " + e.getMessage());
            }
        }

        private void writeMessages(BufferedWriter writer) {
            try {
                while (!finished.get()) {
                    writer.write(messages.take());
                    writer.newLine();
                    writer.flush();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                finish("Send error: " + e.getMessage());
            }
        }

        private void finish(String reason) {
            if (!finished.compareAndSet(false, true)) {
                return;
            }

            try {
                socket.close();
            } catch (IOException e) {
                updateIfCurrent(() -> appendLine("Error closing connection: " + e.getMessage()));
            }
            Thread writer = writerThread;
            if (writer != null) {
                writer.interrupt();
            }
            updateIfCurrent(() -> {
                connection = null;
                updateControls("Disconnected", false);
                appendLine(reason);
            });
        }

        private void updateIfCurrent(Runnable action) {
            SwingUtilities.invokeLater(() -> {
                if (connection == this) {
                    action.run();
                }
            });
        }
    }
}
