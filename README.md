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

### Step 4 

We create the threads handler. The idea is that this class will generate one thread by one. 
The reason that we use the cleanup process at the end is because the block "finally" will be executed whether a mistake occurs or not.

### Step 5 

Then we create the server. The idea is the server will call the thread handler several times and generate a new thread for every client. 

### Step 6 
After we created the server and the thread handler, we tested the server with the management of one client. 

![Multi_TCP_CLient.png](TP5/Diagram/Part3/Multi_TCP_CLient.png)

As we can see (above), it is possible from the client to be connected to the server, to send a message and to use the "quit" command. From the server view, we receive the client message and when the client leave it does not shutdown the connection. It just wait until another clien arrives. 

![Multi_TCP_Server_view.png](TP5/Diagram/Part3/Multi_TCP_Server_view.png)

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

Furthermore. We see in the two following figures that after client 3 disconnect disconnect himself, it comes back and took a new ID. Indeed, it is now considered as client 4. 

![Reconnect_client.png](TP5/Diagram/Part3/Reconnect_client.png)
Fig : Client 3 connect back 

![Reconnect_Server.png](TP5/Diagram/Part3/Reconnect_Server.png)
Fig : Client 3 connect back and takes ID = 4. 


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
