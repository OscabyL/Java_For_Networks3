package io.github.oscabyl.tp5.multithread;

import io.github.oscabyl.tp5.common.EchoSession;
import io.github.oscabyl.tp5.common.ServerConnections;
import io.github.oscabyl.tp5.common.ServerStatistics;

import java.net.Socket;

/** Runs one numbered Echo session on its own thread. */
final class ConnectionThread extends Thread {
    private final Socket socket;
    private final int clientId;
    private final ServerConnections connections;
    private final ServerStatistics statistics;

    ConnectionThread(Socket socket, int clientId, ServerConnections connections, ServerStatistics statistics) {
        super("ClientHandler-" + clientId);
        this.socket = socket;
        this.clientId = clientId;
        this.connections = connections;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        connections.handle(socket, () -> new EchoSession(socket).serveNumberedClient(clientId, "", statistics));
    }
}
