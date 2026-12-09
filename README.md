# Java_For_Networks3

## Part 1 - Limits of the single-threaded server

### Step 1(a) - Single-threaded server

First, we started our TCPServer from the previous lab on port 8080. Then we connected the first TCPClient and sent a message to the server.

![Client 1 echo](TP5/Diagram/Part1/Step1_01_Client1_Echo.png)

As we can see, the server received the message and sent it back with the IP address of the client.

At this moment, the server is waiting for another message from client 1 in the readLine() method. It cannot go back to accept() before client 1 disconnects.

### Step 1(b) - Connection of a second client

We kept client 1 connected to the server and launched a second client. Then we tried to send a message from client 2.

![Client 2 waiting](TP5/Diagram/Part1/Step1_02_Client2_Waiting.png)

We can see that client 2 is connected to the server but does not receive any response.

To understand this situation, we checked the TCP connections with the following command:

```cmd
netstat -ano -p tcp | findstr ":8080"
```

![TCP connections](TP5/Diagram/Part1/Step1_03_TCP_Connections.png)

Both connections are in the ESTABLISHED state. The connection of client 2 is waiting in the TCP backlog because the server is still dealing with client 1.

Then we disconnected client 1 with the quit command.

![Client 2 echo](TP5/Diagram/Part1/Step1_04_Client2_Echo.png)

After client 1 disconnected, client 2 immediately received its response.

The problem of this server is that it can only deal with one client at a time, even if several TCP connections are established.

### Step 1(c) - CPU usage

We also wanted to know if the server consumes CPU resources when it is waiting for a message.

We used netstat to find the PID of the server and checked its CPU usage in the Windows Task Manager.

![CPU usage](TP5/Diagram/Part1/Step1_05_CPU_Usage.png)

In our case, the CPU usage displayed was 0%.

The reason is that readLine() is a blocking method. The server waits for incoming data instead of continuously checking if a new message has arrived.


## Part 2 - Threads without network

### Step 2 - Creating threads

We created a class ThreadTest which extends the Thread class. Each thread has its own counter and displays its name and counter value every 100 ms.

We launched three threads with start().

![Thread start](TP5/Diagram/Part2/Step2_01_Thread_Start.png)

a. Order of the messages

In our code, we started the threads in the following order:

```java
thread1.start();
thread2.start();
thread3.start();
```

But from the figure, we can see that Thread-3 displays its message first, followed by Thread-2 and Thread-1.

The execution order is not necessarily the same as the starting order. It depends on the thread scheduling.

b. Difference between start() and run()

Then we replaced thread1.start() with thread1.run() and launched the program again.

![Run without start](TP5/Diagram/Part2/Step2_02_Run_Without_Start.png)

This time, we only received the messages from Thread-1.

The difference is that start() creates a new thread which executes the run() method, so the main thread can continue executing the rest of the code.

If we directly call run(), it is just a normal Java method executed by the current thread. In our case, the main thread stays in the loop of Thread-1 and cannot start the other two threads.

c. Thread states

We used getState() to check the state of the thread.

- Before start(): NEW.
- Just after start(): RUNNABLE in our test.
- After interrupt() and join(): TERMINATED is the expected state.

The interrupt() method sends an interruption signal to the thread. The join() method waits until the thread finishes.

### Step 3 - Using Runnable

Here we created another class RunnableTest which implements Runnable instead of extending Thread.

We created three Runnable objects and launched them with three threads.

![Runnable test](TP5/Diagram/Part2/Step3_01_Runnable_Test.png)

As we can see, the result is similar to Step 2. The three threads execute their tasks concurrently.

The advantage of Runnable is that we can separate the task from the thread. Furthermore, a Java class can only extend one class but can implement several interfaces.


## Part 3 - Multithreaded server

### Step 4

We create the threads handler. The idea is that this class will generate one thread by one.

The reason that we use the cleanup process at the end is because the block "finally" will be executed whether a mistake occurs or not.

The cleanup() method closes the client socket when the communication is finished or when an error occurs.

### Step 5

Then we create the server. The idea is the server will call the thread handler several times and generate a new thread for every client.

We use start() to launch the client thread. In this way, the server can go back to accept() and wait for another client without waiting for the current client to disconnect.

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

