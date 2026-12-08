# Java_For_Networks3

## Part 1 - Limits of the single-threaded server

### Step 1(a) - Single-threaded server

First, we started our TCPServer from the previous lab on port 8080. Then we connected the first TCPClient and sent a message to the server.

![Client 1 echo](TP5/Diagram/Part1/Step1_01_Client1_Echo.png)

As shown in the figure, the server received the message and returned it with the IP address of the client.

The server is now blocked in the `readLine()` method, waiting for another message from the first client. It cannot return to `accept()` until the current client disconnects.

### Step 1(b) - Connection of a second client

If we keep running first client, then we started a second TCPClient and tried to send another message.

![Client 2 waiting](TP5/Diagram/Part1/Step1_02_Client2_Waiting.png)

We can see that the second client is connected to the server, but it does not receive a response, it's in waiting state.

we checked the TCP connections using the following command on Windows:

```cmd
netstat -ano -p tcp | findstr ":8080"
```

![TCP connections](TP5/Diagram/Part1/Step1_03_TCP_Connections.png)

Both TCP connections are in the `ESTABLISHED` state. However, the second connection is still waiting in the backlog because the server is handling the first client.

Then we disconnected the first client using the `quit` command.

![Client 2 echo](TP5/Diagram/Part1/Step1_04_Client2_Echo.png)

After the first client disconnected, the second client received its response. This confirms that our server can only handle one client at a time.

### Step 1(c) - CPU usage

We also checked the CPU usage of the server while it was waiting for a message. We used the `netstat` command to find the PID of the server and then checked the corresponding Java process in the Windows Task Manager.

![CPU usage](TP5/Diagram/Part1/Step1_05_CPU_Usage.png)

In our test, the CPU usage displayed was 0%. This is because `readLine()` is a blocking operation. The server waits for incoming data instead of continuously checking for new messages.


## Part 2 - Threads without network

### Step 2 - Creating threads

In this part, we created a class `ThreadTest` which extends the `Thread` class. Each thread has its own counter and displays its name, and we set the counter value every 100 ms.

We started three threads using the `start()` method and obtained the following result.

![Thread start](TP5/Diagram/Part2/Step2_01_Thread_Start.png)

**a. Order of the messages**

We found that the output order is different from our code order. In our code, we wrote the order as thread1.start(),thread2.start(),thread3.start(), while the output shows Thread-3 first, followed by Thread-2 and Thread-1. It's obvious thread of start order not depend on thread of execute order. It depends on Thread Scheduling.

**b. Difference between start() and run()**

Then we replaced `thread1.start()` with `thread1.run()` and ran the program again.

![Run without start](TP5/Diagram/Part2/Step2_02_Run_Without_Start.png)

As this results showing us, we can analysis that start () function is create a new thread which execute a new run () function, and our main() function can still run the rest part of code.

In contrast, the run() function calling a common Java method, do not create a new thread but runs directly in the current thread.

**c. Thread states**

We used the `getState()` method to check the state of the thread at different moments.

- Before `start()`: `NEW`.
- Just after `start()`: `RUNNABLE`.
- After `interrupt()` and `join()`: the expected state is `TERMINATED`.

The `interrupt()` method sends an interruption signal to the thread, and `join()` waits until the thread has finished.

### Step 3 - Using Runnable

For the second test, we created a class `RunnableTest` which implements the `Runnable` interface instead of extending the `Thread` class.

We created three threads, each with its own Runnable object.

![Runnable test](TP5/Diagram/Part2/Step3_01_Runnable_Test.png)

As shown in the figure, we obtained a similar result to the previous test. The three threads execute concurrently and have independent counters.

The advantage of using Runnable is that a Java class can only extend one class but can implement several interfaces. It also allows us to separate the task from the thread that executes it.


## Part 3 - Multithreaded server

### Step 4

We create the threads handler. The idea is that this class will generate one thread by one.

