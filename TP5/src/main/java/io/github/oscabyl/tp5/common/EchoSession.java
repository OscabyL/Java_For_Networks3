package io.github.oscabyl.tp5.common;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.function.Consumer;

/** Exchanges the original line-based UTF-8 messages on one accepted TCP socket. */
public final class EchoSession {
    private final Socket socket;

    public EchoSession(Socket socket) {
        this.socket = socket;
    }

    /**
     * Reads and echoes lines until the client disconnects or sends a quit command.
     *
     * @param welcome the optional greeting before the first message
     * @param onMessage action for each ordinary message
     * @throws IOException if a message cannot be read or sent
     */
    public void serve(String welcome, Consumer<String> onMessage) throws IOException {
        // ServerConnections owns the socket and closes its underlying streams.
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

        if (welcome != null) {
            writeLine(writer, welcome);
        }

        String clientIP = socket.getInetAddress().getHostAddress();
        String message;
        while ((message = reader.readLine()) != null) {
            if ("quit".equals(message) || "/quit".equals(message)) {
                break;
            }
            onMessage.accept(message);
            writeLine(writer, clientIP + ": " + message);
        }
    }

    /** Runs a numbered session and records the shared counters for its server. */
    public void serveNumberedClient(int clientId, String workerDescription, ServerStatistics statistics) {
        statistics.clientConnected();
        try {
            System.out.println("[" + LocalDateTime.now() + "] Client " + clientId
                    + " connected: " + socket.getInetAddress().getHostAddress() + workerDescription);
            serve("Welcome! Your client ID is " + clientId, message -> statistics.messageReceived());
        } catch (IOException e) {
            if (!socket.isClosed()) {
                System.err.println("Client " + clientId + " error: " + e.getMessage());
            }
        } finally {
            System.out.println("[" + LocalDateTime.now() + "] Client " + clientId + " disconnected.");
            statistics.clientDisconnected();
        }
    }

    private static void writeLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.newLine();
        writer.flush();
    }
}
