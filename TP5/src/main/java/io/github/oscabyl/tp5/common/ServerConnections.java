package io.github.oscabyl.tp5.common;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Owns the listener and tracks accepted sockets until their handlers finish.
 * Each server decides where to run its handlers.
 */
public final class ServerConnections implements AutoCloseable {
    private final int requestedPort;
    private final int backlog;
    private final String threadName;
    private final Set<Socket> clients = new HashSet<>();
    private final CountDownLatch stopped = new CountDownLatch(1);
    private ServerSocket listener;
    private boolean forceClosing;
    private boolean acceptFinished;

    public ServerConnections(int port, int backlog, String threadName) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }
        this.requestedPort = port;
        this.backlog = backlog;
        this.threadName = threadName;
    }

    /** Binds the listener before starting the accept loop. */
    public synchronized void start(Consumer<Socket> dispatch, Runnable afterAccept) throws IOException {
        if (listener != null || forceClosing) {
            throw new IllegalStateException("Start requires a new server.");
        }
        listener = new ServerSocket(requestedPort, backlog);
        new Thread(() -> acceptClients(listener, dispatch, afterAccept), threadName).start();
    }

    /** Returns the actual port after binding, or the requested port before binding. */
    public synchronized int getPort() {
        return listener == null ? requestedPort : listener.getLocalPort();
    }

    /** Closes the listener while allowing accepted clients to finish. */
    public synchronized void stopAccepting() throws IOException {
        if (listener != null) {
            listener.close();
        }
    }

    /** Waits for the listener and all client handlers to finish. */
    public boolean awaitStopped(long timeout, TimeUnit unit) throws InterruptedException {
        return stopped.await(timeout, unit);
    }

    /** Runs a client handler and releases its socket, even when the handler fails. */
    public void handle(Socket client, Runnable task) {
        try (client) {
            if (!client.isClosed()) {
                task.run();
            }
        } catch (IOException e) {
            System.err.println("Error closing client socket: " + e.getMessage());
        } finally {
            synchronized (this) {
                clients.remove(client);
                signalStopped();
            }
        }
    }

    /** Closes the listener and every accepted socket, including queued connections. */
    @Override
    public void close() {
        synchronized (this) {
            forceClosing = true;
            if (listener == null) {
                stopped.countDown();
            } else {
                closeResource(listener);
            }
            clients.forEach(ServerConnections::closeResource);
        }
        try {
            if (!awaitStopped(5, TimeUnit.SECONDS)) {
                System.err.println("Server cleanup is still in progress.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Parses a console port, where an explicit nonzero port is required. */
    public static int parsePort(String argument) {
        int port = Integer.parseInt(argument);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }
        return port;
    }

    private void acceptClients(ServerSocket serverSocket, Consumer<Socket> dispatch, Runnable afterAccept) {
        try {
            while (true) {
                Socket client = serverSocket.accept();
                if (register(client)) {
                    dispatch.accept(client);
                }
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                System.err.println("Server error: " + e.getMessage());
            }
        } finally {
            closeResource(serverSocket);
            try {
                afterAccept.run();
            } finally {
                synchronized (this) {
                    acceptFinished = true;
                    signalStopped();
                }
            }
        }
    }

    private synchronized boolean register(Socket client) {
        if (forceClosing) {
            closeResource(client);
            return false;
        }
        clients.add(client);
        return true;
    }

    private void signalStopped() {
        if (acceptFinished && clients.isEmpty()) {
            stopped.countDown();
        }
    }

    private static void closeResource(java.io.Closeable resource) {
        try {
            resource.close();
        } catch (IOException e) {
            System.err.println("Error closing server resource: " + e.getMessage());
        }
    }
}