In this part, we added two counters to our multithreaded server.

- activeClients : number of clients currently being handled by the server.
- totalMessages : total number of messages received by the server.

When a client connects or disconnects, we update activeClients. When the server receives a normal message, we increase totalMessages by 1.

First, we launched one client and sent 3 messages to the server. Then we disconnected the client.

![Shared counters](TP5/Diagram/Part4/Step8_01_Shared_Counters.png)

From the server view, we can see that activeClients = 0 and totalMessages = 3. So the two counters work correctly in this case.

### Step 9 - Load test

Now we want to test the counters with a larger number of clients.

For this reason, we created a new class LoadTestClient to automatically launch several clients and send messages to the server.

In our test:

- Number of clients = 50
- Number of messages per client = 1000
- Total expected messages = 50000

![Load test server result](TP5/Diagram/Part4/Step9_01_Load_Test_Client.png)

Fig : Result of the server after the load test

| Parameter | Expected | Result |
|---|---:|---:|
| activeClients | 0 | 0 |
| totalMessages | 50000 | 49261 |

As we can see, we did not obtain the expected number of messages. There is a difference of 739.

The problem comes from the operation totalMessages++.

For example, if two threads read the same value of totalMessages at almost the same time, both of them can read 100 and then write 101.

| Operation | Thread 1 | Thread 2 |
|---|---|---|
| Read | 100 | 100 |
| Add 1 | 101 | 101 |
| Write | 101 | 101 |

The final result is 101 instead of 102.

This is a race condition. Several threads modify the same variable at the same time and some increments are lost.

NB : It does not mean that 739 TCP messages were lost. The problem is with the counter.

### Step 10 - Using AtomicInteger

To solve the previous problem, we replaced the two int counters with AtomicInteger.

```java
private static final AtomicInteger activeClients =
        new AtomicInteger(0);

private static final AtomicInteger totalMessages =
        new AtomicInteger(0);
```

Then we used the following methods instead of ++ and --.

```java
activeClients.incrementAndGet();
activeClients.decrementAndGet();
totalMessages.incrementAndGet();
```

These methods allow several threads to update the same counter without losing increments.

We launched the same test again.

![Load test with AtomicInteger](TP5/Diagram/Part4/Step10_01_AtomicInteger_Result.png)

From the client view, all 50 clients completed the test in 1645 ms.

The expected number of messages on the server is 50000. This figure only shows the client result, but we also tested the counters with 200 clients in Step 15 and obtained the correct value of 200000 on the server.

Another possible solution is to use synchronized methods.

```java
static synchronized void messageReceived() {
    totalMessages++;
}
```

In this example, only one thread can execute the method at a time. If we use this solution with int counters, all accesses to the shared counters must be protected by the same lock.

### Step 11

a. Why can we use a normal int for nextClientId?

In Step 5, only the main thread of the server changes nextClientId. The client threads just receive their IDs.

So there is no race condition in this case.

It is also possible to assign the ID in the constructor if only the main thread calls this constructor.

If we put this operation inside run(), several threads could modify nextClientId at the same time. In this case, we need AtomicInteger or synchronized.

b. Why is Thread.activeCount() not the exact number of clients?

This method gives an estimation of the active threads in the thread group. It also counts other threads, for example the main thread of the server.

Furthermore, a client thread can still be active while it is closing its connection.

For this reason, we prefer to use our own activeClients counter.


## Part 5 - Thread pool

### Step 12

In the previous part, we created a new thread for every client. The problem is that if we have too many clients, we also need too many threads.

Here, the idea is to use a fixed number of threads which can be reused for different clients.

We created two classes :

- ClientHandler : the task which manages the communication with one client.
- ThreadPoolTCPServer : the server which manages the thread pool.

The ClientHandler is similar to our previous ConnectionThread, but it implements Runnable instead of extending Thread.

We created the thread pool with the following method:

```java
ExecutorService threadPool =
        Executors.newFixedThreadPool(poolSize);
```

When a new client arrives, we send its task to the thread pool.

```java
threadPool.execute(new ClientHandler(clientSocket, clientId));
```

![Thread pool server](TP5/Diagram/Part5/Step12_01_ThreadPool_Server.png)

Fig : Server with a pool of 3 threads

