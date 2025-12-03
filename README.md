# Java-Simple-Chat
This is a very simple Java socket-based chat example made for beginners who want to understand how client–server communication works.
The project contains two Java files:

SimpleServer.java → waits for a client and responds

SimpleClient.java → connects to the server and sends a message

Both programs communicate using TCP sockets over port 5000.

📌 How It Works (Short Explanation)
Server:

Opens a port (5000)

Waits for a client

Reads a message

Sends a reply

Closes the connection

Client:

Connects to server

Sends a message

Receives reply

Closes connection

🗂 Project Structure
/chat -> src -> com -> mycompany -> chat -> SimpleServer.java -> SimpleClient.java
 
🚀 How to Run

1️⃣ Open the project in a IDE

Open server: com.mycompany.chat.SimpleServer

Run in terminal

You should see: "Server started. Waiting for client..."

2️⃣ Open the client

Open client: com.mycompany.chat.SimpleClient

Run in terminal

Expected output:

Server says: "Message received by server!"

Server terminal will show:

Client connected!
Client says: Hello Server!

.

📌 Chat with your friend

1️⃣ Download this github file in both pc and unzip it

2️⃣ Connect both pc with the same network or local network (LAN)

3️⃣ Open server: com.mycompany.chat.SimpleServer in your pc and runin terminal

4️⃣ Open client: com.mycompany.chat.SimpleClient

5️⃣ Socket socket = new Socket("**IP address of server pc**", 5000);

6️⃣ Run the client in terminal

Server terminal will show: Client connected!
Client says: Hello Server!
