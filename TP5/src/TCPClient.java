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
 * TCP 客户端。
 * 连接服务器，发送用户输入的消息，并接收服务器的回复。
 */
public class TCPClient {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;

    private final String host;
    private final int port;

    /**
     * 使用指定的 IP 地址和端口创建客户端。
     *
     * @param host 服务器地址
     * @param port 服务器端口号
     */
    public TCPClient(String host, int port) {

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        this.host = host;
        this.port = port;
    }

    /**
     * 连接服务器并开始通信。
     */
    public void start() {

        // 读取用户的键盘输入，不主动关闭 System.in
        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(
                        System.in,
                        StandardCharsets.UTF_8
                )
        );

        // 建立 TCP 连接，并创建输入输出流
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
     * 处理客户端与服务器之间的消息交互。
     *
     * @param keyboard 键盘输入流
     * @param reader   接收服务器消息的输入流
     * @param writer   发送消息的输出流
     * @throws IOException 通信过程中发生的输入输出异常
     */
    private void communicate(
            BufferedReader keyboard,
            BufferedReader reader,
            PrintWriter writer
    ) throws IOException {

        while (true) {

            System.out.print("Enter message: ");

            String message = keyboard.readLine();

            // 如果键盘输入结束，则退出
            if (message == null) {
                break;
            }

            // 将退出指令发送给服务器
            if ("quit".equals(message) || "/quit".equals(message)) {

                writer.println("quit");
                break;
            }

            // 向服务器发送消息
            writer.println(message);

            if (writer.checkError()) {
                System.err.println("Failed to send message.");
                break;
            }

            // 等待服务器返回消息
            String response = reader.readLine();

            // 检查服务器是否关闭了连接
            if (response == null) {

                System.out.println("Server closed the connection.");
                break;
            }

            System.out.println("Server response: " + response);
        }
    }

    /**
     * 程序入口。
     *
     * @param args 可选参数：服务器地址和端口号
     */
    public static void main(String[] args) {

        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;

        try {

            // 第一个参数为服务器地址
            if (args.length > 0) {
                host = args[0];
            }

            // 第二个参数为服务器端口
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