package io.github.oscabyl.tp5;

import io.github.oscabyl.tp5.loadtest.LoadTestClient;
import io.github.oscabyl.tp5.multithread.MultithreadedTCPClient;
import io.github.oscabyl.tp5.multithread.MultithreadedTCPServer;
import io.github.oscabyl.tp5.singlethread.TCPClient;
import io.github.oscabyl.tp5.singlethread.TCPServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(15)
class CommandLineTest {
    @Test
    void consoleClientsEchoAndQuitAgainstTheirServers() throws Exception {
        try (TCPServer single = new TCPServer(0);
             MultithreadedTCPServer multi = new MultithreadedTCPServer(0);
             Console console = new Console()) {
            single.start();
            multi.start();
            console.input("bonjour café\n/quit\n");
            Main.main(new String[]{"single-client", "127.0.0.1", Integer.toString(single.getPort())});
            console.input("threaded\nquit\n");
            Main.main(new String[]{"multi-client", "127.0.0.1", Integer.toString(multi.getPort())});
            console.input("");
            new TCPClient("127.0.0.1", single.getPort()).start();

            String text = console.text();
            assertTrue(text.contains("Server response: 127.0.0.1: bonjour café"), text);
            assertTrue(text.contains("Welcome! Your client ID is 1"), text);
            assertTrue(text.contains("Server response: 127.0.0.1: threaded"), text);
            assertTrue(text.contains("Client disconnected."), text);
        }
    }

    @Test
    void testRunnerUsesCommandLineArguments() throws Exception {
        try (MultithreadedTCPServer server = new MultithreadedTCPServer(0);
             Console console = new Console()) {
            server.start();
            Main.main(new String[]{"loadtest", "127.0.0.1", Integer.toString(server.getPort()), "3", "7"});
            assertTrue(console.text().contains("Successful clients: 3/3"), console.text());
            assertEquals(21, server.getTotalMessages());
        }
    }

    @Test
    void commandLineShowsUsageForMalformedInputs() throws Exception {
        try (Console console = new Console()) {
            Main.main(new String[0]);
            Main.main(new String[]{"unknown"});
            Main.main(new String[]{"single-client", "localhost", "-1"});
            Main.main(new String[]{"multi-client", "localhost", "abc"});
            Main.main(new String[]{"single-server", "0"});
            Main.main(new String[]{"multi-server", "65536"});
            Main.main(new String[]{"pool-server", "8080", "0"});
            Main.main(new String[]{"loadtest", "localhost", "8080", "0", "3"});
            Main.main(new String[]{"gui", "localhost", "0"});
            Main.main(new String[]{"single-client", "localhost", "8080", "extra"});
            Main.main(new String[]{"multi-client", "localhost", "8080", "extra"});
            Main.main(new String[]{"loadtest", "localhost", "8080", "1", "1", "extra"});

            String text = console.text();
            for (String expected : new String[]{"<mode>", "single-server", "multi-server",
                    "pool-server", "single-client", "multi-client", "loadtest", "gui"}) {
                assertTrue(text.contains("Usage: java -jar tp5.jar " + expected), text);
            }
            assertThrows(IllegalArgumentException.class, () -> new TCPClient("", 8080));
            assertThrows(IllegalArgumentException.class, () -> new MultithreadedTCPClient(null, 8080));
            assertThrows(IllegalArgumentException.class, () -> new MultithreadedTCPClient("localhost", 65536));
            assertThrows(IllegalArgumentException.class, () -> new LoadTestClient("", 8080, 1, 1));
            assertThrows(IllegalArgumentException.class, () -> new LoadTestClient(null, 8080, 1, 1));
            assertThrows(IllegalArgumentException.class, () -> new LoadTestClient("localhost", 0, 1, 1));
            assertThrows(IllegalArgumentException.class, () -> new LoadTestClient("localhost", 65536, 1, 1));
            assertThrows(IllegalArgumentException.class, () -> new LoadTestClient("localhost", 8080, 1, 0));
        }
    }

