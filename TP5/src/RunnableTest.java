/**
 * 使用 Runnable 接口实现多线程。
 */
public class RunnableTest implements Runnable {

    // 每个任务拥有自己的计数器
    private int counter = 0;

    /**
     * 定义线程需要执行的任务。
     */
    @Override
    public void run() {

        while (true) {

            // 获取当前正在执行任务的线程名称
            System.out.println(
                    Thread.currentThread().getName()
                            + ": " + counter++
            );

            try {

                // 暂停当前线程 100 毫秒
                Thread.sleep(100);

            } catch (InterruptedException e) {

                // 收到中断信号后结束任务
                return;
            }
        }
    }

    /**
     * 测试 Runnable 接口。
     *
     * @param args 命令行参数
     * @throws InterruptedException 主线程被中断
     */
    public static void main(String[] args)
            throws InterruptedException {

        // 创建三个线程，并分别分配任务
        Thread thread1 = new Thread(
                new RunnableTest(), "Runnable-1");

        Thread thread2 = new Thread(
                new RunnableTest(), "Runnable-2");

        Thread thread3 = new Thread(
                new RunnableTest(), "Runnable-3");

        // 启动线程
        thread1.start();
        thread2.start();
        thread3.start();

        // 让线程运行 1 秒
        Thread.sleep(1000);

        // 中断三个线程
        thread1.interrupt();
        thread2.interrupt();
        thread3.interrupt();

        // 等待所有线程结束
        thread1.join();
        thread2.join();
        thread3.join();

        System.out.println("All threads finished.");
    }
}