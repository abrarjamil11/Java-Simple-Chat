# Java ChatApp

Java ChatApp is a desktop client-server chat application built with Java sockets, Swing, and SQLite. It demonstrates how multiple clients can communicate with a central server in real time while supporting public messages, private messages, custom groups, online-user tracking, message persistence, and basic media sharing.

This project is designed mainly for learning and demonstrating Java networking, multithreading, GUI development, and database integration.

## Features

- Multi-client TCP socket communication
- Java Swing desktop chat interface
- General public chat room
- Private messaging between online users
- Custom group creation and group messaging
- Live online-user list
- User join and leave notifications
- SQLite-backed message and group persistence
- Image sharing using Base64 encoding
- Video sharing with local playback support
- Separate chat views for users and groups
- Rounded message-bubble interface

## Tech Stack

| Technology | Purpose |
|---|---|
| Java | Main application language |
| Java Swing | Desktop graphical user interface |
| Java Sockets | Client-server communication |
| Java Threads | Handling multiple connected clients |
| SQLite | Local message and group database |
| SQLite JDBC | Java-to-SQLite database connection |
| Apache Ant / NetBeans | Project build configuration |

## How the Application Works

The application uses a central server architecture.

```text
+------------------+        TCP Socket        +--------------------+
|   Chat Client 1  | <----------------------> |                    |
+------------------+                          |                    |
                                              | MultiClientServer  |
+------------------+        TCP Socket        |                    |
|   Chat Client 2  | <----------------------> |                    |
+------------------+                          +---------+----------+
                                                        |
                                                        |
                                              +---------v----------+
                                              |   ClientHandler    |
                                              +---------+----------+
                                                        |
                                      +-----------------+-----------------+
                                      |                                   |
                              +-------v--------+                  +-------v---------+
                              | GroupManager   |                  | DatabaseManager |
                              +----------------+                  +-------+---------+
                                                                          |
                                                                  +-------v-------+
                                                                  |   SQLite DB   |
                                                                  |    chat.db    |
                                                                  +---------------+
```

Each client connects to the server through TCP port `5000`. The server creates a separate `ClientHandler` thread for each connected client. Messages are then routed as public, private, or group messages depending on the command sent by the client.

## Main Components

### `Client.ChatClient`

Handles the network connection between the desktop client and the server. It sends commands and listens continuously for messages from the server.

### `Client.ChatWindow`

Provides the Swing-based graphical interface. It contains the user list, group list, chat area, message input, attachment button, chat switching, and message bubbles.

### `Server.MultiClientServer`

Starts the TCP server on port `5000` and creates a new client-handling thread whenever a user connects.

### `Server.ClientHandler`

Processes commands from each connected client, including:

- User joining
- Public messages
- Private messages
- Group creation
- Group messages
- Image and video messages
- User disconnection

### `Server.GroupManager`

Creates groups, finds group members, stores group messages, and sends group messages to online members.

### `Server.DatabaseManager`

Creates and manages the SQLite tables used by the application.

The database contains:

- `messages`
- `groups`
- `group_members`

## Project Structure

