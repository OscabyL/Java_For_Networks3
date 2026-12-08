import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Handles TCP communication with one client.
 * The task is executed by a worker thread from the pool.
 */
public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final int clientId;

    /**
     * Initializes the client connection.
     *
     * @param clientSocket the client socket
     * @param clientId the client ID
     */
    public ClientHandler(Socket clientSocket, int clientId) {

        this.clientSocket = clientSocket;
        this.clientId = clientId;
    }

    /**
     * Handles messages received from the client.
     */
    @Override
    public void run() {

        // Increase the number of clients being served.
        ThreadPoolTCPServer.clientConnected();

        try {

            String clientIP = clientSocket.getInetAddress()
                    .getHostAddress();

            // Get the name of the current worker thread.
            String threadName = Thread.currentThread().getName();

            System.out.println(
                    "[" + LocalDateTime.now() + "] "
                            + "Client " + clientId
                            + " connected: " + clientIP
                            + ", handled by " + threadName
            );

            try (
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    clientSocket.getInputStream(),
                                    StandardCharsets.UTF_8
                            )
                    );

                    PrintWriter writer = new PrintWriter(
                            new OutputStreamWriter(
                                    clientSocket.getOutputStream(),
                                    StandardCharsets.UTF_8
                            ),
                            true
                    )
            ) {

                // Send the welcome message.
                writer.println(
                        "Welcome! Your client ID is " + clientId
                );

                String message;

                // Keep reading messages from the client.
                while ((message = reader.readLine()) != null) {

                    // End communication when the quit command is received.
                    if ("quit".equals(message)
                            || "/quit".equals(message)) {
                        break;
                    }

                    // Update the thread-safe message counter.
                    ThreadPoolTCPServer.messageReceived();

                    // Send the echo response.
                    writer.println(clientIP + ": " + message);

                    if (writer.checkError()) {
                        System.err.println("Failed to send response.");
                        break;
                    }
                }
            }

        } catch (IOException e) {

            System.err.println(
                    "Client " + clientId
                            + " error: " + e.getMessage()
            );

        } finally {

            // Release resources on normal exit or when an exception occurs.
            cleanup();
        }
    }

    /**
     * Closes the client connection and updates the statistics.
     */
    private void cleanup() {

        try {

            clientSocket.close();

        } catch (IOException e) {

            System.err.println(
                    "Error closing client " + clientId
            );
        }

        System.out.println(
                "[" + LocalDateTime.now() + "] "
                        + "Client " + clientId
                        + " disconnected."
        );

        // Decrease the number of clients being served.
        ThreadPoolTCPServer.clientDisconnected();
    }
}