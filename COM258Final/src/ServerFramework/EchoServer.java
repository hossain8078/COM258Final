package ServerFramework;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    /**
     * Folder where uploaded files are stored.
     */
    final public static File UPLOAD_FOLDER = new File("uploads");

    /**
     * Largest file the server accepts (50 MB).
     */
    final public static long MAX_FILE_SIZE = 50L * 1024 * 1024;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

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
        } else {
            // put the sender's name in front of chat messages
            String sender = getUserName(client);
            this.sendToAllClientsInRoom(sender + ": " + msg, client);
        }
    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        if (env.getCommand().equals("login")) {
            String userName = env.getArg1();
            userName = (userName == null) ? "" : userName.trim();
            if (userName.isEmpty()) {
                userName = "guest" + client.getId();
            }
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");
        } else if (env.getCommand().equals("join")) {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient("You are now in " + env.getArg1(), client);

        } else if (env.getCommand().equals("pm")) {
            String user = env.getArg1();
            String msg = env.getArg2().toString();

            msg = "(private) " + getUserName(client) + ": " + msg.trim();
            this.sendToAClient(msg, user);
        } else if (env.getCommand().equals("yell")) {
            this.sendToAllClients(getUserName(client) + " yelled: " + env.getArg1());
        } else if (env.getCommand().equals("who")) {
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);

        } else if (env.getCommand().equals("#ftpUpload")) {
            handleUpload(env, client);
        } else if (env.getCommand().equals("#ftplist")) {
            sendDirectlyToClient(new Envelope("#ftplist", "", getFileList()), client);
        } else if (env.getCommand().equals("#ftpget")) {
            handleDownload(env, client);
        }
    }

    /**
     * Saves an uploaded file. arg1 is the file name and arg2 is the file
     * contents as a byte[]. The file is written into the uploads folder.
     */
    public void handleUpload(Envelope env, ConnectionToClient client) {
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
            sendDirectlyToClient("Upload failed: file is larger than 50 MB.", client);
            return;
        }

        try {
            UPLOAD_FOLDER.mkdirs();
            File target = new File(UPLOAD_FOLDER, fileName);
            Files.write(target.toPath(), data);  // rebuild the file from the bytes
            System.out.println("Saved " + target.getAbsolutePath() + " (" + data.length + " bytes)");
            sendDirectlyToClient("Uploaded " + fileName + " (" + data.length + " bytes)", client);
            sendToAllClients(getUserName(client) + " uploaded " + fileName);
            // everyone's file list is now out of date, so push the new one
            sendToAllClients(new Envelope("#ftplist", "", getFileList()));
        } catch (IOException e) {
            sendDirectlyToClient("Upload failed: " + e.getMessage(), client);
        }
    }

    /**
     * Sends a file from the uploads folder back to the client. arg1 is the
     * file name; the reply has the file contents as a byte[] in arg2.
     */
    public void handleDownload(Envelope env, ConnectionToClient client) {
        String fileName = safeFileName(env.getArg1());
        File file = (fileName == null) ? null : new File(UPLOAD_FOLDER, fileName);
        if (file == null || !file.isFile()) {
            sendDirectlyToClient("Download failed: " + env.getArg1() + " is not on the server.", client);
            return;
        }
        try {
            byte[] data = Files.readAllBytes(file.toPath());
            sendDirectlyToClient(new Envelope("#ftpget", fileName, data), client);
        } catch (IOException e) {
            sendDirectlyToClient("Download failed: " + e.getMessage(), client);
        }
    }

    /**
     * Returns the names of the files in the uploads folder, sorted A-Z.
     */
    public ArrayList<String> getFileList() {
        ArrayList<String> names = new ArrayList<>();
        File[] files = UPLOAD_FOLDER.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile()) {
                    names.add(f.getName());
                }
            }
        }
        java.util.Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * Keeps only the plain file name so a client can't write outside the
     * uploads folder (for example with "../../x"). Returns null if the name is
     * not usable.
     */
    public static String safeFileName(String name) {
        if (name == null) {
            return null;
        }
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        name = name.replaceAll("[:*?\"<>|]", "_");
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return null;
        }
        return name;
    }

    // returns the client's user name, or "unknown" if it has not logged in
    public String getUserName(ConnectionToClient client) {
        Object name = client.getInfo("userName");
        return (name == null) ? "unknown" : name.toString();
    }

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
        Object room = client.getInfo("room");
        if (room == null) {
            room = "lobby";
        }

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                Object targetRoom = target.getInfo("room");
                if (targetRoom == null) {
                    targetRoom = "lobby";
                }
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
        int port = 0; //Port to listen on

        port = DEFAULT_PORT; //Set port to 5555

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    protected void clientDisconnected(ConnectionToClient client) {

        System.out.println("<Client disconected:" + client + ">");

    }

    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client disconected:" + client + " was removed from session>");
    }

}
//End of EchoServer class
