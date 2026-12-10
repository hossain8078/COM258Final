package ServerFramework;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    /**
     * Folder (relative to where the server is started) that holds uploaded files.
     */
    final public static String UPLOAD_FOLDER = "uploads";

    /**
     * Largest file the server will accept (50 MB). The whole file travels in
     * one Envelope, so it has to fit in memory on both sides.
     */
    final public static int MAX_FILE_SIZE = 50 * 1024 * 1024;

    //Instance variables **********************************************

    private final File uploadDir;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

        uploadDir = new File(UPLOAD_FOLDER);
        if (!uploadDir.exists() && !uploadDir.mkdirs()) {
            System.out.println("ERROR - Could not create folder " + uploadDir.getAbsolutePath());
        }
        System.out.println("Uploaded files are stored in " + uploadDir.getAbsolutePath());

        try {
            this.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    //Instance methods ************************************************
    /**
     * This method handles any messages received from the client.
     *
     * @param msg The message received from the client.
     * @param client The connection from which the message originated.
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);
        } else if (msg != null) {
            String userName = String.valueOf(client.getInfo("userName"));
            this.sendToAllClientsInRoom(userName + ": " + msg, client);
        }
    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        String command = env.getCommand();
        if (command == null) {
            return;
        }

        if (command.equals("login")) {
            String userName = env.getArg1();
            userName = (userName == null) ? "" : userName.trim();
            if (userName.isEmpty()) {
                userName = "guest";
            }
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");
        } else if (command.equals("join")) {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient("You are now in " + env.getArg1(), client);

        } else if (command.equals("pm")) {
            String user = env.getArg1();
            String msg = env.getArg2().toString();

            msg = "From " + client.getInfo("userName") + ": " + msg.trim();
            this.sendToAClient(msg, user);
        } else if (command.equals("yell")) {
            this.sendToAllClients(client.getInfo("userName") + " yelled: " + env.getArg1());
        } else if (command.equals("who")) {
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);

        } else if (command.equals("#ftpUpload")) {
            handleUpload(env, client);

        } else if (command.equals("#ftplist")) {
            // Reply with the list of file names currently in uploads/
            Envelope reply = new Envelope("#ftplist", null, getUploadedFiles());
            this.sendDirectlyToClient(reply, client);

        } else if (command.equals("#ftpget")) {
            handleDownload(env, client);
        }
    }

    // File transfer ***************************************************

    /**
     * #ftpUpload: arg1 = file name, arg2 = the file contents as a byte[].
     * Rebuilds the file inside the uploads folder.
     */
    private void handleUpload(Envelope env, ConnectionToClient client) {
        String fileName = safeFileName(env.getArg1());
        if (fileName == null) {
            sendDirectlyToClient("Upload failed: invalid file name.", client);
            return;
        }
        if (!(env.getArg2() instanceof byte[])) {
            sendDirectlyToClient("Upload failed: no file data received.", client);
            return;
        }

        byte[] data = (byte[]) env.getArg2();
        if (data.length > MAX_FILE_SIZE) {
            sendDirectlyToClient("Upload failed: " + fileName + " is larger than 50 MB.", client);
            return;
        }

        File target = new File(uploadDir, fileName);
        try {
            Files.write(target.toPath(), data); // creates or overwrites the file
        } catch (IOException ex) {
            System.out.println("ERROR - Could not save " + target + ": " + ex.getMessage());
            sendDirectlyToClient("Upload failed: the server could not save " + fileName + ".", client);
            return;
        }

        System.out.println("Saved " + target.getAbsolutePath() + " (" + data.length + " bytes)");
        sendDirectlyToClient("Upload complete: " + fileName + " (" + formatSize(data.length) + ")", client);

        // Tell everyone a new file is available
        sendToAllClients(client.getInfo("userName") + " uploaded " + fileName);
        // Send every client the updated list so their file lists refresh
        sendToAllClients(new Envelope("#ftplist", null, getUploadedFiles()));
    }

    /**
     * #ftpget: arg1 = name of the file to download. Replies with an Envelope
     * whose arg1 is the file name and arg2 is the file contents.
     */
    private void handleDownload(Envelope env, ConnectionToClient client) {
        String fileName = safeFileName(env.getArg1());
        File source = (fileName == null) ? null : new File(uploadDir, fileName);

        if (source == null || !source.isFile()) {
            sendDirectlyToClient("Download failed: " + env.getArg1() + " is not on the server.", client);
            return;
        }

        try {
            byte[] data = Files.readAllBytes(source.toPath());
            sendDirectlyToClient(new Envelope("#ftpget", fileName, data), client);
            System.out.println("Sent " + fileName + " (" + data.length + " bytes) to " + client);
        } catch (IOException ex) {
            sendDirectlyToClient("Download failed: the server could not read " + fileName + ".", client);
        }
    }

    /**
     * Returns the names of the files in the uploads folder, sorted A to Z.
     */
    public ArrayList<String> getUploadedFiles() {
        ArrayList<String> names = new ArrayList<>();
        File[] files = uploadDir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile()) {
                    names.add(f.getName());
                }
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * Keeps only the last part of a file name so a client cannot send a name
     * like "../../secret.txt" and read or write outside the uploads folder.
     * Returns null if nothing usable is left.
     */
    public static String safeFileName(String name) {
        if (name == null) {
            return null;
        }
        name = name.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        name = name.substring(slash + 1);
        name = name.replaceAll("[:*?\"<>|]", "_");
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return null;
        }
        return name;
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    // Sending helpers *************************************************

    public void sendDirectlyToClient(Object message, ConnectionToClient client) {
        try {
            client.sendToClient(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ArrayList<String> getUsers() {

        ArrayList<String> users = new ArrayList<>();
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {

            ConnectionToClient c2c = (ConnectionToClient) clientThreadList[i];
            Object user = c2c.getInfo("userName");
            if (user != null) {
                users.add(user.toString());
            }

        }
        return users;
    }

    public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                Object thisUser = target.getInfo("userName");
                if (thisUser != null && thisUser.toString().equals(user)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        String room = String.valueOf(client.getInfo("room"));

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = String.valueOf(target.getInfo("room"));
                if (targetRoom.equals(room)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * starts listening for connections.
     */
    @Override
    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * stops listening for connections.
     */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    //Class methods ***************************************************
    /**
     * This method is responsible for the creation of the server instance (there
     * is no UI in this phase).
     *
     * @param args[0] The port number to listen on. Defaults to 5555 if no
     * argument is entered.
     */
    public static void main(String[] args) {
        int port = DEFAULT_PORT;

        try {
            port = Integer.parseInt(args[0]);
        } catch (Exception ex) {
            port = DEFAULT_PORT; //Set port to 5555
        }

        EchoServer sv = new EchoServer(port);

    }

    protected void clientConnected(ConnectionToClient client) {

        // Defaults so a client that never sends "login" can still chat
        client.setInfo("userName", "guest");
        client.setInfo("room", "lobby");
        System.out.println("<Client Connected:" + client + ">");

    }

    protected void clientDisconnected(ConnectionToClient client) {

        System.out.println("<Client disconnected:" + client + ">");

    }

    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client disconnected:" + client + " was removed from session>");
    }

}
//End of EchoServer class
