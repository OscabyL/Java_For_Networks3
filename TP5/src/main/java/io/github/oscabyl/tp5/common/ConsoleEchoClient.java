package io.github.oscabyl.tp5.common;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Runs the interactive, line-based TCP echo protocol. */
public final class ConsoleEchoClient {
    private final String host;
    private final int port;
    private final boolean readsWelcome;

    public ConsoleEchoClient(String host, int port, boolean readsWelcome) {
        if (host == null || host.isBlank() || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Expected a host and a port between 1 and 65535.");
        }
        this.host = host;
        this.port = port;
        this.readsWelcome = readsWelcome;
    }

    /** Exchanges messages until the user quits, input ends, or the server disconnects. */
    public void start() {
        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 5_000);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            System.out.println("Connected to server: " + host + ":" + port);
            if (readsWelcome && !displayReply(reader.readLine(), "")) {
                return;
            }
            System.out.println("Type quit or /quit to disconnect.");
            communicate(keyboard, reader, writer);
        } catch (IOException e) {
            System.err.println("Communication error: " + e.getMessage());
        } finally {
            System.out.println("Client disconnected.");
        }
    }

    private void communicate(BufferedReader keyboard, BufferedReader reader, PrintWriter writer)
            throws IOException {
        while (true) {
            System.out.print("Enter message: ");
            String message = keyboard.readLine();
            if (message == null) {
                return;
            }

            boolean quit = "quit".equals(message) || "/quit".equals(message);
            writer.println(quit ? "quit" : message);
            if (writer.checkError()) {
                throw new IOException("Failed to send message.");
            }
            if (quit || !displayReply(reader.readLine(), "Server response: ")) {
                return;
            }
        }
    }

    private boolean displayReply(String reply, String prefix) {
        if (reply == null) {
            System.out.println("Server closed the connection.");
            return false;
        }
        System.out.println(prefix + reply);
        return true;
    }
}
