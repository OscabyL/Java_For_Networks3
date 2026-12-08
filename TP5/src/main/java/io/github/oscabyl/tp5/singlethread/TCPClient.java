package io.github.oscabyl.tp5.singlethread;

import io.github.oscabyl.tp5.common.ConsoleEchoClient;

/** Console echo client for servers that wait for the first message. */
public class TCPClient {
    private final ConsoleEchoClient client;

    public TCPClient(String host, int port) {
        client = new ConsoleEchoClient(host, port, false);
    }

    /** Opens the connection and reads messages from the console. */
    public void start() {
        client.start();
    }

    /** Accepts an optional host and port in that order. */
    public static void main(String[] args) {
        try {
            if (args.length > 2) {
                throw new IllegalArgumentException("Too many arguments.");
            }
            String host = args.length > 0 ? args[0] : "localhost";
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
            new TCPClient(host, port).start();
        } catch (IllegalArgumentException e) {
            System.err.println("Usage: java -jar tp5.jar single-client [host] [port]");
        }
    }
}
