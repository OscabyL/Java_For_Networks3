import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

public class ConnectionThread extends Thread{
    private Socket clientSocket;
    private int clientId;


    public ConnectionThread(Socket clientSocket, int clientId) {
        // We initialize what will define a client : its socket and a given ID
        this.clientSocket = clientSocket;
        this.clientId = clientId;

        setName("ClientHandler-" + clientId);


    }
    @Override
    public void run() {
        // We save the important inforamtion of the client
        LocalDateTime timestampin = LocalDateTime.now();
        int ID_current = clientId;
        String address_current = clientSocket.getInetAddress().getHostAddress();

        MultithreadedTCPServer.activeClients++;


        try (
                // We reuse what we already done in the previous labs.
                // We create a buffer that will get what the client sent
                BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));

                // And we create un writer one to be ready to write a response (or a welcome message)
                PrintWriter writer = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8), true)
            ){
            String message;

            // We send a welcome message to the client
            writer.println(clientId + ": hello, you are using ConnectionThread");

            while ((message = reader.readLine()) != null) {

                // when we receive a message; we write it in the console
                System.out.println("Received: " + message);
                MultithreadedTCPServer.totalMessages++;
                System.out.println("from client : "+ID_current);


                // We add a test in case of failure
                if (writer.checkError()) {
                    System.err.println("Failed to send response.");
                    break;
                }

                // Then if the client leaves of write "quit" we stop the connection
                if ("quit".equals(message) || "/quit".equals(message)) {
                    break;
                }

                // Echo the message back to the client
                writer.println(message);

            }
        } catch (IOException e) {
            System.err.println("Client " + clientId + " error: " + e.getMessage());
        } finally {
            cleanup();
            System.out.println("Active threads: " + Thread.activeCount());
            MultithreadedTCPServer.activeClients--;
            System.out.println("Total messages exchanged: " + MultithreadedTCPServer.getTotalMessages());
            System.out.println("Total number of active client " + MultithreadedTCPServer.getActiveClients());
        }
    }
    private void cleanup() {
        // We save the log out and close the socket in try and catch
        LocalDateTime timestampout = LocalDateTime.now();

        try {
            clientSocket.close();
        } catch (IOException e) {
            System.err.println("Error closing client " + clientId + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) {

    }
}