The reason that we use the cleanup process at the end is because the block "finally" will be executed whether a mistake occurs or not.

The `cleanup()` method closes the client Socket and releases its resources, even if an exception occurs during the communication. This avoids resource leaks on the server.

### Step 5

Then we create the server. The idea is the server will call the thread handler several times and generate a new thread for every client.

The main difference compared to Part 1 is that we use `start()` to launch a new thread for each client. The main thread can return to `accept()` without waiting for the current client to disconnect.

### Step 6

After we created the server and the thread handler, we tested the server with the management of one client.

![Multi_TCP_CLient.png](TP5/Diagram/Part3/Multi_TCP_CLient.png)

As we can see (above), it is possible from the client to be connected to the server, to send a message and to use the "quit" command. From the server view, we receive the client message and when the client leave it does not shutdown the connection. It just wait until another clien arrives.

![Multi_TCP_Server_view.png](TP5/Diagram/Part3/Multi_TCP_Server_view.png)

We also tested the communication with another implementation of the client. After connecting to the server, the client received a welcome message containing its ID.

![Client welcome and echo](TP5/Diagram/Part3/Step6_01_Client_Welcome_Echo.png)

On the server side, we can also observe the connection and disconnection times of the client.

![Client disconnection](TP5/Diagram/Part3/Step6_02_Client_Disconnection.png)

### Step 7

The final test is to use several clients at the same time !

In our case, we launch 3 clients that connects themself to the server. Here is the discussion of client 1, 2 and 3 and all the messages appearing in the server terminal.

![Client_Speech1.png](TP5/Diagram/Part3/Client_Speech1.png)

Fig : Exchanges from client 1 to the server

![Client_Speech2.png](TP5/Diagram/Part3/Client_Speech2.png)

Fig : Exchanges from client 2 to the server

![Client_Speech3.png](TP5/Diagram/Part3/Client_Speech3.png)

Fig : Exchanges from client 3 to the server

![Client_Handling_Server.png](TP5/Diagram/Part3/Client_Handling_Server.png)

Fig : Server view of all the exchanges

What we can see is :

- the clients can send messages to the server and receive an echo of their own messges but not from the other.
- the server is able to manage all the messages and display the ID of all the clients. Each client has a unique ID (1, 2 and 3).
- the number of thread is increasing when the client connest and decrease when they leave. NB : the total number does not begin at 1 because the method Thread.activeCount() is not only counting the client threads but also all the other ones (for instance the one of the server)

We repeated the test with three clients and obtained similar results.

![Three clients echo](TP5/Diagram/Part3/Step7_01_Three_Clients_Echo.png)

![Server with multiple clients](TP5/Diagram/Part3/Step7_02_Server_Multiple_Clients.png)

Unlike in Part 1, the three clients can communicate with the server without waiting for each other to disconnect.

Furthermore. We see in the two following figures that after client 3 disconnect disconnect himself, it comes back and took a new ID. Indeed, it is now considered as client 4.

![Reconnect_client.png](TP5/Diagram/Part3/Reconnect_client.png)

Fig : Client 3 connect back

![Reconnect_Server.png](TP5/Diagram/Part3/Reconnect_Server.png)

Fig : Client 3 connect back and takes ID = 4.

We obtained the same result in another test. The server assigns a new ID for every new connection instead of reusing the previous one.

![Client reconnection](TP5/Diagram/Part3/Step7_03_Client_Reconnection.png)

**Abrupt disconnection**

We also wanted to check what happens if a client disconnects without using the `quit` command. We directly stopped one client in IntelliJ IDEA and continued sending messages from the other clients.

![Abrupt disconnection](TP5/Diagram/Part3/Step7_04_Abrupt_Disconnection.png)

The other clients can still communicate with the server because each client is handled by an independent thread.

**Verification of TCP connections**

After disconnecting a client, we checked the TCP connections using the following command on Windows:

```cmd
netstat -ano -p tcp | findstr ":8080"
```

