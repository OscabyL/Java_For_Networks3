package io.github.oscabyl.tp5.loadtest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/** Sends a fixed number of echo requests per simulated TCP client. */
public class LoadTestClient {
    private final String host;
    private final int port;
    private final int numberOfClients;
    private final int messagesPerClient;
    private final AtomicInteger successfulClients = new AtomicInteger();

    public LoadTestClient(String host, int port, int numberOfClients, int messagesPerClient) {
        if (host == null || host.isBlank() || port < 1 || port > 65535
                || numberOfClients < 1 || messagesPerClient < 1) {
            throw new IllegalArgumentException("Invalid load test parameters.");
        }
        this.host = host;
        this.port = port;
        this.numberOfClients = numberOfClients;
        this.messagesPerClient = messagesPerClient;
    }

    /** Returns the number of clients that completed every echo exchange successfully. */
    public int getSuccessfulClients() {
        return successfulClients.get();
    }

    private void runClient(int clientNumber) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 5_000);
            socket.setSoTimeout(60_000);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            if (reader.readLine() == null) {
                throw new IOException("No welcome message.");
            }
            for (int i = 0; i < messagesPerClient; i++) {
                String message = "Client-" + clientNumber + " Message-" + (i + 1);
                writer.println(message);
                if (writer.checkError()) {
                    throw new IOException("Failed to send message.");
                }
                String response = reader.readLine();
                if (response == null || !response.endsWith(": " + message)) {
                    throw new IOException("Invalid echo response.");
                }
            }
            successfulClients.incrementAndGet();
        } catch (IOException e) {
            System.err.println("Client " + clientNumber + " error: " + e.getMessage());
        }
    }

    /**
     * Starts the simulated clients together and prints the results.
     *
     * @throws InterruptedException if interrupted while waiting for the clients
     */
    public void start() throws InterruptedException {
        successfulClients.set(0);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        long expectedMessages = (long) numberOfClients * messagesPerClient;

        System.out.println("=== Load Test Started ===");
        System.out.println("Number of clients: " + numberOfClients);
        System.out.println("Messages per client: " + messagesPerClient);
        System.out.println("Expected total messages: " + expectedMessages);

        for (int i = 0; i < numberOfClients; i++) {
            int clientNumber = i + 1;
            Thread thread = new Thread(() -> {
                try {
                    startSignal.await();
                    runClient(clientNumber);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "LoadClient-" + clientNumber);
            threads.add(thread);
            thread.start();
        }

        long startTime = System.nanoTime();
        startSignal.countDown();
        for (Thread thread : threads) {
            thread.join();
        }
        long duration = (System.nanoTime() - startTime) / 1_000_000;
        System.out.println("=== Load Test Finished ===");
        System.out.println("Successful clients: " + getSuccessfulClients() + "/" + numberOfClients);
        System.out.println("Expected total messages: " + expectedMessages);
        System.out.println("Test duration: " + duration + " ms");
    }

    /** Accepts optional arguments in the order host, port, clients, and messages per client. */
    public static void main(String[] args) {
        try {
            if (args.length > 4) {
                throw new IllegalArgumentException("Too many arguments.");
            }
            String host = args.length > 0 ? args[0] : "localhost";
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
            int clients = args.length > 2 ? Integer.parseInt(args[2]) : 50;
            int messages = args.length > 3 ? Integer.parseInt(args[3]) : 1000;
            new LoadTestClient(host, port, clients, messages).start();
        } catch (IllegalArgumentException e) {
            System.err.println("Usage: java -jar tp5.jar loadtest [host] [port] [clients] [messages]");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
