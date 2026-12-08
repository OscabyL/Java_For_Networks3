import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Handles a TCP connection with one client.
 */
public class ConnectionThread extends Thread {

    private final Socket clientSocket;
    private final int clientId;

    /**
     * Initializes the client connection and thread name.
     *
     * @param clientSocket the client socket
     * @param clientId the client ID
     */
    public ConnectionThread(Socket clientSocket, int clientId) {

        this.clientSocket = clientSocket;
        this.clientId = clientId;

        setName("ClientHandler-" + clientId);
    }

    /**
     * Receives client messages and sends echo responses.
     */
    @Override
    public void run() {

        // Increase the client count when a new client starts.
        MultithreadedTCPServer.clientConnected();

        try {

            String clientIP = clientSocket.getInetAddress()
                    .getHostAddress();

            System.out.println(
                    "[" + LocalDateTime.now() + "] "
                            + "Client " + clientId
                            + " connected: " + clientIP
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

                while ((message = reader.readLine()) != null) {

                    // Do not count the quit command as a normal message.
                    if ("quit".equals(message)
                            || "/quit".equals(message)) {
                        break;
                    }

                    // Update the message counter shared by all clients.
                    MultithreadedTCPServer.messageReceived();

                    // Do not print every message during the load test.
                    // This avoids excessive console output affecting the test.

                    writer.println(clientIP + ": " + message);

                    if (writer.checkError()) {
                        System.err.println(
                                "Failed to send response."
                        );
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

            // Always release the connection resources.
            cleanup();
        }
    }

    /**
     * Closes the socket and updates the client count.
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
                        + "Client " + clientId + " disconnected."
        );

        // Decrease the client count and display the statistics.
        MultithreadedTCPServer.clientDisconnected();
    }
}