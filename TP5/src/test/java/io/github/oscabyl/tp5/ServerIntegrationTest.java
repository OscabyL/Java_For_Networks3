package io.github.oscabyl.tp5;

import io.github.oscabyl.tp5.loadtest.LoadTestClient;
import io.github.oscabyl.tp5.multithread.MultithreadedTCPServer;
import io.github.oscabyl.tp5.singlethread.TCPServer;
import io.github.oscabyl.tp5.threadpool.ThreadPoolTCPServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(15)
class ServerIntegrationTest {
    @Test
    void singleThreadEchoesUtf8AndServesWaitingClientAfterQuit() throws Exception {
        try (TCPServer server = new TCPServer(0)) {
            server.start();
            try (Peer first = new Peer(server.getPort())) {
                assertEquals("127.0.0.1: bonjour café", first.echo("bonjour café"));
                try (Peer waiting = new Peer(server.getPort())) {
                    waiting.send("waiting");
                    assertThrows(SocketTimeoutException.class, () -> waiting.readWithin(250));
                    first.send("/quit");
                    assertNull(first.read());
                    assertEquals("127.0.0.1: waiting", waiting.read());
                }
            }
        }
    }

    @Test
    void threadPerClientAssignsUniqueIdsAndKeepsSharedCountersAfterReset() throws Exception {
        try (MultithreadedTCPServer server = new MultithreadedTCPServer(0)) {
            server.start();
            int port = server.getPort();
            try (Peer first = new Peer(port); Peer second = new Peer(port)) {
                assertEquals("Welcome! Your client ID is 1", first.read());
                assertEquals("Welcome! Your client ID is 2", second.read());
                assertEquals(2, server.getActiveClients());
                assertEquals("127.0.0.1: one", first.echo("one"));
                assertEquals("127.0.0.1: two", second.echo("two"));
                second.socket.setSoLinger(true, 0);
            }
            await(() -> server.getActiveClients() == 0);
            assertEquals(2, server.getTotalMessages());
            try (Peer replacement = new Peer(port)) {
                assertEquals("Welcome! Your client ID is 3", replacement.read());
                replacement.send("quit");
                assertNull(replacement.read());
            }
            assertEquals(2, server.getTotalMessages());
        }
    }

    @Test
    void atomicMessageCountersCountEveryConcurrentEchoAndBelongToEachServer() throws Exception {
        try (MultithreadedTCPServer server = new MultithreadedTCPServer(0);
             ThreadPoolTCPServer pool = new ThreadPoolTCPServer(0, 3)) {
            server.start();
            pool.start();
            LoadTestClient multiLoad = new LoadTestClient("127.0.0.1", server.getPort(), 12, 100);
            multiLoad.start();
            assertEquals(12, multiLoad.getSuccessfulClients());
            await(() -> server.getActiveClients() == 0);
            assertEquals(1_200, server.getTotalMessages());
            assertEquals(0, pool.getTotalMessages());

            LoadTestClient poolLoad = new LoadTestClient("127.0.0.1", pool.getPort(), 12, 100);
            poolLoad.start();
            assertEquals(12, poolLoad.getSuccessfulClients());
            await(() -> pool.getActiveClients() == 0);
            assertEquals(1_200, pool.getTotalMessages());
            assertEquals(1_200, server.getTotalMessages());
        }
    }

    @Test
    void poolQueuesClientsReusesWorkerAndDrainsQueueAfterConsoleStop() throws Exception {
        try (ThreadPoolTCPServer server = new ThreadPoolTCPServer(0, 1);
             PipedInputStream input = new PipedInputStream();
             PipedOutputStream commands = new PipedOutputStream(input);
             CapturedConsole output = new CapturedConsole()) {
            var originalInput = System.in;
            System.setIn(input);
            Thread launcher = Thread.ofVirtual().start(server::launch);
            try {
                await(() -> output.text().contains("Type stop to shut down"));
                int port = server.getPort();
                try (Peer first = new Peer(port); Peer waiting = new Peer(port)) {
                    assertEquals("Welcome! Your client ID is 1", first.read());
                    await(() -> output.text().contains("Accepted connection from Client 2"));
                    assertThrows(SocketTimeoutException.class, () -> waiting.readWithin(250));
                    assertEquals(1, server.getActiveClients());

                    commands.write("status\n StOp \n".getBytes(StandardCharsets.UTF_8));
                    commands.flush();
                    await(() -> newConnectionRefused(port));
                    assertFalse(server.awaitStopped(100, TimeUnit.MILLISECONDS));
                    assertEquals("127.0.0.1: still connected", first.echo("still connected"));
                    first.send("quit");

                    assertEquals("Welcome! Your client ID is 2", waiting.read());
                    assertEquals("127.0.0.1: from queue", waiting.echo("from queue"));
                    waiting.send("/quit");
                    assertNull(waiting.read());
                }
                assertTrue(server.awaitStopped(3, TimeUnit.SECONDS));
                assertTrue(launcher.join(Duration.ofSeconds(3)));
                assertEquals(0, server.getActiveClients());
                assertEquals(2, server.getTotalMessages());
                String log = output.text();
                assertEquals(worker(log, 1), worker(log, 2));
                assertTrue(log.contains("Server stopped successfully."), log);
            } finally {
                System.setIn(originalInput);
                server.close();
                launcher.interrupt();
                assertTrue(launcher.join(Duration.ofSeconds(3)));
            }
        }
    }

