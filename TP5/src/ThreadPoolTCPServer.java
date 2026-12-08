import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TCP server using a fixed-size thread pool.
 * The main thread accepts connections, and the thread pool handles client communication.
 */
public class ThreadPoolTCPServer {

    private static final int DEFAULT_PORT = 8080;
    private static final int DEFAULT_POOL_SIZE = 3;

    // TCP connection backlog size.
    private static final int BACKLOG = 1024;

    private final int port;
    private final int poolSize;

    // Client IDs are assigned by the server main thread.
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
     * Initializes the thread pool server.
     *
     * @param port the server port
     * @param poolSize the number of worker threads
     */
    public ThreadPoolTCPServer(int port, int poolSize) {

        if (port < 1 || port > 65535 || poolSize < 1) {
            throw new IllegalArgumentException("Invalid parameters.");
        }

        this.port = port;
        this.poolSize = poolSize;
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
     * Step 14: Listens for the stop command in the server console.
     *
     * @param serverSocket the server listening socket
     */
    private void waitForStop(ServerSocket serverSocket) {

        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(System.in)
        );

        try {

            String command;

            while ((command = keyboard.readLine()) != null) {

                if ("stop".equalsIgnoreCase(command.trim())) {

                    System.out.println("Stop command received.");
                    System.out.println("Stopping new connections...");

                    // Close the listening socket to stop accepting new connections.
                    serverSocket.close();

                    return;
                }
            }

        } catch (IOException e) {

            System.err.println(
                    "Console error: " + e.getMessage()
            );
        }
    }

    /**
     * Starts the thread pool server.
     */
    public void launch() {

        // Create a fixed-size thread pool.
        ExecutorService threadPool =
                Executors.newFixedThreadPool(poolSize);

        // Increase the TCP backlog to reduce refused connections under high concurrency.
        try (ServerSocket serverSocket =
                     new ServerSocket(port, BACKLOG)) {

            System.out.println(
                    "Thread Pool TCP Server listening on port " + port
            );

            System.out.println("Pool size: " + poolSize);
            System.out.println("Backlog: " + BACKLOG);
            System.out.println("Type stop to shut down the server.");

            // Create a separate thread to read console commands.
            Thread consoleThread = new Thread(
                    () -> waitForStop(serverSocket),
                    "Server-Console"
            );

            // Prevent the console thread from keeping the JVM alive.
            consoleThread.setDaemon(true);
            consoleThread.start();

            // Keep accepting client connections.
            while (!serverSocket.isClosed()) {

                try {

                    Socket clientSocket = serverSocket.accept();

                    // Assign a unique ID to each new client.
                    int clientId = ++nextClientId;

                    System.out.println(
                            "Accepted connection from Client " + clientId
                    );

                    // Create a task to handle the client communication.
                    ClientHandler handler =
                            new ClientHandler(clientSocket, clientId);

                    // Submit the task to the thread pool.
                    // If no worker is available, the task waits in the queue.
                    threadPool.execute(handler);

                } catch (SocketException e) {

                    // If the listening socket was closed by the stop command,
                    // exit the loop normally.
                    if (serverSocket.isClosed()) {
                        break;
                    }

                    throw e;
                }
            }

        } catch (IOException e) {

            System.err.println(
                    "Server error: " + e.getMessage()
            );

        } finally {

            // Stop accepting new tasks but continue processing submitted tasks.
            threadPool.shutdown();

            System.out.println(
                    "Waiting for existing clients to finish..."
            );

            try {

                // Wait for all client tasks to finish.
                while (!threadPool.awaitTermination(
                        5, TimeUnit.SECONDS)) {

                    System.out.println(
                            "Still waiting for clients..."
                    );
                }

                // Display the final test results.
                System.out.println();
                System.out.println("=== Final server statistics ===");

                System.out.println(
                        "Pool size: " + poolSize
                );

                System.out.println(
                        "Final activeClients = " + activeClients.get()
                );

                System.out.println(
                        "Final totalMessages = " + totalMessages.get()
                );

                System.out.println(
                        "Peak threads: " + peakThreads
                );

                System.out.println(
                        "Peak memory: " + peakMemory + " KB"
                );

                System.out.println(
                        "Server stopped successfully."
                );

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                System.err.println(
                        "Shutdown wait interrupted."
                );
            }
        }
    }

    /**
     * Program entry point.
     *
     * @param args optional arguments: server port and thread pool size
     */
    public static void main(String[] args) {

        int port = DEFAULT_PORT;
        int poolSize = DEFAULT_POOL_SIZE;

        try {

            // First argument: server port.
            if (args.length > 0) {
                port = Integer.parseInt(args[0]);
            }

            // Second argument: thread pool size.
            if (args.length > 1) {
                poolSize = Integer.parseInt(args[1]);
            }

            ThreadPoolTCPServer server =
                    new ThreadPoolTCPServer(port, poolSize);

            server.launch();

        } catch (IllegalArgumentException e) {

            System.err.println(
                    "Usage: java ThreadPoolTCPServer [port] [poolSize]"
            );

            System.err.println(
                    "Invalid port or pool size."
            );
        }
    }
}