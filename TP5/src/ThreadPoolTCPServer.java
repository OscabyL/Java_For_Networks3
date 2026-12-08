import java.io.*;
import java.net.Socket;
import java.net.ServerSocket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ThreadPoolTCPServer {

    public static void main(String[] args) throws IOException {

        // We create an executor
        ExecutorService threadPool = Executors.newFixedThreadPool(3);

        int nextClientId = 0;

        // We create a socket
        try (ServerSocket serverSocket = new ServerSocket(8080)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                int clientId = ++nextClientId;
                // In this part, we manage the new client in the threadpoll, if there is enough space, we do not create a new thread but use an existing one
                threadPool.execute(new ClientHandler(clientSocket, clientId));
            }
        } finally {
            threadPool.shutdown();
        }
    }
}