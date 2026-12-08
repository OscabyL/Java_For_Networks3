package io.github.oscabyl.tp5.multithread;

/**
 * Demonstrates multithreading using the Runnable interface.
 */
public class RunnableTest implements Runnable {

    // Each task has its own counter.
    private int counter = 0;

    /**
     * Defines the task to be executed by the thread.
     */
    @Override
    public void run() {

        while (true) {

            // Get the name of the thread running the task.
            System.out.println(
                    Thread.currentThread().getName()
                            + ": " + counter++
            );

            try {

                // Pause the current thread for 100 ms.
                Thread.sleep(100);

            } catch (InterruptedException e) {

                // End the task when an interruption is received.
                return;
            }
        }
    }

    /**
     * Tests the Runnable interface.
     *
     * @param args command-line arguments
     * @throws InterruptedException if the main thread is interrupted
     */
    public static void main(String[] args)
            throws InterruptedException {

        // Create three threads and assign a task to each one.
        Thread thread1 = new Thread(
                new RunnableTest(), "Runnable-1");

        Thread thread2 = new Thread(
                new RunnableTest(), "Runnable-2");

        Thread thread3 = new Thread(
                new RunnableTest(), "Runnable-3");

        // Start the threads.
        thread1.start();
        thread2.start();
        thread3.start();

        // Let the threads run for one second.
        Thread.sleep(1000);

        // Interrupt the three threads.
        thread1.interrupt();
        thread2.interrupt();
        thread3.interrupt();

        // Wait for all threads to finish.
        thread1.join();
        thread2.join();
        thread3.join();

        System.out.println("All threads finished.");
    }
}
