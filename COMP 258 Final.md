# COMP 258: Data Structures and Frameworks — Final Project

A Java client-server file transfer and chat application built on top of the `ServerFramework` architecture (`AbstractClient`, `AbstractServer`, `Envelope`, `ChatClient`, `EchoServer`, and `GUIConsole`).

## Features

- **Real-Time Chat:** Multi-client messaging and server connection management over TCP sockets (`localhost:5555`).
- **File Selection:** Browse local files using Swing's `JFileChooser` and display the selected file in the client interface.
- **File Upload (`#ftpUpload`):** Serialize files into a `byte[]` inside an `Envelope` object and store them in the server's `uploads/` directory.
- **File Listing (`#ftplist`):** Query and display all files currently stored on the server.
- **File Download (`#ftpget`):** Retrieve selected files from the server and save them to the client's local `downloads/` directory.

## Project Structure

```text
COM258Final/
└── src/
    └── ServerFramework/
        ├── AbstractClient.java
        ├── AbstractServer.java
        ├── ChatClient.java
        ├── ChatIF.java
        ├── ClientConsole.java
        ├── ConnectionToClient.java
        ├── EchoServer.java
        ├── Envelope.java
        └── GUIConsole.java