### Step 13

To test the thread pool, we launched 5 clients while the pool size was 3.

The first three clients can communicate with the server normally.

![Client 3 echo](TP5/Diagram/Part5/Step13_01_Client3_Echo.png)

However, client 4 and client 5 cannot receive their welcome messages.

![Client 5 waiting](TP5/Diagram/Part5/Step13_02_Client5_Waiting.png)

Fig : Client 5 is waiting

As we can see, client 5 is already connected to the server. But all 3 worker threads are busy, so the client has to wait.

Then we disconnected client 1.

![Client 4 served](TP5/Diagram/Part5/Step13_03_Client4_Served.png)

Fig : Client 4 can communicate with the server

We did the same operation with client 2.

![Client 5 served](TP5/Diagram/Part5/Step13_04_Client5_Served.png)

Fig : Client 5 can communicate with the server

What we can see is :

- the first 3 clients can communicate with the server at the same time.
- client 4 and client 5 have to wait for a free worker thread.
- when a client disconnects, its worker thread can be used by another client.

Compared to Step 5, we do not need to create a new thread for every client. But in our case, only 3 clients can be served at the same time.

### Step 14

Here we want to stop the server without disconnecting the clients that are already communicating with it.

For this reason, we added a stop command.

We use serverSocket.close() to stop accepting new clients and threadPool.shutdown() to stop accepting new tasks.

Another thread is used to read the stop command because the main thread can be blocked in accept().

First, we connected some clients to the server and entered stop in the server terminal.

![Stop command](TP5/Diagram/Part5/Step14_01_Stop_Command.png)

Then we tried to launch another client.

![New connection refused](TP5/Diagram/Part5/Step14_02_New_Connection_Refused.png)

Fig : New client cannot connect to the server

But what happens to the clients that are already connected?

We sent another message from one of these clients.

![Existing client echo](TP5/Diagram/Part5/Step14_03_Existing_Client_Echo.png)

As we can see, the client can still send a message and receive its echo. Closing the ServerSocket does not close the existing client sockets.

Finally, we disconnected the remaining clients.

![Graceful shutdown](TP5/Diagram/Part5/Step14_04_Graceful_Shutdown.png)

The server waits for all the submitted tasks to finish by using awaitTermination(). Then the server stops normally.

### Step 15

The final test is to compare our two servers with a large number of clients.

In our case, we launched 200 clients and each client sent 1000 messages. So the total expected number of messages was 200000.

We used Thread.activeCount() to estimate the number of threads and Runtime to calculate the heap memory used by the server.

During the first test, we received some connection refused errors. We suspected that the TCP backlog was too small for 200 clients.

We increased the requested backlog to 1024 for both servers.

```java
ServerSocket serverSocket = new ServerSocket(port, 1024);
```

After this modification, we were able to complete the test.

a. MultithreadedTCPServer

First, we launched our server from Part 4 and used LoadTestClient with the following arguments:

```text
localhost 8080 200 1000
```

![Thread per client load test](TP5/Diagram/Part5/Step15_01_ThreadPerClient_LoadTest.png)

Fig : Client side result

![Thread per client statistics](TP5/Diagram/Part5/Step15_02_ThreadPerClient_Stats.png)

Fig : Server side result

All 200 clients completed the test and the server counted 200000 messages.

b. ThreadPoolTCPServer

Then we did the same test with the thread pool server. This time, we set the pool size to 10.

![Thread pool load test](TP5/Diagram/Part5/Step15_03_ThreadPool_LoadTest.png)

Fig : Client side result with a thread pool

![Thread pool statistics](TP5/Diagram/Part5/Step15_04_ThreadPool_Stats.png)

Fig : Server side result with a thread pool

We also obtained 200000 messages with only 10 worker threads.

Here are the results of the two tests.

| Parameter | Multithreaded server | Thread pool server |
|---|---:|---:|
| Number of clients | 200 | 200 |
| Successful clients | 200/200 | 200/200 |
| Total messages | 200000 | 200000 |
| Final active clients | 0 | 0 |
| Peak active threads | 202 | 13 |
| Peak heap memory (KB) | 80806 | 80664 |
| Test duration (ms) | 3895 | 4179 |

What we can see is :

