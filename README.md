# COM258Final: Java Client-Server Chat Application

This is my final project for COMP 258 at Saskatchewan Polytechnic. It is a multi-user chat application written in Java, built on top of a client-server framework based on the OCSF (Object Client-Server Framework) design. One server accepts many clients over TCP, and users can chat in rooms, send private messages, broadcast to everyone and see who is online.

[![Architecture diagram of hossain8078/com258final](https://gitdiagram.com/hossain8078/com258final/diagram.png)](https://gitdiagram.com/hossain8078/com258final?utm_source=readme&utm_medium=picture)

## Features

- **Multi-client server**: each connected client runs on its own thread
- **Login with a user name**: sent to the server automatically on connect
- **Chat rooms**: everyone starts in `lobby`, and normal messages only go to people in the same room
- **Private messages**: send a message to one user by name
- **Yell**: broadcast a message to every user in every room
- **Who is online**: list all connected users
- **Two clients**: a console client and a Swing GUI client, both sharing the same `ChatClient` logic through the `ChatIF` interface
- **Command messages**: commands travel to the server as serializable `Envelope` objects


[![Architecture diagram](https://gitdiagram.com/diagram-badge.svg)](https://gitdiagram.com/hossain8078/com258final?utm_source=readme&utm_medium=badge)

## Repo Map

```
COM258Final/
├── README.md
└── COM258Final/                     NetBeans project folder
    └── src/
        └── ServerFramework/         Java package (all source code)
            │
            │  Framework layer
            ├── AbstractServer.java      Listens on a port, accepts clients, one thread per client
            ├── ConnectionToClient.java  Server side of one client, stores client info (userName, room)
            ├── AbstractClient.java      Opens the socket to the server and reads messages on its own thread
            │
            │  Chat application layer
            ├── EchoServer.java          Chat server: login, rooms, private messages, yell, who
            ├── ChatClient.java          Chat client: reads # commands and sends them as Envelopes
            ├── Envelope.java            Message object: command + arg1 + arg2
            │
            │  User interface layer
            ├── ChatIF.java              Interface with display(String), used by both clients
            ├── ClientConsole.java       Console client (main class)
            └── GUIConsole.java          Swing GUI client (main class)
```

### Class Diagram

```mermaid
classDiagram
    direction LR
    class AbstractServer {
        <<abstract>>
        +listen()
        +sendToAllClients(msg)
        +getClientConnections()
        #handleMessageFromClient(msg, client)*
    }
    class ConnectionToClient {
        +sendToClient(msg)
        +setInfo(key, value)
        +getInfo(key)
    }
    class EchoServer {
        +handleEnvelopeCommand(env, client)
        +sendToAllClientsInRoom(msg, client)
        +sendToAClient(msg, user)
        +getUsers()
    }
    class AbstractClient {
        <<abstract>>
        +openConnection()
        +sendToServer(msg)
        +closeConnection()
        #handleMessageFromServer(msg)*
    }
    class ChatClient {
        +handleMessageFromClientUI(message)
        +handleClientCommand(message)
    }
    class ChatIF {
        <<interface>>
        +display(message)
    }
    class Envelope {
        -command : String
        -arg1 : String
        -arg2 : Object
    }

    AbstractServer <|-- EchoServer
    AbstractServer "1" o-- "*" ConnectionToClient : one thread per client
    AbstractClient <|-- ChatClient
    ChatIF <|.. ClientConsole
    ChatIF <|.. GUIConsole
    ClientConsole --> ChatClient
    GUIConsole --> ChatClient
    ChatClient ..> Envelope : sends
    EchoServer ..> Envelope : reads and replies
```

### Message Flow

```mermaid
sequenceDiagram
    participant UI as ClientConsole / GUIConsole
    participant C as ChatClient
    participant S as EchoServer
    participant O as Other clients

    UI->>C: handleMessageFromClientUI("#join room2")
    C->>S: Envelope("join", "room2")
    S->>S: client.setInfo("room", "room2")
    S-->>C: "You are now in room2"
    C-->>UI: display(...)

    UI->>C: handleMessageFromClientUI("hello")
    C->>S: "hello" (plain String)
    S->>O: sendToAllClientsInRoom (same room only)
```

### Git History

How the project has grown commit by commit on the `main` branch.

```mermaid
%%{init: {'gitGraph': {'mainBranchName': 'main'}}}%%
gitGraph
    commit id: "39db4c5" tag: "Dec 1" type: HIGHLIGHT
    commit id: "693d651"
    commit id: "f604c94"
    commit id: "735d5ff"
    commit id: "1ca1772"
    commit id: "f370aa6" tag: "Dec 6"
```

| Commit | Date | What changed |
|---|---|---|
| `39db4c5` | Dec 1, 2026 | Initial commit: added the base ServerFramework project files |
| `693d651` | Dec 6, 2026 | Formatting, comments and indentation |
| `f604c94` | Dec 6, 2026 | Line gap and spacing fixes |
| `735d5ff` | Dec 6, 2026 | Removed the template header from AbstractServer |
| `1ca1772` | Dec 6, 2026 | Fixed line endings and cleaned up file headers |
| `f370aa6` | Dec 6, 2026 | Added this README |

## Requirements

- Java JDK 8 or newer
- NetBeans (optional, the command line works too)

## How to Build and Run

The repo only has the source code, so the easiest way is to build it from the command line.

**1. Compile**

```bash
cd COM258Final/src
javac -d ../build ServerFramework/*.java
```

**2. Start the server**

```bash
java -cp ../build ServerFramework.EchoServer
```

The server listens on port **5555** and prints `Server listening for connections on port 5555`.

**3. Start one or more clients**

Console client (arguments are `host port userName`):

```bash
java -cp ../build ServerFramework.ClientConsole localhost 5555 alice
```

- Without host and port, it uses `localhost` and `5555`.
- Without a user name, a small dialog box asks for one.

GUI client:

```bash
java -cp ../build ServerFramework.GUIConsole
```

Enter the Host, Port and User Name, click **Open** to connect, then type in the Message box and click **Send**.

**In NetBeans:** create a Java project with existing sources pointing to `COM258Final/src`. Run `EchoServer` first, then run `ClientConsole` or `GUIConsole` once for each user.

## Chat Commands

These work in the console client and in the GUI Message box.

| Command | What it does |
|---|---|
| `any text` | Sends to everyone in your current room |
| `#join <room>` | Moves you to another room (everyone starts in `lobby`) |
| `#pm <user> <message>` | Sends a private message to one user |
| `#yell <message>` | Sends to every user in every room |
| `#who` | Lists everyone who is connected |
| `#logoff` | Disconnects from the server but keeps the client open |
| `#login` | Reconnects after `#logoff` |
| `#quit` | Disconnects and closes the client |

### Example Session

```
> alice has just joined.
> bob has just joined.
hello lobby
> hello lobby
#who
> bob
> alice
#join room2
> You are now in room2
#yell hi all
> alice yelled:hi all
#pm bob secret note          (bob sees: From: alice:+ secret note)
```

## Envelope Protocol

Commands are sent to the server as `Envelope` objects. Normal chat text is sent as a plain `String`.

| command | arg1 | arg2 | What the server does |
|---|---|---|---|
| `login` | user name | - | Saves the user name, puts the user in `lobby` and tells everyone "<name> has just joined." |
| `join` | room name | - | Changes the user's room and confirms it to that user |
| `pm` | target user | message | Sends "From: <sender>:+<message>" to the target user only |
| `yell` | message | - | Sends "<sender> yelled:<message>" to all users |
| `who` | - | filled by server | Sends the Envelope back with `arg2` as the list of user names |

Each client's user name and room are stored on its `ConnectionToClient` using `setInfo` and `getInfo`.

## Known Issues / To Do

- `#setHost` and `#setPort` do not work yet. `ChatClient` checks `indexOf("#setHost") > 0`, which is never true when the command starts the line. It should be `== 0`.
- An empty line in the console client throws an exception because `charAt(0)` is called without checking for an empty message.
- Unknown `#` commands (for example `#hello`) send a null message to the server.
- The **Close** and **Quit** buttons in the GUI do not have action listeners yet.
- Private messages show an extra `+` (`From: alice:+ secret note`) because of the message format in `EchoServer`.
- A client that connects without logging in has no user name or room saved, so `#who` and room messages can fail on the server.
- The server port is fixed at 5555. `EchoServer.main` does not read a port argument yet.

## Credits

The framework classes (`AbstractServer`, `AbstractClient`, `ConnectionToClient`) were provided as course starter code and follow the OCSF design by Lethbridge and Laganière (*Object-Oriented Software Engineering*).

**Author:** Md Alamgir Hossain
