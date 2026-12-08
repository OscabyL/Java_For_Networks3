package io.github.oscabyl.tp5.threadpool;

import io.github.oscabyl.tp5.common.ServerConnections;
import io.github.oscabyl.tp5.common.ServerStatistics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Accepts TCP Echo connections and assigns them to a fixed-size thread pool. */
public class ThreadPoolTCPServer implements AutoCloseable {
    private static final int DEFAULT_PORT = 8080;
    private static final int DEFAULT_POOL_SIZE = 3;
    private static final int BACKLOG = 1024;

    private final ServerConnections connections;
    private final ServerStatistics statistics = new ServerStatistics();
    private final ExecutorService threadPool;
    private final int poolSize;
    private int nextClientId;

    /**
     * Creates a pool server on the given port, or on an available port when given zero.
     *
     * @param port the listening port
     * @param poolSize the number of worker threads
     */
    public ThreadPoolTCPServer(int port, int poolSize) {
        if (poolSize < 1) {
            throw new IllegalArgumentException("Pool size must be positive.");
        }
        this.poolSize = poolSize;
        connections = new ServerConnections(port, BACKLOG, "Pool-Server-Accept");
        threadPool = Executors.newFixedThreadPool(poolSize);
    }

    /** Binds the listener and starts accepting clients in the background. */
    public void start() throws IOException {
        connections.start(socket -> {
            int clientId = ++nextClientId;
            System.out.println("Accepted connection from Client " + clientId);
            // The task waits in the pool queue if all workers are busy.
            threadPool.execute(new ClientHandler(socket, clientId, connections, statistics));
        }, this::finishWorkers);

        System.out.println("Thread Pool TCP Server listening on port " + getPort());
        System.out.println("Pool size: " + poolSize);
        System.out.println("Backlog: " + BACKLOG);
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

    /** Stops accepting new connections and lets running and queued clients finish. */
    public void stopAccepting() throws IOException {
        connections.stopAccepting();
    }

    /** Waits up to the supplied timeout for the listener and pool workers to finish. */
    public boolean awaitStopped(long timeout, TimeUnit unit) throws InterruptedException {
        return connections.awaitStopped(timeout, unit);
    }

    /** Stops the server immediately and disconnects running and queued clients. */
    @Override
    public void close() {
        connections.close();
    }

    /** Starts the console server and waits for the stop command and remaining clients. */
    public void launch() {
        try {
            start();
            System.out.println("Type stop to shut down the server.");

            // Capture the input stream before the console thread starts.
            BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            Thread console = new Thread(() -> waitForStop(keyboard), "Server-Console");
            console.setDaemon(true);
            console.start();

            awaitStopped(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } catch (InterruptedException e) {
            close();
            Thread.currentThread().interrupt();
        }
    }

    private void waitForStop(BufferedReader keyboard) {
        // Leave System.in open for the application.
        try {
            String command;
            while ((command = keyboard.readLine()) != null) {
                if ("stop".equalsIgnoreCase(command.trim())) {
                    System.out.println("Stop command received.");
                    System.out.println("Stopping new connections...");
                    stopAccepting();
                    return;
                }
            }
        } catch (IOException e) {
            System.err.println("Console error: " + e.getMessage());
        }
    }

    private void finishWorkers() {
        threadPool.shutdown();
        System.out.println("Waiting for existing clients to finish...");
        try {
            while (!threadPool.awaitTermination(5, TimeUnit.SECONDS)) {
                System.out.println("Still waiting for clients...");
            }
            statistics.printFinalStatistics(poolSize);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Shutdown wait interrupted.");
        }
    }

    /** Starts the console server. Optional arguments are the port and worker count. */
    public static void main(String[] args) {
        try {
            if (args.length > 2) {
                throw new IllegalArgumentException("Expected at most two arguments.");
            }
            int port = args.length == 0 ? DEFAULT_PORT : ServerConnections.parsePort(args[0]);
            int poolSize = args.length < 2 ? DEFAULT_POOL_SIZE : Integer.parseInt(args[1]);
            new ThreadPoolTCPServer(port, poolSize).launch();
        } catch (IllegalArgumentException e) {
            System.err.println("Usage: java -jar tp5.jar pool-server [port] [poolSize]");
            System.err.println(e.getMessage());
        }
    }
}