![TCP connections](TP5/Diagram/Part3/Step7_05_TCP_Connections.png)

We can see that the server is still in the `LISTENING` state on port 8080, while the remaining connections are in the `ESTABLISHED` state.

We also used the following command to observe the TCP connection states every second:

```cmd
netstat -ano -p tcp 1 | findstr ":8080"
```

![TCP TIME_WAIT](TP5/Diagram/Part3/Step7_06_TCP_Time_Wait.png)

After disconnecting another client, we observed that the connection associated with port 64779 entered the `TIME_WAIT` state, while the client using port 55277 was still connected.

The `TIME_WAIT` state is a normal part of the TCP connection termination process. It prevents delayed packets from an old connection from interfering with a new connection and allows the final ACK to be sent again if necessary.


## Part 4 - Thread safety

### Step 8 - Shared counters

In this part, we added two static integer variables to our `MultithreadedTCPServer`:

- `activeClients`: number of clients currently being handled by the server.
- `totalMessages`: total number of messages received from all clients.

The first counter is incremented when a client connects and decremented when it disconnects. The second counter is incremented each time the server receives a normal message.

First, we tested the counters with only one client. We sent three messages and then disconnected using the `quit` command.

![Shared counters](TP5/Diagram/Part4/Step8_01_Shared_Counters.png)

As shown in the figure, `activeClients` is equal to 0 and `totalMessages` is equal to 3. Both values are correct.

### Step 9 - Load test and race condition

To test the server with a larger number of clients, we created a new class called `LoadTestClient`. This program automatically creates N client threads, and each client sends M messages to the server.

For our test, we used:

- Number of clients: N = 50
- Messages per client: M = 1000
- Expected total messages: 50 x 1000 = 50000

![Load test server result](TP5/Diagram/Part4/Step9_01_Load_Test_Client.png)

At the end of the test, we obtained the following values on the server:

| Parameter | Expected value | Actual value |
|---|---:|---:|
| activeClients | 0 | 0 |
| totalMessages | 50000 | 49261 |

We can see that the number of active clients is correct, but the total number of messages is not. There is a difference of 739 between the expected and actual values.

**Why does this problem occur?**

The instruction `totalMessages++` is not an atomic operation. It consists of three operations: reading the current value, adding 1 and writing the new value.

For example, if two threads execute this instruction at the same time:

| Operation | Thread 1 | Thread 2 |
|---|---|---|
| Read | 100 | 100 |
| Increment | 101 | 101 |
| Write | 101 | 101 |

The final value is 101 instead of 102. One increment is lost because both threads read the same initial value.

This problem is called a race condition. The result depends on the order in which the threads access and modify the shared variable.

The difference in our test does not necessarily mean that TCP messages were lost. It means that some updates of the shared counter were lost.

### Step 10 - Using AtomicInteger

To solve this problem, we replaced the two integer counters with `AtomicInteger`.

```java
private static final AtomicInteger activeClients =
        new AtomicInteger(0);

private static final AtomicInteger totalMessages =
        new AtomicInteger(0);
```

Instead of using `++` and `--`, we used the following methods:

```java
activeClients.incrementAndGet();
activeClients.decrementAndGet();
totalMessages.incrementAndGet();
```

These methods perform atomic operations. Therefore, several threads can modify the same counter without losing updates.

Then we ran the load test again with the same parameters.

![Load test with AtomicInteger](TP5/Diagram/Part4/Step10_01_AtomicInteger_Result.png)

As shown in the figure, all 50 clients successfully completed the test. Each client sent 1000 messages and received the corresponding responses. The total duration of the test was 1645 ms.

The expected final values on the server are `activeClients = 0` and `totalMessages = 50000`. This screenshot only shows the client-side result.

In Step 15, we also tested the server using AtomicInteger with 200 clients. The server correctly counted all 200000 messages, as shown in the results of Part 5.

**Another solution**

Another solution is to use the `synchronized` keyword.

