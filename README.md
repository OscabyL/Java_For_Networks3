# Java_For_Networks4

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

In the previous part, we created one thread for each client.
Here, we want to limit the number of threads by using a thread pool.

We created two new classes:

- `ClientHandler`: implements the Runnable interface.
- `ThreadPoolTCPServer`: creates and manages the thread pool.

The ClientHandler is similar to our previous ConnectionThread,
but now we use `execute()` instead of `start()`.

```java
ExecutorService threadPool =
        Executors.newFixedThreadPool(poolSize);
```

When a client connects to the server, we use:

```java
threadPool.execute(new ClientHandler(clientSocket, clientId));
```

We first started the server with a pool size of 3.

![Thread pool server](TP5/Diagram/Part5/Step12_01_ThreadPool_Server.png)


### Step 13 - Test with five clients

We launched five clients while keeping the pool size at 3.

The first three clients can communicate with the server normally.

![Client 3 echo](TP5/Diagram/Part5/Step13_01_Client3_Echo.png)

However, when we launched client 4 and client 5, they did not receive
the welcome message.

![Client 5 waiting](TP5/Diagram/Part5/Step13_02_Client5_Waiting.png)

We can see that client 5 is already connected to the server,
but it is still waiting for a free worker thread.

Then we disconnected client 1.

![Client 4 served](TP5/Diagram/Part5/Step13_03_Client4_Served.png)

Client 4 received its welcome message and could communicate
with the server.

We did the same operation with client 2.

![Client 5 served](TP5/Diagram/Part5/Step13_04_Client5_Served.png)

Now client 5 can also send messages and receive the echo.

Compared with Step 5, the main difference is that we do not
create a new thread for every client. In this test, only three
clients can be served at the same time. The other clients
need to wait until a worker thread becomes available.


### Step 14 - Graceful shutdown

Here, we added a `stop` command to the server.

The idea is to stop accepting new clients but allow the
existing clients to finish their communication.

We used `serverSocket.close()` to stop accepting new connections
and `threadPool.shutdown()` to stop accepting new tasks.

Then we tested the stop command while keeping clients connected
to the server.

![Stop command](TP5/Diagram/Part5/Step14_01_Stop_Command.png)

After entering `stop`, we tried to launch another client.

![New connection refused](TP5/Diagram/Part5/Step14_02_New_Connection_Refused.png)

As we can see, the new connection was refused.

Then we sent another message from a client that was already
connected to the server.

![Existing client echo](TP5/Diagram/Part5/Step14_03_Existing_Client_Echo.png)

The client can still receive the echo because closing the
ServerSocket does not close the existing client sockets.

Finally, we disconnected the remaining clients.

![Graceful shutdown](TP5/Diagram/Part5/Step14_04_Graceful_Shutdown.png)

The server stopped successfully after all the clients
disconnected.


### Step 15 - Performance comparison

In this step, we compared the performance of our two servers:

- MultithreadedTCPServer
- ThreadPoolTCPServer

For both tests, we used 200 clients and each client sent
1000 messages. So the expected total number of messages
was 200000.

We used `Thread.activeCount()` to estimate the number of threads
and the following code to measure the heap memory usage.

```java
Runtime runtime = Runtime.getRuntime();

long memoryUsed =
        (runtime.totalMemory() - runtime.freeMemory()) / 1024;
```

During our first test, some connections were refused.
We suspected that the default TCP backlog was too small.

So we increased it to 1024 for both servers.

```java
ServerSocket serverSocket = new ServerSocket(port, 1024);
```

After this modification, we could complete the test.


**a. Multithreaded TCP server**

First, we launched the MultithreadedTCPServer and ran
the LoadTestClient with the following arguments:

```text
localhost 8080 200 1000
```

![Thread per client load test](TP5/Diagram/Part5/Step15_01_ThreadPerClient_LoadTest.png)

![Thread per client statistics](TP5/Diagram/Part5/Step15_02_ThreadPerClient_Stats.png)

We can see that all 200 clients successfully completed
the test, and the server counted 200000 messages.

The maximum observed number of active threads was 202,
and the test took 3895 ms.


**b. Thread pool server**

Then we launched the ThreadPoolTCPServer with a pool size of 10
and repeated the same test.

