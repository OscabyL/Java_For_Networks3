package io.github.oscabyl.tp5.multithread;

import io.github.oscabyl.tp5.common.ServerConnections;
import io.github.oscabyl.tp5.common.ServerStatistics;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** Accepts TCP Echo connections and starts one dedicated thread per client. */
public class MultithreadedTCPServer implements AutoCloseable {
    private static final int DEFAULT_PORT = 8080;
    private static final int BACKLOG = 1024;

    private final ServerConnections connections;
    private final ServerStatistics statistics = new ServerStatistics();
    private int nextClientId;

    /** Creates a server on the given port, or on an available port when given zero. */
    public MultithreadedTCPServer(int port) {
        connections = new ServerConnections(port, BACKLOG, "Multi-Server-Accept");
    }

    /** Creates a server on port 8080. */
    public MultithreadedTCPServer() {
        this(DEFAULT_PORT);
    }

    /** Binds the listener and starts accepting clients in the background. */
    public void start() throws IOException {
        connections.start(socket -> {
            int clientId = ++nextClientId;
            new ConnectionThread(socket, clientId, connections, statistics).start();
        }, () -> {});
        System.out.println(this);
        System.out.println("Server is waiting for clients...");
    }

    /** Returns the actual TCP port once the server starts. */
    public int getPort() {
        return connections.getPort();
    }

    /** Returns the number of clients currently being served. */
    public int getActiveClients() {
        return statistics.getActiveClients();
    }

    /** Returns the total number of ordinary messages received by this server. */
    public int getTotalMessages() {
        return statistics.getTotalMessages();
    }

    /** Waits up to the supplied timeout for the listener and clients to finish. */
    public boolean awaitStopped(long timeout, TimeUnit unit) throws InterruptedException {
        return connections.awaitStopped(timeout, unit);
    }

    /** Stops the server and disconnects all current clients. */
    @Override
    public void close() {
        connections.close();
    }

    @Override
    public String toString() {
        return "Multithreaded TCP Server listening on port " + getPort();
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

    /** Starts the console server. The optional argument is the TCP port. */
    public static void main(String[] args) {
        try {
            if (args.length > 1) {
                throw new IllegalArgumentException("Expected at most one argument.");
            }
            int port = args.length == 0 ? DEFAULT_PORT : ServerConnections.parsePort(args[0]);
            new MultithreadedTCPServer(port).launch();
        } catch (IllegalArgumentException e) {
            System.err.println("Usage: java -jar tp5.jar multi-server [port]");
            System.err.println(e.getMessage());
        }
    }
}