```java
static synchronized void messageReceived() {
    totalMessages++;
}
```

With synchronized methods, only one thread can execute the protected operation at a time. The other threads have to wait until the lock is released.

To protect both counters, all their accesses must use the same lock.

### Step 11 - Questions

**a. Why was it safe to use a plain int for nextClientId?**

In Step 5, `nextClientId` was only modified by the main thread. The worker threads received their client IDs but did not modify the shared counter. Therefore, there was no race condition.

It would also be safe to assign the ID in the constructor of `ConnectionThread`, as long as the constructor is only called by the main thread.

However, if the ID is assigned inside the `run()` method, several worker threads could modify the same counter concurrently. In this case, we would need to use AtomicInteger or synchronization.

**b. Why is Thread.activeCount() only an estimate of the number of connected clients?**

The `Thread.activeCount()` method returns an estimate of the number of active threads in the current thread group and its subgroups.

It does not only count the client threads. It can also include the main thread and other threads.

Moreover, a worker thread may still be active while it is closing the connection and releasing its resources.

For this reason, using a separate counter such as `activeClients` is more appropriate for counting the clients being handled by the server.


## Part 5 - Thread pool

### Step 12 - Creating a thread pool

In the previous part, we created a new thread for each client. If a large number of clients connect to the server, we need to create many threads.

The idea of a thread pool is to use a limited number of worker threads and reuse them for different clients.

In this step, we created two classes:

- `ClientHandler`, which implements the Runnable interface.
- `ThreadPoolTCPServer`, which manages the thread pool.

The ClientHandler is similar to our previous ConnectionThread, but it does not extend the Thread class anymore.

We used the following method to create the thread pool:

```java
ExecutorService threadPool =
        Executors.newFixedThreadPool(poolSize);
```

When a new client connects, the server creates a ClientHandler and submits it to the thread pool.

```java
ClientHandler handler =
        new ClientHandler(clientSocket, clientId);

threadPool.execute(handler);
```

If a worker thread is available, it can start handling the client. Otherwise, the task will wait in the queue.

First, we started our server with a pool size of 3.

![Thread pool server](TP5/Diagram/Part5/Step12_01_ThreadPool_Server.png)

As we can see, the server is listening on port 8080 and the pool size is 3.


### Step 13 - Test with five clients

In this step, we wanted to see what happens when the number of clients is greater than the number of worker threads.

We kept the pool size at 3 and connected five clients to the server.

The first three clients can send messages and receive their echo normally.

![Client 3 echo](TP5/Diagram/Part5/Step13_01_Client3_Echo.png)

For example, client 3 received its welcome message and sent the message "3". The server returned the correct response.

However, when client 4 and client 5 connect to the server, there are no available worker threads.

![Client 5 waiting](TP5/Diagram/Part5/Step13_02_Client5_Waiting.png)

As shown in the figure, client 5 is connected to localhost:8080, but it does not receive the welcome message.

The TCP connection is established, but the ClientHandler task is waiting in the queue of the thread pool.

Then we disconnected one of the first three clients to release a worker thread.

![Client 4 served](TP5/Diagram/Part5/Step13_03_Client4_Served.png)

Client 4 received its welcome message with ID 4 and received the response to its message.

We repeated the same operation to release another worker thread.

![Client 5 served](TP5/Diagram/Part5/Step13_04_Client5_Served.png)

Now client 5 can also communicate with the server normally.

From this test, we can see that a worker thread is not only used for one client. After a client disconnects, the thread becomes available to handle another client.

**Comparison with the server of Step 5**

| Parameter | Thread per client | Thread pool |
|---|---|---|
| Number of clients | 5 | 5 |
| Worker threads | 5 | 3 |
| Client 4 | Served directly | Waiting |
| Client 5 | Served directly | Waiting |
| Thread reuse | No | Yes |

In Step 5, the server creates a new thread for each client. Therefore, all five clients can communicate with the server at the same time.

