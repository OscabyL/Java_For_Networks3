import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 单线程 TCP 服务器。
 * 每次只能处理一个客户端，并将收到的消息返回给客户端。
 */
public class TCPServer {

    private static final int DEFAULT_PORT = 8080;

    private final int port;

    /**
     * 使用指定的端口创建服务器。
     *
     * @param port 服务器监听的端口号
     */
    public TCPServer(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.port = port;
    }

    /**
     * 使用默认端口 8080 创建服务器。
     */
    public TCPServer() {
        this(DEFAULT_PORT);
    }

    /**
     * 返回服务器的基本信息。
     *
     * @return 服务器的监听端口
     */
    @Override
    public String toString() {
        return "TCP Server listening on port " + port;
    }

    /**
     * 启动服务器，并等待客户端连接。
     */
    public void launch() {

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println(this);
            System.out.println("Server is waiting for clients...");

            while (true) {

                // 等待新的客户端连接
                Socket clientSocket = serverSocket.accept();

                // 处理当前客户端
                handleClient(clientSocket);
            }

        } catch (IOException e) {

            System.err.println("Server error: " + e.getMessage());
        }
    }

    /**
     * 接收客户端的消息，并将消息返回给客户端。
     *
     * @param socket 当前客户端的 Socket
     */
    private void handleClient(Socket socket) {

        String clientIP = socket.getInetAddress().getHostAddress();

        System.out.println("Client connected: " + clientIP);

        // 通信结束后自动关闭 Socket 和输入输出流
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

            // 等待客户端发送消息
            while ((message = reader.readLine()) != null) {

                // 收到退出指令后结束当前连接
                if ("quit".equals(message) || "/quit".equals(message)) {
                    break;
                }

                System.out.println("Received: " + message);

                // 将客户端 IP 地址和原始消息返回给客户端
                writer.println(clientIP + ": " + message);

                // 检查消息是否成功写入
                if (writer.checkError()) {
                    System.err.println("Failed to send response.");
                    break;
                }
            }

        } catch (IOException e) {

            System.err.println("Client error: " + e.getMessage());

        } finally {

            // 无论正常退出还是发生异常，都记录断开连接
            System.out.println("Client disconnected: " + clientIP);
            System.out.println("Server is waiting for clients...");
        }
    }

    /**
     * 程序入口。
     *
     * @param args 可选参数：服务器端口号
     */
    public static void main(String[] args) {

        int port = DEFAULT_PORT;

        try {

            // 如果用户提供端口号，则使用指定端口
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