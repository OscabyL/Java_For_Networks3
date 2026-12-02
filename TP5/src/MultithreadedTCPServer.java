import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;


public class MultithreadedTCPServer {
    private final int port;

    // Constructor of the server. We test also that the port is a valid one
    public MultithreadedTCPServer(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }
        this.port = port;
    }

    // We overwrite the toString function
    @Override
    public String toString() {
        return "TCP Server listening on port " + port;
    }


    // the launch method will call the thread handler that will generated a new thread for every client
    public void launch() {
        // counter is used for attributing a different ID to each client
        int nextClientId = 0;

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Multithreaded server started on port " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                int clientId = ++nextClientId;
                new ConnectionThread(clientSocket, clientId).start();
                System.out.println("Active threads: " + Thread.activeCount());
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }



    public static void main(String[] args) {
        int port = 8080;
        MultithreadedTCPServer Server = new MultithreadedTCPServer(port);
        Server.launch();
    }
}
