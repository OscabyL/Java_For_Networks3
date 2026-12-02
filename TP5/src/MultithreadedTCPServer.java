import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class MultithreadedTCPServer {

    private static final int DEFAULT_PORT = 8080;

    private final int port;

    public MultithreadedTCPServer(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.port = port;
    }

    public MultithreadedTCPServer() {
        this(DEFAULT_PORT);
    }


    @Override
    public String toString() {
        return "TCP Server listening on port " + port;
    }



    public void launch() {

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println(this);
            System.out.println("Server is waiting for clients...");

            while (true) {

                Socket clientSocket = serverSocket.accept();

                handleClient(clientSocket);
            }

        } catch (IOException e) {

            System.err.println("Server error: " + e.getMessage());
        }
    }
    private void handleClient(Socket socket) {

        String clientIP = socket.getInetAddress().getHostAddress();

        System.out.println("Client connected: " + clientIP);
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

            while ((message = reader.readLine()) != null) {

                if ("quit".equals(message) || "/quit".equals(message)) {
                    break;
                }

                System.out.println("Received: " + message);

                writer.println(clientIP + ": " + message);

                if (writer.checkError()) {
                    System.err.println("Failed to send response.");
                    break;
                }
            }

        } catch (IOException e) {

            System.err.println("Client error: " + e.getMessage());

        } finally {

            System.out.println("Client disconnected: " + clientIP);
            System.out.println("Server is waiting for clients...");
        }
    }

    public static void main(String[] args) {

        int port = DEFAULT_PORT;

        try {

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