```text
Java ChatApp/
|
|-- src/
|   |-- Client/
|   |   |-- ChatClient.java
|   |   `-- ChatWindow.java
|   |
|   `-- Server/
|       |-- MultiClientServer.java
|       |-- ClientHandler.java
|       |-- DatabaseManager.java
|       `-- GroupManager.java
|
|-- lib/
|   `-- sqlite-jdbc.jar
|
|-- chat.db
|-- build_and_run.bat
|-- run_client.bat
|-- build.xml
|-- manifest.mf
`-- nbproject/
```

## Requirements

You need:

- Java Development Kit installed
- Windows for the included `.bat` scripts
- A terminal, Command Prompt, or an IDE such as Apache NetBeans
- Network access if clients are running on different computers

The NetBeans project configuration currently targets Java `24`. The current source code can also compile with earlier modern JDK versions, but using JDK 24 gives the closest match to the repository configuration.

## Running the Project on One Computer

### 1. Download the project

Clone or download this repository and open the project folder.

### 2. Start the server

From the project root, run:

```bat
build_and_run.bat
```

Or run the following class from your IDE:

```text
Server.MultiClientServer
```

Expected server output:

```text
Database initialized (Tables: messages, groups, group_members).
Server running...
```

### 3. Start a client

Open another terminal in the same project folder and run:

```bat
run_client.bat
```

Or run:

```text
Client.ChatClient
```

The application will ask you to enter a username before opening the chat window.

### 4. Start more clients

Run `run_client.bat` again in another terminal to simulate multiple users on the same computer.

## Chatting Between Two Computers on the Same Network

By default, the client connects to:

```java
new ChatClient("127.0.0.1", 5000, username.trim());
```

`127.0.0.1` means that the client connects to a server running on the same computer.

To connect another computer through a LAN or Wi-Fi network:

1. Connect both computers to the same network.
2. Start `Server.MultiClientServer` on the computer that will act as the server.
3. On the server computer, run `ipconfig` and find its IPv4 address.
4. Open `src/Client/ChatClient.java` on the client computer.
5. Replace `127.0.0.1` with the server computer's IPv4 address.

Example:

```java
new ChatClient("192.168.1.10", 5000, username.trim());
```

6. Recompile and run the client.
7. If the connection is blocked, allow Java or TCP port `5000` through the server computer's firewall.

## Messaging Commands Used Internally

The application uses a simple text-based protocol between the client and server.

| Command | Purpose |
|---|---|
| `JOIN <username>` | Register a connected user |
| `MSG <message>` | Send a public message |
| `PM <username> <message>` | Send a private message |
| `CREATE_GROUP <name> <members>` | Create a group |
| `GRP_MSG <groupId> <message>` | Send a message to a group |
| `IMG <base64>` | Send an image |
| `VID <filename> <base64>` | Send a video |

The server also sends `USERS`, `GROUPS`, and `GRP_MSG` responses to keep the client interface updated.

## SQLite Database

The database file is:

```text
chat.db
```

It is initialized automatically when the server starts.

The project stores public, private, and group message records in the `messages` table. Group information is stored in `groups`, and group membership is stored in `group_members`.

The current server also restores recent records through its history-loading logic when a user joins. History restoration is still limited, as noted below.

## NetBeans Setup Note

The repository includes a bundled SQLite JDBC driver:

```text
lib/sqlite-jdbc.jar
```

However, the current NetBeans `project.properties` also contains an absolute SQLite JDBC path from the original development computer. If NetBeans reports a missing JDBC library:

1. Open **Project Properties**.
2. Go to **Libraries**.
3. Remove the broken SQLite JDBC reference.
4. Add `lib/sqlite-jdbc.jar` from this repository.
5. Clean and build the project again.

The provided `build_and_run.bat` script already uses `lib/*` for the server classpath.

## Current Limitations

This is an educational project, not a production messaging platform.

- The client IP address is hardcoded in `ChatClient.java`.
- There is no password-based authentication.
- Messages are not end-to-end encrypted.
- Chat-history restoration is incomplete. Private and group conversations are not restored into their individual chat views on startup.
- The current history query does not fully separate public records from group records.
- Group creation currently uses comma-separated usernames.
- Single-word group names are safest with the current command parser.
- Images and videos are transferred as Base64 text, which is inefficient for large files.
- Media attachments are currently handled through the general server broadcast flow rather than scoped private or group attachment channels.

## Possible Future Improvements

- Add a login and registration system
- Add password hashing and authentication
- Add encrypted communication
- Restore private and group chat history
- Add unread-message indicators
- Add timestamps to message bubbles
- Add message deletion and editing
- Add file-size validation
- Use binary file transfer instead of Base64
- Add group-management controls
- Move the server address and port into a configuration file
- Add automated tests
- Package the application as executable JAR files

## Learning Objectives

This project demonstrates several important Java concepts:

- Socket programming
- Client-server architecture
- Multithreading
- Object-oriented programming
- Swing GUI development
- JDBC database connectivity
- SQLite persistence
- Custom application protocols
- Basic media encoding and transfer

## Author

**Abrar Jamil**


## Disclaimer

This project was developed for educational and academic purposes. It should not be used as a secure production chat system without adding authentication, encryption, validation, stronger error handling, and additional security controls.
