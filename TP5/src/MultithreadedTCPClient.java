import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Client used to test the multithreaded TCP server.
 */
public class MultithreadedTCPClient {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;

    private final String host;
    private final int port;

    /**
     * Initializes the server address and port.
     *
     * @param host the server address
     * @param port the server port
     */
    public MultithreadedTCPClient(String host, int port) {

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port.");
        }

        this.host = host;
        this.port = port;
    }

    /**
     * Establishes a connection and starts communication.
     */
    public void start() {

        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(
                        System.in,
                        StandardCharsets.UTF_8
                )
        );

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

            System.out.println(
                    "Connected to server: " + host + ":" + port
            );

            // Read the welcome message from the server first.
            String welcome = reader.readLine();

            if (welcome == null) {
                System.out.println("Server closed the connection.");
                return;
            }

            System.out.println(welcome);
            System.out.println("Type quit or /quit to disconnect.");

            communicate(keyboard, reader, writer);

        } catch (IOException e) {

            System.err.println(
                    "Communication error: " + e.getMessage()
            );

        } finally {

            System.out.println("Client disconnected.");
        }
    }

    /**
     * Handles the message exchange between the client and the server.
     *
     * @param keyboard the keyboard input stream
     * @param reader the input stream from the server
     * @param writer the output stream to the server
     * @throws IOException if a communication error occurs
     */
    private void communicate(
            BufferedReader keyboard,
            BufferedReader reader,
            PrintWriter writer
    ) throws IOException {

        while (true) {

            System.out.print("Enter message: ");

            String message = keyboard.readLine();

            if (message == null) {
                break;
            }

            // Send the quit command.
            if ("quit".equals(message)
                    || "/quit".equals(message)) {

                writer.println("quit");
                break;
            }

            // Send a message to the server.
            writer.println(message);

            if (writer.checkError()) {
                System.err.println("Failed to send message.");
                break;
            }

            // Receive the echo response from the server.
            String response = reader.readLine();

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
     * @param args optional arguments: server address and port
     */
    public static void main(String[] args) {

        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;

        try {

            if (args.length > 0) {
                host = args[0];
            }

            if (args.length > 1) {
                port = Integer.parseInt(args[1]);
            }

            MultithreadedTCPClient client =
                    new MultithreadedTCPClient(host, port);

            client.start();

        } catch (IllegalArgumentException e) {

            System.err.println(
                    "Usage: java MultithreadedTCPClient [host] [port]"
            );
        }
    }
}