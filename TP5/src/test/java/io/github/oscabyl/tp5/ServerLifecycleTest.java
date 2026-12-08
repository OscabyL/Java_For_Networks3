package io.github.oscabyl.tp5;

import io.github.oscabyl.tp5.multithread.MultithreadedTCPServer;
import io.github.oscabyl.tp5.singlethread.TCPServer;
import io.github.oscabyl.tp5.threadpool.ThreadPoolTCPServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(15)
class ServerLifecycleTest {
    @Test
    void serversUseTheExpectedDefaultsAndRejectInvalidLifecycleTransitions() throws Exception {
        try (TCPServer single = new TCPServer();
             MultithreadedTCPServer multi = new MultithreadedTCPServer();
             ThreadPoolTCPServer unopened = new ThreadPoolTCPServer(0, 1)) {
            assertEquals(8080, single.getPort());
            assertEquals(8080, multi.getPort());
            assertEquals(0, unopened.getPort());
            assertFalse(unopened.awaitStopped(0, TimeUnit.MILLISECONDS));

            unopened.close();
            assertTrue(unopened.awaitStopped(1, TimeUnit.SECONDS));
            assertThrows(IllegalStateException.class, unopened::start);
        }

        try (TCPServer server = new TCPServer(0)) {
            server.start();
            int port = server.getPort();
            assertThrows(IllegalStateException.class, server::start);
            assertEquals(port, server.getPort());
            try (Socket client = connect(port)) {
                assertTrue(client.isConnected());
            }
        }
    }

    @Test
    void consoleLaunchReportsBindErrorsAndRejectsExtraArguments() throws Exception {
        PrintStream originalErrors = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ServerSocket occupied = new ServerSocket(0);
             PrintStream errors = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setErr(errors);
            String port = Integer.toString(occupied.getLocalPort());

            Main.main(new String[]{"single-server", port});
            Main.main(new String[]{"multi-server", port});
            Main.main(new String[]{"pool-server", port, "1"});
            String failures = bytes.toString(StandardCharsets.UTF_8);
            assertEquals(3L, failures.lines().filter(line -> line.startsWith("Server error:")).count(), failures);

            Main.main(new String[]{"single-server", port, "extra"});
            Main.main(new String[]{"multi-server", port, "extra"});
            Main.main(new String[]{"pool-server", port, "1", "extra"});
            String output = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(output.contains("Usage: java -jar tp5.jar single-server"), output);
            assertTrue(output.contains("Usage: java -jar tp5.jar multi-server"), output);
            assertTrue(output.contains("Usage: java -jar tp5.jar pool-server"), output);
        } finally {
            System.setErr(originalErrors);
        }
    }

    @Test
    void interruptingConsoleLaunchClosesEachListenerAndPreservesInterruptStatus() throws Exception {
        InputStream originalInput = System.in;
        PrintStream originalErrors = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (TCPServer single = new TCPServer(0);
             MultithreadedTCPServer multi = new MultithreadedTCPServer(0);
             ThreadPoolTCPServer pool = new ThreadPoolTCPServer(0, 1);
             PrintStream errors = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setIn(new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("Console input unavailable.");
                }
            });
            System.setErr(errors);
            checkInterruptedLaunch(single::launch, single::getPort, () -> true);
            checkInterruptedLaunch(multi::launch, multi::getPort, () -> true);
            checkInterruptedLaunch(pool::launch, pool::getPort, () ->
                    bytes.toString(StandardCharsets.UTF_8).contains("Console error: Console input unavailable."));
        } finally {
            System.setIn(originalInput);
            System.setErr(originalErrors);
        }
    }

    private static void checkInterruptedLaunch(Runnable launch, IntSupplier port, BooleanSupplier ready)
            throws Exception {
        AtomicBoolean interrupted = new AtomicBoolean();
        Thread launcher = Thread.ofVirtual().start(() -> {
            launch.run();
            interrupted.set(Thread.currentThread().isInterrupted());
        });
        try {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
            while (port.getAsInt() == 0 || !ready.getAsBoolean()) {
                assertTrue(System.nanoTime() < deadline, "Server did not start");
                Thread.sleep(10);
            }
            try (Socket client = connect(port.getAsInt())) {
                assertTrue(client.isConnected());
            }
        } finally {
            launcher.interrupt();
            assertTrue(launcher.join(Duration.ofSeconds(5)), "Interrupted server failed to stop");
        }
        assertTrue(interrupted.get(), "Launch did not restore the interrupt flag");
        assertThrows(ConnectException.class, () -> {
            try (Socket client = connect(port.getAsInt())) {
                assertTrue(client.isConnected());
            }
        });
    }

    private static Socket connect(int port) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1_000);
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }
}
