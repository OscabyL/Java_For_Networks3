import java.io.*;
import java.io.IOException;
import java.net.*;

public class ConnectionThread extends Thread{
    private Socket clientSocket;
    private int clientId;


    public ConnectionThread(Socket clientSocket, int clientId) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;


// TODO: give the thread a meaningful name: "ClientHandler-" + clientId
    }
    @Override
    public void run() {
// TODO: log the connection (timestamp, ID, address of the client)
        try {
// TODO: create the input and output streams
// TODO: send a welcome message with the client ID
// TODO: echo loop of TP 3; stop on "quit" or when the client leaves
        } catch (IOException e) {
            System.err.println("Client " + clientId + " error: " + e.getMessage());
        } finally {
            cleanup();
        }
    }
    private void cleanup() {
// TODO: close the streams and the socket, log the disconnection
    }
}
