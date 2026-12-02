# Java_For_Networks3

## Part 1 Limits of the single-threaded server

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

We found that the output order is different from our code order. In our code, we wrote the order as thread1.start(),thread2.start(),thread3.start(), while the output shows Thread-3 first, followed by Thread-2 and Thread-1.It's obvious thread of start order not depend on thread of execute order. It depends on Thread Scheduling.

**b. Difference between start() and run()**

Then we replaced `thread1.start()` with `thread1.run()` and ran the program again.

![Run without start](TP5/Diagram/Part2/Step2_02_Run_Without_Start.png)

As this results showing us, we can analysis that start () funciton is create a new thread which execute a new run () function, and our main() function can still run the rest part of code.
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


## Part 3

## Part 3 - Multithreaded server

### Step 4 - ConnectionThread

In this part, we created a class `ConnectionThread` which extends the `Thread` class. Each thread has its own Socket and client ID and is responsible for the communication with one client.

We also used `LocalDateTime.now()` to display the connection and disconnection times of each client.

**Why must cleanup() be called in a finally block?**

The `finally` block is executed whether the communication ends normally or an exception occurs. By calling `cleanup()` inside this block, we make sure that the Socket is closed in both situations. Otherwise, some resources could remain allocated after the client disconnects.

### Step 5 - MultithreadedTCPServer

Then we created a new class `MultithreadedTCPServer`. The main difference compared to our previous TCPServer is that the main thread only accepts new connections and assigns client IDs.

For each new connection, we create a ConnectionThread and start it.

```java
Socket clientSocket = serverSocket.accept();
int clientId = ++nextClientId;
new ConnectionThread(clientSocket, clientId).start();
```

By using `start()`, the communication with the client is handled by a new thread. The main thread can directly return to `accept()` without waiting for the current client to disconnect.

We also created a `MultithreadedTCPClient` class to receive the welcome message before sending messages to the server.

### Step 6 - Test with one client

First, we started the multithreaded server on port 8080 and connected one client.

![Client welcome and echo](TP5/Diagram/Part3/Step6_01_Client_Welcome_Echo.png)

As shown in the figure, the client received a welcome message with its ID (1). We sent the message "Hello from Client 1", and the server returned the message with the IP address of the client.

Then we entered `quit` to disconnect from the server.

![Client disconnection](TP5/Diagram/Part3/Step6_02_Client_Disconnection.png)

On the server side, we can see the connection time, the received message and the disconnection time. Only the connection with this client is closed. The server continues running and waiting for new connections.

### Step 7 - Test with three clients

**Connection of three clients**

We restarted the server and connected three clients. Each client received a different ID: 1, 2 and 3. Then we sent a different message from each client.

![Three clients echo](TP5/Diagram/Part3/Step7_01_Three_Clients_Echo.png)

Unlike in Part 1, all three clients can communicate with the server without waiting for the other clients to disconnect. Each client receives only the echo of its own message because each worker thread uses its own Socket.

![Server with multiple clients](TP5/Diagram/Part3/Step7_02_Server_Multiple_Clients.png)

On the server side, we can distinguish the messages from different clients by their IDs. The messages can appear in an interleaved order because the threads execute concurrently.

The number of active threads increases when new clients connect and decreases when their threads terminate. However, the thread executing `cleanup()` is still active at the moment we display the number of threads.

**Client reconnection**

Then we disconnected one client and connected it again.

![Client reconnection](TP5/Diagram/Part3/Step7_03_Client_Reconnection.png)

The client received a new ID (4). This is because `nextClientId` is incremented each time the server accepts a new connection. The previous ID is not reused.

**Abrupt disconnection**

We also stopped one client directly without using the `quit` command.

![Abrupt disconnection](TP5/Diagram/Part3/Step7_04_Abrupt_Disconnection.png)

The other clients can still send messages and receive responses from the server. Since each client is handled by an independent thread, the disconnection of one client does not interrupt the communication of the others.

**Verification of TCP connections**

After stopping one client, we checked the TCP connections using the following command:

```cmd
netstat -ano -p tcp | findstr ":8080"
```

![TCP connections](TP5/Diagram/Part3/Step7_05_TCP_Connections.png)

We can see that the server is still listening on port 8080 and that the two remaining clients are in the `ESTABLISHED` state. The disconnected client is no longer in the list of established connections.

Since the server and the clients are running on the same computer, each established connection appears twice in the result.

**Additional observation - TIME_WAIT**

We also wanted to observe the TCP connection termination process. For this, we used the following command to display the TCP connections every second.

```cmd
netstat -ano -p tcp 1 | findstr ":8080"
```

![TCP TIME_WAIT](TP5/Diagram/Part3/Step7_06_TCP_Time_Wait.png)

After disconnecting another client, we observed that the connection associated with port 64779 entered the `TIME_WAIT` state, while the client using port 55277 was still connected.

The `TIME_WAIT` state is a normal part of the TCP connection termination process. It allows TCP to handle delayed packets and to retransmit the final ACK if necessary.

### Conclusion

Compared to the single-threaded server in Part 1, the multithreaded server can handle several clients concurrently. The main thread accepts new connections, while each worker thread handles the communication with one client. Therefore, a client waiting for a message or disconnecting does not block the other clients.

### Step 4 

We create the threads handler. The idea is that this class will generate one thread by one. 
The reason that we use the cleanup process at the end is because the block "finally" will be executed whether a mistake occurs or not.

### Step 5 

Then we create the server. The idea is the server will call the thread handler several times and generate a new thread for every client. 

### Step 6 
After we created the server and the thread handler, we tested the server with the management of one client. 

![Multi_TCP_CLient.png](TP5/Diagram/Part3/Multi_TCP_CLient.png)

As we can see (above), it is possible from the client to be connected to the server, to send a message and to use the "quit" command. From the server view (abaft), we receive the client message and when the client leave it does not shutdown the connection. It just wait until another clien arrives. 

![Multi_TCP_Server_view.png](TP5/Diagram/Part3/Multi_TCP_Server_view.png)

### Step 7


## Part 4

### Step 8

### Step 9

### Step 10

### Step 11

## Part 5

### Step 12

### Step 13

### Step 14

### Step 15