![Thread pool load test](TP5/Diagram/Part5/Step15_03_ThreadPool_LoadTest.png)

![Thread pool statistics](TP5/Diagram/Part5/Step15_04_ThreadPool_Stats.png)

We obtained the correct number of messages again.

However, this time the maximum observed number of active
threads was only 13, and the test took 4179 ms.


**c. Comparison**

| Parameter | Thread per client | Thread pool |
|---|---:|---:|
| Number of clients | 200 | 200 |
| Successful clients | 200/200 | 200/200 |
| Total messages | 200000 | 200000 |
| Final active clients | 0 | 0 |
| Peak active threads | 202 | 13 |
| Peak heap memory (KB) | 80806 | 80664 |
| Test duration (ms) | 3895 | 4179 |

From our results, we can see that the thread pool uses much
fewer threads than the previous server.

However, the memory usage is almost the same in our test.
This is because we only measured the JVM heap memory,
not the total memory used by the Java process.

The thread pool server was slightly slower in this test.
One possible reason is that some clients had to wait for
an available worker thread.


**d. Open question**

For 10 clients, we would choose the thread-per-client server
because the number of threads is small and each client
can be served directly.

For 10000 clients, we would choose the thread pool.
Creating 10000 threads would consume too many resources.
With a thread pool, we can limit the number of threads
and reuse them.


## Conclusion

In this lab, we learned how to handle multiple TCP clients
using threads. We also observed a race condition and used
AtomicInteger to solve the problem.

Finally, we used a thread pool to reduce the number of threads
and implemented a graceful shutdown for the server.

## Building and running TP5

The Java 21 project is in `TP5/`. Open `TP5/pom.xml` as a Maven project in IntelliJ IDEA and select JDK 21. IntelliJ can run the packaged classes from their `main` methods.

Production code is under `src/main/java/io/github/oscabyl/tp5/`. The `singlethread`, `multithread`, and `threadpool` packages contain the three server versions. The `multithread` package also contains the Part 2 demonstrations. The `loadtest` package contains the load generator, `gui` contains the Swing client, and `common` contains shared Echo and connection code. The tests are in `src/test/java/`.

From the `TP5` directory, run the following command using Maven and Java 21. In IntelliJ, you can also run the Maven `verify` goal.

```text
mvn clean verify
```

This compiles the code, runs the JUnit 5 tests, builds `target/tp5.jar`, and writes the JaCoCo report to `target/site/jacoco/index.html`. Surefire test results are in `target/surefire-reports/`.

### Console and JAR

Start one server in its own terminal. The port is optional and defaults to 8080. The pool size defaults to 3.

```text
java -jar target/tp5.jar single-server 8080
java -jar target/tp5.jar multi-server 8080
java -jar target/tp5.jar pool-server 8080 3
```

Open another terminal for the client. Use `single-client` for the single-threaded server and `multi-client` for the other two servers, which send a welcome message with the client ID.

```text
java -jar target/tp5.jar single-client localhost 8080
java -jar target/tp5.jar multi-client localhost 8080
java -jar target/tp5.jar loadtest localhost 8080 4 20
```

Type `quit` or `/quit` to end a client session. Enter `stop` in the pool server terminal to stop accepting new connections. The pool finishes serving the clients it already accepted and prints the final counters. Run the JAR without arguments to see all modes, including the two Part 2 demos.

### Swing client

```text
java -jar target/tp5.jar gui localhost 8080
```

Enter the server address and port, then click **Connect**. Type a line and click **Send** or press Enter. The transcript shows the server replies, and the status line shows the connection state. Click **Disconnect** to close the connection. The Swing client works with all three server versions. It performs network operations in background threads so the window remains responsive.

### Unit tests and coverage

The tests use real loopback TCP connections and ports assigned by the operating system. They check UTF-8 Echo, client IDs, concurrent counters, queueing and worker reuse, graceful shutdown, invalid arguments, and connection cleanup. The Swing tests also drive the client controls and check the replies from the lab servers.

On Windows with Java 21, the full run completed 21 tests with 0 failures, 0 errors, and 0 skipped. JaCoCo measured 95.72% (649/678) line coverage, 95.75% (2524/2636) instruction coverage, and 86.02% (160/186) branch coverage across all production classes.
