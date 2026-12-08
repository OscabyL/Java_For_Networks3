import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Single-threaded TCP server.
 * Handles one client at a time and sends received messages back to the client.
 */
public class TCPServer {

    private static final int DEFAULT_PORT = 8080;

    private final int port;

    /**
     * Creates a server on the specified port.
     *
     * @param port the port on which the server listens
     */
    public TCPServer(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.port = port;
    }

    /**
     * Creates a server using the default port 8080.
     */
    public TCPServer() {
        this(DEFAULT_PORT);
    }

    /**
     * Returns basic server information.
     *
     * @return the server listening port information
     */
    @Override
    public String toString() {
        return "TCP Server listening on port " + port;
    }

    /**
     * Starts the server and waits for client connections.
     */
    public void launch() {

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println(this);
            System.out.println("Server is waiting for clients...");

            while (true) {

                // Wait for a new client connection.
                Socket clientSocket = serverSocket.accept();

                // Handle the current client.
                handleClient(clientSocket);
            }

        } catch (IOException e) {

            System.err.println("Server error: " + e.getMessage());
        }
    }

    /**
     * Receives messages from the client and sends them back.
     *
     * @param socket the socket of the current client
     */
    private void handleClient(Socket socket) {

        String clientIP = socket.getInetAddress().getHostAddress();

        System.out.println("Client connected: " + clientIP);

        // Automatically close the socket and streams when communication ends.
        try (
                Socket clientSocket = socket;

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

            String message;

            // Wait for messages from the client.
            while ((message = reader.readLine()) != null) {

                // End the current connection when the quit command is received.
                if ("quit".equals(message) || "/quit".equals(message)) {
                    break;
                }

                System.out.println("Received: " + message);

                // Send the client IP address and original message back to the client.
                writer.println(clientIP + ": " + message);

                // Check whether the message was written successfully.
                if (writer.checkError()) {
                    System.err.println("Failed to send response.");
                    break;
                }
            }

        } catch (IOException e) {

            System.err.println("Client error: " + e.getMessage());

        } finally {

            // Log the disconnection on normal exit or when an exception occurs.
            System.out.println("Client disconnected: " + clientIP);
            System.out.println("Server is waiting for clients...");
        }
    }

    /**
     * Program entry point.
     *
     * @param args optional argument: server port number
     */
    public static void main(String[] args) {

        int port = DEFAULT_PORT;

        try {

            // Use the specified port if one is provided.
            if (args.length > 0) {
                port = Integer.parseInt(args[0]);
            }

            TCPServer server = new TCPServer(port);
            server.launch();

        } catch (IllegalArgumentException e) {

            System.err.println("Usage: java TCPServer [port]");
            System.err.println("Port must be between 1 and 65535.");
        }
    }
}