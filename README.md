# COM258Final: Java Client-Server Chat Application

This is my final project for COMP 258 at Saskatchewan Polytechnic. It is a multi-user chat and file transfer application written in Java, built on top of a client-server framework based on the OCSF (Object Client-Server Framework) design. One server accepts many clients over TCP, and users can chat in rooms, send private messages, broadcast to everyone, see who is online and upload files to the server.

[![Java Build](https://github.com/hossain8078/COM258Final/actions/workflows/build.yml/badge.svg)](https://github.com/hossain8078/COM258Final/actions/workflows/build.yml)

[![Architecture diagram of hossain8078/com258final](https://gitdiagram.com/hossain8078/com258final/diagram.png)](https://gitdiagram.com/hossain8078/com258final?utm_source=readme&utm_medium=picture)

## Features

- **Multi-client server**: each connected client runs on its own thread
- **Login with a user name**: sent to the server automatically on connect
- **Chat rooms**: everyone starts in `lobby`, and normal messages only go to people in the same room
- **Private messages**: send a message to one user by name
- **Yell**: broadcast a message to every user in every room
- **Who is online**: list all connected users
- **File upload**: pick a file with **Browse...** and send it to the server, which saves it in its `uploads/` folder
- **Two clients**: a console client and a Swing GUI client, both sharing the same `ChatClient` logic through the `ChatIF` interface
- **Command messages**: commands travel to the server as serializable `Envelope` objects


[![Architecture diagram](https://gitdiagram.com/diagram-badge.svg)](https://gitdiagram.com/hossain8078/com258final?utm_source=readme&utm_medium=badge)

## Repo Map

```
COM258Final/
├── README.md
├── .gitignore                       Ignores build output, uploads/ and downloads/
├── .github/workflows/build.yml      GitHub Actions build check (compile + server start test)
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
            ├── EchoServer.java          Chat server: login, rooms, private messages, yell, who, file upload
            ├── ChatClient.java          Chat client: reads # commands and sends them as Envelopes
            ├── Envelope.java            Message object: command + arg1 + arg2
            │
            │  User interface layer
            ├── ChatIF.java              Interface with display(String), used by both clients
            ├── ClientConsole.java       Console client (main class)
            └── GUIConsole.java          Swing GUI client with chat and file transfer panels (main class)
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

How the project has grown commit by commit. New work is done on a branch, opened as a pull request, reviewed by my partner and then merged into `main`.

```mermaid
%%{init: {'gitGraph': {'mainBranchName': 'main'}}}%%
gitGraph
    commit id: "39db4c5" tag: "Dec 1" type: HIGHLIGHT
    commit id: "693d651"
    commit id: "f604c94"
    commit id: "735d5ff"
    commit id: "1ca1772"
    commit id: "f370aa6" tag: "Dec 6"
    commit id: "38ec56c"
    commit id: "0353dff" tag: "Dec 9 CI"
    branch framework-and-bug-fixes
    commit id: "bb74a12"
    commit id: "60d8ffd"
    commit id: "b0a2122"
    branch gui-and-file-upload
    commit id: "9dcb12c"
    commit id: "cb1c2ce"
    commit id: "7a0a27e"
    commit id: "8e148dc"
```

| Commit | Date | What changed |
|---|---|---|
| `39db4c5` | Dec 1, 2026 | Initial commit: added the base ServerFramework project files |
| `693d651` | Dec 6, 2026 | Formatting, comments and indentation |
| `f604c94` | Dec 6, 2026 | Line gap and spacing fixes |
| `735d5ff` | Dec 6, 2026 | Removed the template header from AbstractServer |
| `1ca1772` | Dec 6, 2026 | Fixed line endings and cleaned up file headers |
| `f370aa6` | Dec 6, 2026 | Added this README |
| `4349632` to `38ec56c` | Dec 6, 2026 | Added the git history and architecture diagrams to the README |
| `0353dff` | Dec 9, 2026 | Added the GitHub Actions build check |
| `bb74a12` | Dec 9, 2026 | Fixed the framework so files can be sent safely (PR #1) |
| `60d8ffd` | Dec 9, 2026 | Added `.gitignore` (PR #1) |
| `b0a2122` | Dec 9, 2026 | Fixed small bugs in ChatClient and EchoServer (PR #1) |
| `9dcb12c` | Dec 9, 2026 | New GUI layout with chat and file transfer panels (PR #2) |
| `cb1c2ce` | Dec 9, 2026 | Added the Browse button with JFileChooser (PR #2) |
| `7a0a27e` | Dec 9, 2026 | Added file upload with `#ftpUpload` (PR #2) |
| `8e148dc` | Dec 9, 2026 | Updated this README for the new GUI and file upload (PR #2) |

## What Changed in the Framework

Before adding file transfer I fixed some problems in the starter code:

| File | Method | What I changed | Why |
|---|---|---|---|
| `AbstractClient.java` | `sendToServer` | Made it `synchronized`, added `output.reset()` and `output.flush()` | So two threads can not write at the same time, and the same object sent again is not sent as an old copy |
| `ConnectionToClient.java` | `sendToClient` | Same fix as above | Same reason, on the server side |
| `Envelope.java` | `toString`, `serialVersionUID` | Added both | Easier to print for testing, and the class stays compatible when it is sent over the network |
| `ChatClient.java` | `handleClientCommand`, `login` | `#setHost` and `#setPort` now check `indexOf(...) == 0` instead of `> 0`, login moved into its own method, added an "Unknown command" message | These commands never worked before, and a wrong command gave no message |
| `EchoServer.java` | `handleEnvelopeCommand`, `main`, `clientConnected` | Messages show who sent them, port can be given as an argument, new clients start as `guest` in `lobby` | Before, nobody could see who wrote a message and a client without login had no room |

## Build Check (GitHub Actions)

Every push and pull request to `main` runs the **Java Build** workflow in `.github/workflows/build.yml`. It:

1. Compiles all the code with `javac --release 8`, so it still works on Java 8.
2. Starts `EchoServer` for 5 seconds and checks it prints `listening for connections`.

If the code does not compile or the server does not start, the check turns red on the pull request.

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

The server listens on port **5555** (or give another port, for example `java -cp ../build ServerFramework.EchoServer 6000`) and prints `Server listening for connections on port 5555`.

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

Enter the Host, Port and User Name and click **Connect**. Type in the Message box and click **Send** to chat.

To send a file, use the **File Transfer** panel on the right:

1. **Browse...** opens a file chooser. The chosen file name and size are shown.
2. **Upload** sends the file to the server, which saves it in `uploads/` and tells everyone.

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
> alice yelled: hi all
#pm bob secret note          (bob sees: From alice: secret note)
```

## Envelope Protocol

Commands are sent to the server as `Envelope` objects. Normal chat text is sent as a plain `String`.

| command | arg1 | arg2 | What the server does |
|---|---|---|---|
| `login` | user name | - | Saves the user name, puts the user in `lobby` and tells everyone "<name> has just joined." |
| `join` | room name | - | Changes the user's room and confirms it to that user |
| `pm` | target user | message | Sends "From <sender>: <message>" to the target user only |
| `yell` | message | - | Sends "<sender> yelled: <message>" to all users |
| `who` | - | filled by server | Sends the Envelope back with `arg2` as the list of user names |
| `#ftpUpload` | file name | file contents (`byte[]`) | Saves the file in `uploads/` and tells everyone who uploaded it |

Each client's user name and room are stored on its `ConnectionToClient` using `setInfo` and `getInfo`.

## Known Issues / To Do

- Files bigger than 50 MB are refused, because each file is sent in one `Envelope`.
- A file is sent all at once, so there is no progress bar for big uploads.
- Seeing the list of files on the server and downloading them (`#ftplist`, `#ftpget`) is not done yet.

## Credits

The framework classes (`AbstractServer`, `AbstractClient`, `ConnectionToClient`) were provided as course starter code and follow the OCSF design by Lethbridge and Laganière (*Object-Oriented Software Engineering*).

**Author:** Md Alamgir Hossain & Md Moksudul Haque
