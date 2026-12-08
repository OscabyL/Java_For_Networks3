package io.github.oscabyl.tp5.common;

import java.util.concurrent.atomic.AtomicInteger;

/** Shares client, message and resource statistics among the workers of one server. */
public final class ServerStatistics {
    private final AtomicInteger activeClients = new AtomicInteger();
    private final AtomicInteger totalMessages = new AtomicInteger();
    private int peakThreads;
    private long peakMemory;

    /** Records when a worker starts serving a client. */
    void clientConnected() {
        activeClients.incrementAndGet();
        printThreadStats();
    }

    /** Counts an ordinary message, excluding the quit commands. */
    void messageReceived() {
        totalMessages.incrementAndGet();
    }

    /** Records when a worker finishes serving a client. */
    void clientDisconnected() {
        activeClients.decrementAndGet();
        System.out.println("activeClients = " + getActiveClients() + ", totalMessages = " + getTotalMessages());
        printThreadStats();
    }

    /** Returns the current number of clients being served. */
    public int getActiveClients() {
        return activeClients.get();
    }

    /** Returns the number of ordinary messages received by this server. */
    public int getTotalMessages() {
        return totalMessages.get();
    }

    /** Prints the final pool statistics after the worker threads have finished. */
    public synchronized void printFinalStatistics(int poolSize) {
        System.out.println("\n=== Final server statistics ===\n"
                + "Pool size: " + poolSize
                + "\nFinal activeClients = " + getActiveClients()
                + "\nFinal totalMessages = " + getTotalMessages()
                + "\nPeak threads: " + peakThreads
                + "\nPeak memory: " + peakMemory + " KB"
                + "\nServer stopped successfully.");
    }

    // Part 5 compares thread count and JVM heap usage for the two concurrent servers.
    private synchronized void printThreadStats() {
        Runtime runtime = Runtime.getRuntime();
        int threads = Thread.activeCount();
        long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) / 1024;
        peakThreads = Math.max(peakThreads, threads);
        peakMemory = Math.max(peakMemory, memoryUsed);

        System.out.println("=== Thread statistics ===\n"
                + "Active threads: " + threads
                + "\nMemory used: " + memoryUsed + " KB"
                + "\nPeak threads: " + peakThreads
                + "\nPeak memory: " + peakMemory + " KB");
    }
}