    @Test
    void clientsHandleEofAndBadEchoFromPeer() throws Exception {
        try (Console console = new Console()) {
            withPeer("", null, port -> new MultithreadedTCPClient("127.0.0.1", port).start());
            console.input("echo\n");
            withPeer(null, "", port -> new TCPClient("127.0.0.1", port).start());
            assertTrue(console.text().contains("Server closed the connection."), console.text());

            withPeer("", null, port -> checkFailedLoadTest(port));
            assertTrue(console.text().contains("No welcome message."), console.text());
            withPeer("Welcome! Your client ID is 1\n", "bad response\n", port -> checkFailedLoadTest(port));
            withPeer("Welcome! Your client ID is 1\n", "", port -> checkFailedLoadTest(port));
            assertTrue(console.text().contains("Invalid echo response."), console.text());
        }
    }


    @Test
    void clientsReportConnectionFailureWithoutHanging() throws Exception {
        try (Console console = new Console(); var reserved = new java.net.Socket()) {
            reserved.bind(new java.net.InetSocketAddress("127.0.0.1", 0));
            int port = reserved.getLocalPort();
            new TCPClient("127.0.0.1", port).start();
            checkFailedLoadTest(port);

            assertTrue(console.text().contains("Communication error:"), console.text());
            assertTrue(console.text().contains("Client disconnected."), console.text());
            assertTrue(console.text().contains("Successful clients: 0/1"), console.text());
        }
    }

    @Test
    void threadDemosStartAndStopTheirThreads() throws Exception {
        try (Console console = new Console()) {
            Main.main(new String[]{"thread-demo"});
            Main.main(new String[]{"runnable-demo"});
            String text = console.text();
            assertTrue(text.contains("After interrupt and join: TERMINATED"), text);
            assertTrue(text.contains("Runnable-1: 0"), text);
            assertTrue(text.contains("All threads finished."), text);
        }
    }

    private static void checkFailedLoadTest(int port) throws Exception {
        LoadTestClient loadTest = new LoadTestClient("127.0.0.1", port, 1, 1);
        loadTest.start();
        assertEquals(0, loadTest.getSuccessfulClients());
    }

    private static void withPeer(String greeting, String reply, PortAction action) throws Exception {
        try (ServerSocket listener = new ServerSocket(0)) {
            listener.setSoTimeout(3_000);
            AtomicReference<Exception> error = new AtomicReference<>();
            Thread peer = Thread.ofVirtual().start(() -> {
                try (var socket = listener.accept()) {
                    socket.setSoTimeout(2_000);
                    if (greeting != null) {
                        socket.getOutputStream().write(greeting.getBytes(StandardCharsets.UTF_8));
                    }
                    if (reply != null) {
                        byte[] message = new byte[128];
                        if (socket.getInputStream().read(message) <= 0) {
                            throw new java.io.EOFException("Client did not send a request.");
                        }
                        socket.getOutputStream().write(reply.getBytes(StandardCharsets.UTF_8));
                    }
                } catch (Exception e) {
                    error.set(e);
                }
            });
            action.accept(listener.getLocalPort());
            assertTrue(peer.join(Duration.ofSeconds(4)), "Protocol peer did not stop");
            assertNull(error.get());
        }
    }

    @FunctionalInterface
    private interface PortAction {
        void accept(int port) throws Exception;
    }

    private static final class Console implements AutoCloseable {
        private final java.io.InputStream input = System.in;
        private final PrintStream output = System.out;
        private final PrintStream errors = System.err;
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        private Console() {
            System.setOut(capture);
            System.setErr(capture);
        }

        private void input(String value) {
            System.setIn(new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8)));
        }

        private String text() {
            return bytes.toString(StandardCharsets.UTF_8);
        }

        @Override
        public void close() {
            System.setIn(input);
            System.setOut(output);
            System.setErr(errors);
            capture.close();
        }
    }
}
