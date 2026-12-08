package io.github.oscabyl.tp5.singlethread;

import io.github.oscabyl.tp5.common.EchoSession;
import io.github.oscabyl.tp5.common.ServerConnections;

import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

/** Handles one TCP Echo client at a time on the accept thread. */
public class TCPServer implements AutoCloseable {
    private static final int DEFAULT_PORT = 8080;
    private static final int BACKLOG = 50;

    private final ServerConnections connections;

    /** Creates a server on the given port, or on an available port when given zero. */
    public TCPServer(int port) {
        connections = new ServerConnections(port, BACKLOG, "Single-Server-Accept");
    }

    /** Creates a server on port 8080. */
    public TCPServer() {
        this(DEFAULT_PORT);
    }

    /** Binds the listener and starts handling clients in the background. */
    public void start() throws IOException {
        connections.start(socket -> connections.handle(socket, () -> handleClient(socket)), () -> {});
        System.out.println(this);
        System.out.println("Server is waiting for clients...");
    }

    /** Returns the actual TCP port once the server starts. */
    public int getPort() {
        return connections.getPort();
    }

    /** Waits up to the supplied timeout for the listener and client to finish. */
    public boolean awaitStopped(long timeout, TimeUnit unit) throws InterruptedException {
        return connections.awaitStopped(timeout, unit);
    }

    /** Stops the server and disconnects the current client. */
    @Override
    public void close() {
        connections.close();
    }

    @Override
    public String toString() {
        return "TCP Server listening on port " + getPort();
    }

    /** Starts the server and waits until it stops. */
    public void launch() {
        try {
            start();
            awaitStopped(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } catch (InterruptedException e) {
            close();
            Thread.currentThread().interrupt();
        }
    }

    private void handleClient(Socket socket) {
        String clientIP = socket.getInetAddress().getHostAddress();
        System.out.println("Client connected: " + clientIP);
        try {
            new EchoSession(socket).serve(null, message -> System.out.println("Received: " + message));
        } catch (IOException e) {
            if (!socket.isClosed()) {
                System.err.println("Client error: " + e.getMessage());
            }
        } finally {
            System.out.println("Client disconnected: " + clientIP);
            System.out.println("Server is waiting for clients...");
        }
    }

    /** Starts the console server. The optional argument is the TCP port. */
    public static void main(String[] args) {
        try {
            if (args.length > 1) {
                throw new IllegalArgumentException("Expected at most one argument.");
            }
            int port = args.length == 0 ? DEFAULT_PORT : ServerConnections.parsePort(args[0]);
            new TCPServer(port).launch();
        } catch (IllegalArgumentException e) {
            System.err.println("Usage: java -jar tp5.jar single-server [port]");
            System.err.println(e.getMessage());
        }
    }
}
