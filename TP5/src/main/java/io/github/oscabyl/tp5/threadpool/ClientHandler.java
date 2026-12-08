package io.github.oscabyl.tp5.threadpool;

import io.github.oscabyl.tp5.common.EchoSession;
import io.github.oscabyl.tp5.common.ServerConnections;
import io.github.oscabyl.tp5.common.ServerStatistics;

import java.net.Socket;

/** Runs a numbered Echo session on whichever pool worker is available. */
final class ClientHandler implements Runnable {
    private final Socket socket;
    private final int clientId;
    private final ServerConnections connections;
    private final ServerStatistics statistics;

    ClientHandler(Socket socket, int clientId, ServerConnections connections, ServerStatistics statistics) {
        this.socket = socket;
        this.clientId = clientId;
        this.connections = connections;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        String workerDescription = ", handled by " + Thread.currentThread().getName();
        connections.handle(socket,
                () -> new EchoSession(socket).serveNumberedClient(clientId, workerDescription, statistics));
    }
}