In our thread pool server, only three clients can be handled at the same time. Client 4 and client 5 have to wait until a worker thread becomes available.

The advantage is that the number of worker threads is limited even if more clients connect to the server.


### Step 14 - Graceful shutdown

In this step, we added a `stop` command to close the server without directly interrupting the clients that are already connected.

We created another thread to read the commands from the server console because the main thread may be blocked in the `accept()` method.

We used three main methods:

- `serverSocket.close()` to stop accepting new TCP connections.
- `threadPool.shutdown()` to stop accepting new tasks.
- `awaitTermination()` to wait until all submitted tasks have finished.

First, we connected clients to the server. Then we entered the `stop` command in the server console.

![Stop command](TP5/Diagram/Part5/Step14_01_Stop_Command.png)

We can see that the server received the stop command and stopped accepting new connections. However, the server was still running because some clients were still connected.

Then we tried to connect a new client.

![New connection refused](TP5/Diagram/Part5/Step14_02_New_Connection_Refused.png)

The new connection was refused because the ServerSocket was already closed.

After that, we went back to a client that was connected before the stop command and sent another message.

![Existing client echo](TP5/Diagram/Part5/Step14_03_Existing_Client_Echo.png)

As we can see, the message "Still connected" was received by the server and the client received its echo.

This is because the ServerSocket and the client Socket are different objects. Closing the ServerSocket does not close the connections that were already accepted.

Finally, we disconnected the remaining clients.

![Graceful shutdown](TP5/Diagram/Part5/Step14_04_Graceful_Shutdown.png)

At the end of our test, we obtained:

- Final activeClients = 0
- Final totalMessages = 1

The server displayed "Server stopped successfully".

This means that the server waited until the clients finished their communication before closing.

Compared to directly stopping the Java program, this solution allows the existing clients to finish their tasks without being interrupted.


### Step 15 - Performance comparison

In the final step, we compared the performance of the MultithreadedTCPServer and the ThreadPoolTCPServer.

We added a method called `printThreadStats()` to both servers to display the number of active threads and the JVM heap memory usage.

```java
Runtime runtime = Runtime.getRuntime();

int threads = Thread.activeCount();

long memoryUsed =
        (runtime.totalMemory() - runtime.freeMemory()) / 1024;
```

We also recorded the maximum observed thread count and heap memory usage during the test.

For both servers, we used the same LoadTestClient with the following parameters:

- Number of clients: N = 200
- Messages per client: M = 1000
- Expected total messages: 200 x 1000 = 200000
- Server port: 8080
- Thread pool size: 10

**Connection problem during the first test**

During our first test with 200 clients, we received several "Connection refused" errors.

Since many clients tried to connect to the server at almost the same time, we suspected that the default TCP backlog was too small.

To solve this problem, we increased the requested backlog size to 1024.

```java
ServerSocket serverSocket = new ServerSocket(port, 1024);
```

After this modification, we were able to complete the load test successfully.

We used the same backlog value for both servers to make the comparison under similar conditions.


**a. Thread-per-client server**

First, we started the MultithreadedTCPServer and ran the LoadTestClient.

The program arguments for the LoadTestClient were:

```text
localhost 8080 200 1000
```

![Thread per client load test](TP5/Diagram/Part5/Step15_01_ThreadPerClient_LoadTest.png)

As shown in the figure, all 200 clients successfully completed the test.

The test duration was 3895 ms.

Then we checked the statistics on the server side.

![Thread per client statistics](TP5/Diagram/Part5/Step15_02_ThreadPerClient_Stats.png)

We obtained the following results:

- Final activeClients = 0
- Final totalMessages = 200000
- Peak threads = 202
- Peak memory = 80806 KB

The total number of messages is correct.

We can also see that the maximum observed number of active threads is 202. This is because the server creates one worker thread for each client, and Thread.activeCount() also counts other active threads.


**b. Thread pool server**

Then we stopped the MultithreadedTCPServer and started the ThreadPoolTCPServer.