- the number of threads decreased from 202 to 13.
- the heap memory usage is almost the same for the two servers.
- the thread pool server was slightly slower in our test because some clients had to wait for a free thread.

NB : The memory measured here is only the JVM heap memory. It does not represent the total memory used by the Java process.

c. Open question

For 10 clients, we would choose the multithreaded server because the number of threads is small and all clients can be served directly.

For 10000 clients, we would prefer a thread pool to limit the number of threads and reduce their resource consumption. However, some clients will have to wait if all the workers are busy.


## Conclusion

In this lab, we started with a server which can only deal with one client at a time. Then we used threads to allow several clients to communicate at the same time.

We also found a problem when several threads modified the same counter and solved it with AtomicInteger.

Finally, we used a thread pool to limit the number of worker threads and added a stop command to close the server normally.


## Building and running TP5

We used IntelliJ IDEA with Java 21 for this lab.

We also organized our Java files into different packages according to their functions.

The project is in the TP5 folder. To open it in IntelliJ IDEA, we can open TP5/pom.xml as a Maven project and select JDK 21.

### Project structure

The Java source code is in:

```text
TP5/src/main/java/io/github/oscabyl/tp5/
```

We organized the classes into the following packages:

- singlethread : single-threaded TCP server and client.
- multithread : multithreaded server, client and thread demonstrations.
- threadpool : thread pool server and client handler.
- loadtest : automatic load test client.
- gui : graphical client.
- common : common communication and connection code.

The test files are in src/test/java/.

### Compilation and JAR

We used Maven to compile the project, run the tests and generate the JAR file.

From the TP5 directory:

```cmd
mvn clean verify
```

It is also possible to run the verify goal directly from Maven in IntelliJ IDEA.

After the compilation, the JAR file can be found here:

```text
target/tp5.jar
```

### How to run the server and client

We can launch the different servers with the following commands.

Single-threaded server:

```cmd
java -jar target/tp5.jar single-server 8080
```

Multithreaded server:

```cmd
java -jar target/tp5.jar multi-server 8080
```

Thread pool server:

```cmd
java -jar target/tp5.jar pool-server 8080 3
```

The default port is 8080 and the default pool size is 3.

Only one server should be launched on the same port at a time.

Then we can open another terminal to launch the client.

For the single-threaded server:

```cmd
java -jar target/tp5.jar single-client localhost 8080
```

For the multithreaded server and thread pool server:

```cmd
java -jar target/tp5.jar multi-client localhost 8080
```

To launch a load test with 4 clients and 20 messages per client:

```cmd
java -jar target/tp5.jar loadtest localhost 8080 4 20
```

We use quit or /quit to disconnect a client.

For the thread pool server, we use stop to close the server after the accepted client tasks finish.

We can also launch the JAR without arguments to see the available commands, including the thread demonstrations from Part 2.

### GUI client

We added a graphical client using Java Swing.

To launch the GUI:

```cmd
java -jar target/tp5.jar gui localhost 8080
```

We can enter the IP address and port of the server and then click Connect.

After the connection is established, we can enter a message and click Send or press Enter. The response from the server is displayed in the window.

We can also see the connection status and use Disconnect to close the connection.

The GUI client works with our three versions of the server. We used background threads for the network operations so that the window does not freeze during the communication.

### Unit tests and code coverage

We used JUnit 5 to test our program.

The tests cover the TCP communication, client IDs, shared counters, multiple clients, thread pool, graceful shutdown, invalid arguments and connection cleanup.

We also tested the Swing client and the messages exchanged with the server.

For the network tests, we used localhost and let the operating system choose available ports to avoid port conflicts.

We launched all the tests with:

```cmd
mvn clean verify
```

We obtained the following results on Windows with Java 21.

| Parameter | Result |
|---|---:|
| Number of tests | 21 |
| Failures | 0 |
| Errors | 0 |
| Skipped tests | 0 |

We used JaCoCo to check the code coverage of our Java classes.

| Coverage | Result |
|---|---:|
| Line coverage | 95.72% (649/678) |
| Instruction coverage | 95.75% (2524/2636) |
| Branch coverage | 86.02% (160/186) |

The coverage report can be found in:

```text
target/site/jacoco/index.html
```

The JUnit test results are in target/surefire-reports/.
