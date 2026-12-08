import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multithreaded TCP server.
 * The main thread accepts connections, and each client is handled by a separate thread.
 */
public class MultithreadedTCPServer {

    private static final int DEFAULT_PORT = 8080;

    private final int port;

    // Client IDs are assigned by the main thread.
    private int nextClientId = 0;

    // Use AtomicInteger to make the counters thread-safe.
    private static final AtomicInteger activeClients =
            new AtomicInteger(0);

    private static final AtomicInteger totalMessages =
            new AtomicInteger(0);

    // Step 15: Record the maximum observed thread count.
    private static int peakThreads = 0;

    // Step 15: Record the maximum observed heap memory usage.
    private static long peakMemory = 0;

    /**
     * Creates a server on the specified port.
     *
     * @param port the port on which the server listens
     */
    public MultithreadedTCPServer(int port) {

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.port = port;
    }

    /**
     * Creates a server using the default port.
     */
    public MultithreadedTCPServer() {
        this(DEFAULT_PORT);
    }

    /**
     * Increases the client count when a new client starts communicating.
     */
    static void clientConnected() {

        activeClients.incrementAndGet();

        // Display thread and memory usage.
        printThreadStats();
    }

    /**
     * Increases the total message count for each normal message received.
     */
    static void messageReceived() {

        totalMessages.incrementAndGet();
    }

    /**
     * Decreases the client count and displays the statistics when a client disconnects.
     */
    static void clientDisconnected() {

        activeClients.decrementAndGet();

        System.out.println(
                "activeClients = " + activeClients.get()
                        + ", totalMessages = " + totalMessages.get()
        );

        // Display resource statistics again when a client disconnects.
        printThreadStats();
    }

    /**
     * Step 15: Displays the thread count and JVM heap memory usage.
     * Use synchronized to protect the shared peak values.
     */
    private static synchronized void printThreadStats() {

        Runtime runtime = Runtime.getRuntime();

        // Get an estimate of the current active thread count.
        int threads = Thread.activeCount();

        // Calculate current JVM heap memory usage in KB.
        long memoryUsed =
                (runtime.totalMemory() - runtime.freeMemory()) / 1024;

        // Update the maximum thread count.
        peakThreads = Math.max(peakThreads, threads);

        // Update the maximum heap memory usage.
        peakMemory = Math.max(peakMemory, memoryUsed);

        // Display the current values and the maximum observed values.
        System.out.println(
                "=== Thread statistics ===\n"
                        + "Active threads: " + threads
                        + "\nMemory used: " + memoryUsed + " KB"
                        + "\nPeak threads: " + peakThreads
                        + "\nPeak memory: " + peakMemory + " KB"
        );
    }

    /**
     * Returns the server information.
     *
     * @return the server listening information
     */
    @Override
    public String toString() {

        return "Multithreaded TCP Server listening on port "
                + port;
    }

    /**
     * Starts the multithreaded server.
     */
    public void launch() {

        // Increase the TCP backlog to reduce refused connections under high concurrency.
        try (ServerSocket serverSocket = new ServerSocket(port, 1024)) {


            System.out.println(this);
            System.out.println("Server is waiting for clients...");

            while (true) {

                // Wait for a new client connection.
                Socket clientSocket = serverSocket.accept();

                // Assign a unique ID to each new client.
                int clientId = ++nextClientId;

                // Create a separate worker thread for the client.
                ConnectionThread connectionThread =
                        new ConnectionThread(clientSocket, clientId);

                // Start the worker thread.
                connectionThread.start();

                // The main thread continues waiting for new client connections.
            }

        } catch (IOException e) {

            System.err.println(
                    "Server error: " + e.getMessage()
            );
        }
    }

    /**
     * Program entry point.
     *
     * @param args optional argument: server port
     */
    public static void main(String[] args) {

        int port = DEFAULT_PORT;

        try {

            // Use the specified port if one is provided.
            if (args.length > 0) {
                port = Integer.parseInt(args[0]);
            }

            MultithreadedTCPServer server =
                    new MultithreadedTCPServer(port);

            server.launch();

        } catch (IllegalArgumentException e) {

            System.err.println(
                    "Usage: java MultithreadedTCPServer [port]"
            );

            System.err.println(
                    "Port must be between 1 and 65535."
            );
        }
    }
}