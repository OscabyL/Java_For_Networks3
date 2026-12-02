/**
 * 测试 Java 多线程的基本工作原理。
 */
public class ThreadTest extends Thread {

    // 每个线程拥有自己的计数器
    private int counter = 0;

    /**
     * 设置线程名称。
     *
     * @param name 线程名称
     */
    public ThreadTest(String name) {
        super(name);
    }

    /**
     * 线程启动后执行的任务。
     */
    @Override
    public void run() {

        while (true) {

            // 显示当前线程的名称和计数值
            System.out.println(getName() + ": " + counter++);

            try {

                // 当前线程暂停 100 毫秒
                Thread.sleep(100);

            } catch (InterruptedException e) {

                // 收到中断信号后结束线程
                return;
            }
        }
    }

    /**
     * 创建并测试多个线程。
     *
     * @param args 命令行参数
     * @throws InterruptedException 主线程被中断
     */
    public static void main(String[] args)
            throws InterruptedException {

        // 创建三个线程
        ThreadTest thread1 = new ThreadTest("Thread-1");
        ThreadTest thread2 = new ThreadTest("Thread-2");
        ThreadTest thread3 = new ThreadTest("Thread-3");

        // 查看启动前的状态
        System.out.println("Before start: "
                + thread1.getState());

        // 启动三个线程
        thread1.start();

        // 查看启动后的状态
        System.out.println("After start: "
                + thread1.getState());

        thread2.start();
        thread3.start();

        // 主线程等待 1 秒，让三个线程执行
        Thread.sleep(1000);

        // 向三个线程发送中断信号
        thread1.interrupt();
        thread2.interrupt();
        thread3.interrupt();

        // 等待三个线程全部结束
        thread1.join();
        thread2.join();
        thread3.join();

        // 查看结束后的线程状态
        System.out.println("After interrupt and join: "
                + thread1.getState());

        System.out.println("All threads finished.");
    }
}