We used the following program arguments for the server:

```text
8080 10
```

The pool size was 10, and we kept the same parameters for the LoadTestClient.

![Thread pool load test](TP5/Diagram/Part5/Step15_03_ThreadPool_LoadTest.png)

All 200 clients successfully completed the test.

This time, the test duration was 4179 ms.

After the test, we entered the `stop` command in the server console to close the server and display the final statistics.

![Thread pool statistics](TP5/Diagram/Part5/Step15_04_ThreadPool_Stats.png)

We obtained:

- Final activeClients = 0
- Final totalMessages = 200000
- Peak threads = 13
- Peak memory = 80664 KB

We can see that the thread pool server also received all 200000 messages correctly.

Although we only used 10 worker threads, the maximum observed number of active threads is 13 because Thread.activeCount() also counts other threads, such as the main thread and the console thread.


**c. Comparison of the results**

The results of our two tests are shown in the following table.

| Parameter | Thread per client | Thread pool |
|---|---:|---:|
| Number of clients | 200 | 200 |
| Messages per client | 1000 | 1000 |
| Successful clients | 200/200 | 200/200 |
| Expected messages | 200000 | 200000 |
| Final message count | 200000 | 200000 |
| Final active clients | 0 | 0 |
| Peak active threads | 202 | 13 |
| Peak heap memory (KB) | 80806 | 80664 |
| Test duration (ms) | 3895 | 4179 |

**Thread count**

The maximum observed number of active threads decreased from 202 to 13.

The reduction is:

```text
(202 - 13) / 202 x 100 = 93.56%
```

This is the main advantage that we observed with the thread pool.

Instead of creating 200 worker threads, the server can reuse only 10 worker threads to handle all the clients.

**Memory usage**

The peak heap memory usage was 80806 KB for the multithreaded server and 80664 KB for the thread pool server.

The difference is only 142 KB. So in our test, there is almost no difference in the observed heap memory usage.

One reason is that our measurement only shows the JVM heap memory. It does not include all the memory used by the Java process, for example the native stack memory of each thread.

Therefore, we cannot conclude that the total memory usage of the two servers is the same.

**Execution time**

The thread-per-client server completed the test in 3895 ms, while the thread pool server took 4179 ms.

The difference is:

```text
4179 - 3895 = 284 ms
```

In our test, the thread pool server was slightly slower.

This can be explained by the limited number of worker threads. When all 10 workers are busy, the other clients must wait before they can be handled.

From these results, we can see that a thread pool does not always improve the execution time. Its main advantage is to limit the number of worker threads.

These results correspond to one recorded test for each server. The execution time and memory usage may change if we repeat the tests.


**d. Which architecture would we choose for 10 clients? For 10000 clients?**

For 10 clients, we would choose the thread-per-client server.

The number of clients is small, so creating one thread for each client is not a big problem. Also, each client can be handled directly without waiting for a worker thread.

For 10000 clients, we would choose the thread pool between the two architectures.

Creating 10000 threads can require a large amount of resources and increase the cost of thread scheduling.

The thread pool limits the number of worker threads and allows us to reuse them.

However, if the clients keep their connections open for a long time, a fixed-size thread pool can also have a long waiting queue.

For a real server with many long-lived connections, we could also consider non-blocking communication using Java NIO.


## Conclusion

In this lab, we first studied the limitations of a single-threaded TCP server. We found that it could only handle one client at a time.

Then we learned how to create threads using the Thread class and the Runnable interface.

We implemented a multithreaded TCP server to allow several clients to communicate with the server at the same time.

During the load test, we observed a race condition when several threads modified the same counter. We used AtomicInteger to solve this problem.

Finally, we implemented a thread pool and added a graceful shutdown mechanism.

From our final experiment, we found that the thread pool could handle the same number of clients and messages with much fewer threads, although the execution time was slightly longer.

This lab helped us understand the differences between a single-threaded server, a multithreaded server and a thread pool server.
