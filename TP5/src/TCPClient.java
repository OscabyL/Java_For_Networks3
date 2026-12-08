import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.Socket;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/**
 * TCP client.
 * Connects to the server, sends user messages and receives replies.
 */
public class TCPClient {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;

    private final String host;
    private final int port;

    /**
     * Creates a client with the specified IP address and port.
     *
     * @param host the server address
     * @param port the server port number
     */
    public TCPClient(String host, int port) {

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.host = host;
        this.port = port;
    }

    /**
     * Connects to the server and starts communication.
     */
    public void start() {

        // Read keyboard input without explicitly closing System.in.
        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(
                        System.in,
                        StandardCharsets.UTF_8
                )
        );

        // Establish the TCP connection and create the input and output streams.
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

            System.out.println("Connected to server: " + host + ":" + port);
            System.out.println("Type quit or /quit to disconnect.");

            communicate(keyboard, reader, writer);

        } catch (UnknownHostException e) {

            System.err.println("Error: Server host not found.");

        } catch (ConnectException e) {

            System.err.println("Error: Cannot connect to the server.");

        } catch (SocketException e) {

            System.err.println("Connection error: " + e.getMessage());

        } catch (IOException e) {

            System.err.println("Communication error: " + e.getMessage());

        } finally {

            System.out.println("Client disconnected.");
        }
    }

    /**
     * Handles the message exchange between the client and the server.
     *
     * @param keyboard the keyboard input stream
     * @param reader   the input stream for server messages
     * @param writer   the output stream for sending messages
     * @throws IOException if an I/O error occurs during communication
     */
    private void communicate(
            BufferedReader keyboard,
            BufferedReader reader,
            PrintWriter writer
    ) throws IOException {

        while (true) {

            System.out.print("Enter message: ");

            String message = keyboard.readLine();

            // Exit when keyboard input ends.
            if (message == null) {
                break;
            }

            // Send the quit command to the server.
            if ("quit".equals(message) || "/quit".equals(message)) {

                writer.println("quit");
                break;
            }

            // Send a message to the server.
            writer.println(message);

            if (writer.checkError()) {
                System.err.println("Failed to send message.");
                break;
            }

            // Wait for the server response.
            String response = reader.readLine();

            // Check whether the server has closed the connection.
            if (response == null) {

                System.out.println("Server closed the connection.");
                break;
            }

            System.out.println("Server response: " + response);
        }
    }

    /**
     * Program entry point.
     *
     * @param args optional arguments: server address and port number
     */
    public static void main(String[] args) {

        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;

        try {

            // The first argument is the server address.
            if (args.length > 0) {
                host = args[0];
            }

            // The second argument is the server port.
            if (args.length > 1) {
                port = Integer.parseInt(args[1]);
            }

            TCPClient client = new TCPClient(host, port);
            client.start();

        } catch (IllegalArgumentException e) {

            System.err.println("Usage: java TCPClient [host] [port]");
            System.err.println("Port must be between 1 and 65535.");
        }
    }
}