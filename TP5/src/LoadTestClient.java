import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Load test client for the TCP server.
 * Automatically creates multiple clients and sends many messages.
 */
public class LoadTestClient {

    private final String host;
    private final int port;
    private final int numberOfClients;
    private final int messagesPerClient;

    // Count the clients that complete the test successfully.
    private final AtomicInteger successfulClients =
            new AtomicInteger(0);

    /**
     * Initializes the load test parameters.
     *
     * @param host the server address
     * @param port the server port
     * @param numberOfClients the number of clients
     * @param messagesPerClient the number of messages per client
     */
    public LoadTestClient(
            String host,
            int port,
            int numberOfClients,
            int messagesPerClient
    ) {

        if (port < 1 || port > 65535
                || numberOfClients < 1
                || messagesPerClient < 1) {

            throw new IllegalArgumentException("Invalid parameters.");
        }

        this.host = host;
        this.port = port;
        this.numberOfClients = numberOfClients;
        this.messagesPerClient = messagesPerClient;
    }

    /**
     * Simulates one client communicating with the server.
     *
     * @param clientNumber the client number used in the test
     */
    private void runClient(int clientNumber) {

        try (
                Socket socket = new Socket(host, port);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter writer = new PrintWriter(
                        new OutputStreamWriter(
                                socket.getOutputStream(),
                                StandardCharsets.UTF_8
                        ),
                        true
                )
        ) {

            // Set a read timeout to avoid waiting indefinitely.
            socket.setSoTimeout(60000);

            // Read the welcome message from the server first.
            String welcome = reader.readLine();

            if (welcome == null) {
                throw new IOException("No welcome message.");
            }

            // Send the specified number of messages.
            for (int i = 1; i <= messagesPerClient; i++) {

                String message =
                        "Client-" + clientNumber
                                + " Message-" + i;

                writer.println(message);

                if (writer.checkError()) {
                    throw new IOException("Failed to send message.");
                }

                // Receive and check the echo response.
                String response = reader.readLine();

                if (response == null
                        || !response.endsWith(": " + message)) {

                    throw new IOException("Invalid echo response.");
                }
            }

            // All messages have been sent and received successfully.
            successfulClients.incrementAndGet();

            // The try-with-resources statement closes the socket automatically.

        } catch (IOException e) {

            System.err.println(
                    "Client " + clientNumber
                            + " error: " + e.getMessage()
            );
        }
    }

    /**
     * Starts multiple client threads and waits for the test to finish.
     *
     * @throws InterruptedException if the main thread is interrupted
     */
    public void start() throws InterruptedException {

        successfulClients.set(0);

        List<Thread> threads = new ArrayList<>();

        // Allow clients to start as close together as possible.
        CountDownLatch startSignal = new CountDownLatch(1);

        System.out.println("=== Load Test Started ===");

        System.out.println(
                "Number of clients: " + numberOfClients
        );

        System.out.println(
                "Messages per client: " + messagesPerClient
        );

        long expectedMessages =
                (long) numberOfClients * messagesPerClient;

        System.out.println(
                "Expected total messages: " + expectedMessages
        );

        // Create the specified number of client threads.
        for (int i = 1; i <= numberOfClients; i++) {

            final int clientNumber = i;

            Thread thread = new Thread(() -> {

                try {

                    // Wait for the common start signal.
                    startSignal.await();

                    runClient(clientNumber);

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }

            }, "LoadClient-" + clientNumber);

            threads.add(thread);

            thread.start();
        }

        // Record the start time of the test.
        long startTime = System.nanoTime();

        // Allow all clients to start.
        startSignal.countDown();

        // Wait for all client threads to finish.
        for (Thread thread : threads) {

            thread.join();
        }

        long endTime = System.nanoTime();

        long duration = (endTime - startTime) / 1_000_000;

        System.out.println("=== Load Test Finished ===");

        System.out.println(
                "Successful clients: "
                        + successfulClients.get()
                        + "/" + numberOfClients
        );

        System.out.println(
                "Expected total messages: " + expectedMessages
        );

        System.out.println(
                "Test duration: " + duration + " ms"
        );
    }

    /**
     * Program entry point.
     *
     * @param args optional arguments: host port N M
     */
    public static void main(String[] args) {

        String host = "localhost";
        int port = 8080;

        int numberOfClients = 50;
        int messagesPerClient = 1000;

        try {

            if (args.length > 0) {
                host = args[0];
            }

            if (args.length > 1) {
                port = Integer.parseInt(args[1]);
            }

            if (args.length > 2) {
                numberOfClients = Integer.parseInt(args[2]);
            }

            if (args.length > 3) {
                messagesPerClient = Integer.parseInt(args[3]);
            }

            LoadTestClient test = new LoadTestClient(
                    host,
                    port,
                    numberOfClients,
                    messagesPerClient
            );

            test.start();

        } catch (IllegalArgumentException e) {

            System.err.println(
                    "Usage: java LoadTestClient [host] [port] [N] [M]"
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }
}