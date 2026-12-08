package io.github.oscabyl.tp5.gui;

import io.github.oscabyl.tp5.multithread.MultithreadedTCPServer;
import io.github.oscabyl.tp5.singlethread.TCPServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowEvent;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@Timeout(12)
class GUIClientTest {
    private static final String HOST = "127.0.0.1";

    @Test
    void displaysWelcomeEchoAndServerDisconnection() throws Exception {
        try (var server = new MultithreadedTCPServer(0)) {
            server.start();
            GUIClient client = createClient(server.getPort());
            try {
                click(client, "Connect");
                await("welcome", () -> transcript(client).contains("Welcome! Your client ID is 1"));
                onEdt(() -> {
                    var message = field(client, "message");
                    message.setText("réseau ✓");
                    message.postActionEvent();
                    return null;
                });
                await("Unicode echo", () -> transcript(client).contains("Server: " + HOST + ": réseau ✓"));
                assertEquals(1, server.getTotalMessages());

                send(client, "/quit");
                await("server disconnection", () -> transcript(client).contains("Server closed the connection."));
                assertEquals("Disconnected", status(client));
                assertFalse(onEdt(() -> button(client, "Send").isEnabled()));
                await("server resource cleanup", () -> server.getActiveClients() == 0);
                assertEquals(1, server.getTotalMessages());
            } finally {
                click(client, "Disconnect");
            }
        }
    }

    @Test
    void connectsToSingleThreadServerWithoutWaitingForAWelcome() throws Exception {
        try (var server = new TCPServer(0)) {
            server.start();
            GUIClient client = createClient(server.getPort());
            try {
                click(client, "Connect");
                await("connection without welcome", () -> status(client).startsWith("Connected"));
                send(client, "first");
                await("first echo", () -> transcript(client).contains("Server: " + HOST + ": first"));

                onEdt(() -> {
                    button(client, "Disconnect").doClick(0);
                    assertEquals("Disconnected", named(client, JLabel.class, "status").getText());
                    button(client, "Connect").doClick(0);
                    return null;
                });
                await("reconnection", () -> status(client).startsWith("Connected"));
                send(client, "second");
                await("echo after reconnecting", () -> transcript(client).contains("Server: " + HOST + ": second"));
            } finally {
                click(client, "Disconnect");
            }
        }
    }

    @Test
    void invalidInputLeavesConnectionControlsUsable() throws Exception {
        GUIClient client = createClient(8080);
        onEdt(() -> {
            field(client, "address").setText(" ");
            button(client, "Connect").doClick(0);
            assertTrue(named(client, JTextArea.class, "transcript").getText().contains("Enter a server address."));

            field(client, "address").setText(HOST);
            for (String invalidPort : new String[]{"abc", "0", "65536"}) {
                field(client, "port").setText(invalidPort);
                button(client, "Connect").doClick(0);
            }
            assertEquals(3L, named(client, JTextArea.class, "transcript").getText().lines()
                    .filter("Port must be an integer from 1 to 65535."::equals).count());
            assertTrue(button(client, "Connect").isEnabled());
            assertFalse(button(client, "Disconnect").isEnabled());
            assertFalse(button(client, "Send").isEnabled());
            return null;
        });
        assertEquals("Disconnected", status(client));
        GUIClient.main(new String[]{HOST, "8080", "extra"});
        GUIClient.main(new String[]{HOST, "invalid"});
    }

    @Test
    void connectionFailureReturnsToTheDisconnectedState() throws Exception {
        // Reserve a local port without creating a listener so nothing can accept the connection.
        try (var reserved = new Socket()) {
            reserved.bind(new InetSocketAddress(HOST, 0));
            GUIClient client = createClient(reserved.getLocalPort());
            try {
                click(client, "Connect");
                await("connection failure", () -> transcript(client).contains("Connection error:"));
                assertEquals("Disconnected", status(client));
                assertTrue(onEdt(() -> button(client, "Connect").isEnabled()));
            } finally {
                click(client, "Disconnect");
            }
        }
    }

    @Test
    void opensDesktopWindowWithCliArgumentsAndClosesItsLiveConnection() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A desktop is required to show a Swing frame");
        try (var server = new MultithreadedTCPServer(0)) {
            server.start();
            String port = Integer.toString(server.getPort());
            GUIClient.main(new String[]{HOST, port});
            JFrame window = onEdt(() -> Arrays.stream(Frame.getFrames())
                    .filter(JFrame.class::isInstance)
                    .map(JFrame.class::cast)
                    .filter(frame -> frame.isShowing() && "TP5 TCP Echo Client".equals(frame.getTitle()))
                    .findFirst().orElseThrow());
            try {
                GUIClient client = onEdt(() -> (GUIClient) window.getContentPane());
                assertEquals(HOST, onEdt(() -> field(client, "address").getText()));
                assertEquals(port, onEdt(() -> field(client, "port").getText()));
                click(client, "Connect");
                await("desktop welcome", () -> transcript(client).contains("Welcome! Your client ID is 1"));
                onEdt(() -> {
                    window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
                    return null;
                });
                assertFalse(onEdt(window::isDisplayable));
                await("live connection closure", () -> server.getActiveClients() == 0);
                assertEquals("Disconnected", status(client));
            } finally {
                onEdt(() -> {
                    window.dispose();
                    return null;
                });
            }
        }
    }

    private static GUIClient createClient(int port) throws Exception {
        return onEdt(() -> new GUIClient(HOST, port));
    }

    private static void send(GUIClient client, String message) throws Exception {
        onEdt(() -> {
            field(client, "message").setText(message);
            button(client, "Send").doClick(0);
            return null;
        });
    }

    private static void click(GUIClient client, String label) throws Exception {
        onEdt(() -> {
            button(client, label).doClick(0);
            return null;
        });
    }

    private static String transcript(GUIClient client) throws Exception {
        return onEdt(() -> named(client, JTextArea.class, "transcript").getText());
    }

    private static String status(GUIClient client) throws Exception {
        return onEdt(() -> named(client, JLabel.class, "status").getText());
    }

    private static JTextField field(GUIClient client, String name) {
        return named(client, JTextField.class, name);
    }

    private static JButton button(GUIClient client, String label) {
        return Objects.requireNonNull(find(client, JButton.class, button -> label.equals(button.getText())), label);
    }

    private static <T extends Component> T named(Container parent, Class<T> type, String name) {
        return Objects.requireNonNull(find(parent, type, component -> name.equals(component.getName())), name);
    }

    private static <T extends Component> T find(Container parent, Class<T> type, Predicate<T> matches) {
        for (Component component : parent.getComponents()) {
            if (type.isInstance(component) && matches.test(type.cast(component))) {
                return type.cast(component);
            }
            if (component instanceof Container container) {
                T child = find(container, type, matches);
                if (child != null) {
                    return child;
                }
            }
        }
        return null;
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        var task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static void await(String event, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(7);
        while (System.nanoTime() < deadline) {
            if (condition.call()) {
                return;
            }
            Thread.sleep(10);
        }
        fail("Timed out waiting for " + event);
    }
}
