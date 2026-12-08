package io.github.oscabyl.tp5;

import io.github.oscabyl.tp5.gui.GUIClient;
import io.github.oscabyl.tp5.loadtest.LoadTestClient;
import io.github.oscabyl.tp5.multithread.MultithreadedTCPClient;
import io.github.oscabyl.tp5.multithread.MultithreadedTCPServer;
import io.github.oscabyl.tp5.multithread.RunnableTest;
import io.github.oscabyl.tp5.multithread.ThreadTest;
import io.github.oscabyl.tp5.singlethread.TCPClient;
import io.github.oscabyl.tp5.singlethread.TCPServer;
import io.github.oscabyl.tp5.threadpool.ThreadPoolTCPServer;

import java.util.Arrays;

/** Entry point for the executable TP5 JAR. */
public class Main {
    /** Selects a TP5 program and passes the remaining command-line arguments to it. */
    public static void main(String[] args) throws InterruptedException {
        if (args.length == 0) {
            printUsage();
            return;
        }

        String[] programArgs = Arrays.copyOfRange(args, 1, args.length);
        switch (args[0]) {
            case "single-server" -> TCPServer.main(programArgs);
            case "single-client" -> TCPClient.main(programArgs);
            case "multi-server" -> MultithreadedTCPServer.main(programArgs);
            case "multi-client" -> MultithreadedTCPClient.main(programArgs);
            case "pool-server" -> ThreadPoolTCPServer.main(programArgs);
            case "loadtest" -> LoadTestClient.main(programArgs);
            case "gui" -> GUIClient.main(programArgs);
            case "thread-demo" -> ThreadTest.main(programArgs);
            case "runnable-demo" -> RunnableTest.main(programArgs);
            default -> printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("""
                Usage: java -jar tp5.jar <mode> [arguments]
                  single-server [port]         single-client [host] [port]
                  multi-server [port]          multi-client [host] [port]
                  pool-server [port] [size]    gui [host] [port]
                  loadtest [host] [port] [clients] [messages]
                  thread-demo                  runnable-demo
                """);
    }
}