    @Test
    void explicitCloseReleasesListeningSocketsAndIdleClientConnections() throws Exception {
        try (ThreadPoolTCPServer pool = new ThreadPoolTCPServer(0, 1);
             MultithreadedTCPServer multi = new MultithreadedTCPServer(0);
             TCPServer single = new TCPServer(0)) {
            pool.start();
            multi.start();
            single.start();
            int poolPort = pool.getPort();
            int multiPort = multi.getPort();
            int singlePort = single.getPort();
            try (Peer first = new Peer(poolPort); Peer queued = new Peer(poolPort);
                 Peer concurrent = new Peer(multiPort); Peer serial = new Peer(singlePort)) {
                assertNotNull(first.read());
                assertNotNull(concurrent.read());
                assertEquals("127.0.0.1: idle", serial.echo("idle"));
                pool.close();
                multi.close();
                single.close();
                assertTrue(pool.awaitStopped(2, TimeUnit.SECONDS));
                assertTrue(multi.awaitStopped(2, TimeUnit.SECONDS));
                assertTrue(single.awaitStopped(2, TimeUnit.SECONDS));
                assertDisconnected(first);
                assertDisconnected(queued);
                assertDisconnected(concurrent);
                assertDisconnected(serial);
                assertEquals(0, pool.getActiveClients());
                assertEquals(0, multi.getActiveClients());
                assertTrue(newConnectionRefused(poolPort));
                assertTrue(newConnectionRefused(multiPort));
                assertTrue(newConnectionRefused(singlePort));
            }
        }
    }

    @Test
    void startReportsAPortAlreadyInUse() throws Exception {
        try (TCPServer single = new TCPServer(0)) {
            single.start();
            int port = single.getPort();
            try (TCPServer anotherSingle = new TCPServer(port);
                 MultithreadedTCPServer multi = new MultithreadedTCPServer(port);
                 ThreadPoolTCPServer pool = new ThreadPoolTCPServer(port, 1)) {
                assertThrows(IOException.class, anotherSingle::start);
                assertThrows(IOException.class, multi::start);
                assertThrows(IOException.class, pool::start);
            }
            try (Peer peer = new Peer(port)) {
                assertEquals("127.0.0.1: original still listening", peer.echo("original still listening"));
            }
        }
    }

    @Test
    void invalidPortsAndPoolSizesFailBeforeNetworkStartup() {
        assertThrows(IllegalArgumentException.class, () -> new TCPServer(-1));
        assertThrows(IllegalArgumentException.class, () -> new TCPServer(65536));
        assertThrows(IllegalArgumentException.class, () -> new MultithreadedTCPServer(-1));
        assertThrows(IllegalArgumentException.class, () -> new MultithreadedTCPServer(65536));
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolTCPServer(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolTCPServer(65536, 1));
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolTCPServer(0, 0));
    }

    private static void assertDisconnected(Peer peer) throws IOException {
        try {
            assertNull(peer.read());
        } catch (java.net.SocketException expected) {
            // A queued or aborted connection can be reset instead of returning EOF.
        }
    }

    private static boolean newConnectionRefused(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 250);
            return false;
        } catch (java.net.ConnectException expected) {
            return true;
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static String worker(String output, int id) {
        Matcher match = Pattern.compile("Client " + id + " connected: [^\\r\\n]+, handled by (\\S+)").matcher(output);
        assertTrue(match.find(), output);
        return match.group(1);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        while (!condition.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, "Condition did not become true");
            Thread.sleep(10);
        }
    }

    private static final class Peer implements AutoCloseable {
        private final Socket socket = new Socket();
        private final BufferedReader reader;
        private final PrintWriter writer;

        private Peer(int port) throws IOException {
            try {
                socket.connect(new InetSocketAddress("127.0.0.1", port), 2_000);
                socket.setSoTimeout(3_000);
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            } catch (IOException e) {
                socket.close();
                throw e;
            }
        }

        private void send(String message) {
            writer.println(message);
            assertFalse(writer.checkError());
        }

        private String read() throws IOException {
            return reader.readLine();
        }

        private String readWithin(int timeoutMs) throws IOException {
            socket.setSoTimeout(timeoutMs);
            try {
                return read();
            } finally {
                socket.setSoTimeout(3_000);
            }
        }

        private String echo(String message) throws IOException {
            send(message);
            return read();
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    private static final class CapturedConsole implements AutoCloseable {
        private final java.io.PrintStream original = System.out;
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final java.io.PrintStream capture = new java.io.PrintStream(bytes, true, StandardCharsets.UTF_8);

        private CapturedConsole() {
            System.setOut(capture);
        }

        private String text() {
            return bytes.toString(StandardCharsets.UTF_8);
        }

        @Override
        public void close() {
            System.setOut(original);
            capture.close();
        }
    }
}
