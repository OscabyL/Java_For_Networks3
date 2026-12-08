package io.github.oscabyl.tp5.multithread;

/**
 * Demonstrates the basics of Java multithreading.
 */
public class ThreadTest extends Thread {

    // Each thread has its own counter.
    private int counter = 0;

    /**
     * Sets the thread name.
     *
     * @param name the thread name
     */
    public ThreadTest(String name) {
        super(name);
    }

    /**
     * Defines the task executed after the thread starts.
     */
    @Override
    public void run() {

        while (true) {

            // Display the current thread name and counter value.
            System.out.println(getName() + ": " + counter++);

            try {

                // Pause the current thread for 100 ms.
                Thread.sleep(100);

            } catch (InterruptedException e) {

                // End the thread when an interruption is received.
                return;
            }
        }
    }

    /**
     * Creates and tests multiple threads.
     *
     * @param args command-line arguments
     * @throws InterruptedException if the main thread is interrupted
     */
    public static void main(String[] args)
            throws InterruptedException {

        // Create three threads.
        ThreadTest thread1 = new ThreadTest("Thread-1");
        ThreadTest thread2 = new ThreadTest("Thread-2");
        ThreadTest thread3 = new ThreadTest("Thread-3");

        // Check the state before starting.
        System.out.println("Before start: "
                + thread1.getState());

        // Start the three threads.
        thread1.start();

        // Check the state after starting.
        System.out.println("After start: "
                + thread1.getState());

        thread2.start();
        thread3.start();

        // The main thread waits for one second while the three threads run.
        Thread.sleep(1000);

        // Send an interruption signal to all three threads.
        thread1.interrupt();
        thread2.interrupt();
        thread3.interrupt();

        // Wait for all three threads to finish.
        thread1.join();
        thread2.join();
        thread3.join();

        // Check the thread state after termination.
        System.out.println("After interrupt and join: "
                + thread1.getState());

        System.out.println("All threads finished.");
    }
}
