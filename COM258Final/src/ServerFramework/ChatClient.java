package ServerFramework;

import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */
public class ChatClient extends AbstractClient {
    //Class variables *************************************************

    /**
     * Largest file the client will try to upload (50 MB, same as the server).
     */
    final public static long MAX_FILE_SIZE = 50L * 1024 * 1024;

    /**
     * Folder (relative to where the client is started) that downloads go into.
     */
    final public static String DOWNLOAD_FOLDER = "downloads";

    //Instance variables **********************************************

    /**
     * The interface type variable. It allows the implementation of the display
     * method in the client.
     */
    ChatIF clientUI;
    private String userName;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    //Constructors ****************************************************
    /**
     * Constructs an instance of the chat client.
     *
     * @param host The server to connect to.
     * @param port The port number to connect on.
     * @param clientUI The interface type variable.
     */
    public ChatClient(String host, int port, ChatIF clientUI)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        openConnection();
    }

    public ChatClient(String host, int port, ChatIF clientUI, String userName)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        setUserName(userName);
        openConnection();
        login();
    }

    private void login() throws IOException {
        System.out.println("User Name: " + userName);
        Envelope env = new Envelope("login", userName, "");
        sendToServer(env);
    }

    //Instance methods ************************************************
    /**
     * This method handles all data that comes in from the server.
     *
     * @param msg The message from the server.
     */
    public void handleMessageFromServer(Object msg) {

        if (msg instanceof Envelope) {
            handleEnvelopeFromServer((Envelope) msg);
        } else {
            clientUI.display(msg.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public void handleEnvelopeFromServer(Envelope env) {
        String command = env.getCommand();
        if (command == null) {
            return;
        }

        if (command.equals("who")) {

            ArrayList<String> users = (ArrayList<String>) env.getArg2();
            clientUI.display("Users online (" + users.size() + "):");
            for (int i = 0; i < users.size(); i++) {

                clientUI.display("  " + users.get(i));
            }

        } else if (command.equals("#ftplist")) {
            // arg2 holds the names of the files in the server's uploads folder
            List<String> files = (List<String>) env.getArg2();
            clientUI.displayFileList(files);

        } else if (command.equals("#ftpget")) {
            // arg1 = file name, arg2 = file contents
            saveDownload(env.getArg1(), (byte[]) env.getArg2());
        }

    }

    // File transfer ***************************************************

    /**
     * Sends a file to the server. The file is read into a byte[] and put in
     * an Envelope: command "#ftpUpload", arg1 = file name, arg2 = the bytes.
     *
     * @param file The local file to upload.
     */
    public void uploadFile(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new FileNotFoundException("Choose a file first.");
        }
        if (file.length() > MAX_FILE_SIZE) {
            throw new IOException(file.getName() + " is larger than 50 MB.");
        }

        byte[] data = Files.readAllBytes(file.toPath()); // File -> byte[]
        Envelope env = new Envelope("#ftpUpload", file.getName(), data);
        sendToServer(env);
    }

    /**
     * Asks the server for the list of uploaded files (#ftplist).
     */
    public void requestFileList() throws IOException {
        sendToServer(new Envelope("#ftplist", null));
    }

    /**
     * Asks the server to send a file back (#ftpget).
     *
     * @param fileName The name of a file in the server's list.
     */
    public void requestFile(String fileName) throws IOException {
        sendToServer(new Envelope("#ftpget", fileName));
    }

    /**
     * Writes a file received from the server into the local downloads folder.
     */
    private void saveDownload(String fileName, byte[] data) {
        String safeName = EchoServer.safeFileName(fileName);
        if (safeName == null || data == null) {
            clientUI.display("Download failed: the server sent an invalid file.");
            return;
        }

        File folder = new File(DOWNLOAD_FOLDER);
        folder.mkdirs();
        File target = new File(folder, safeName);

        try {
            Files.write(target.toPath(), data); // byte[] -> File
            clientUI.fileDownloaded(safeName, target.getAbsolutePath());
        } catch (IOException e) {
            clientUI.display("Download failed: could not save " + safeName + " (" + e.getMessage() + ")");
        }
    }

    /**
     * This method handles all data coming from the UI
     *
     * @param message The message from the UI.
     */
    public void handleMessageFromClientUI(String message) {

        if (message == null || message.trim().isEmpty()) {
            return;
        }

        if (message.charAt(0) == '#') {

            handleClientCommand(message.trim());

        } else {
            try {
                sendToServer(message);
            } catch (IOException e) {
                clientUI.display("Could not send message: not connected to the server.");
            }
        }
    }

    /**
     * This method terminates the client.
     */
    public void quit() {
        try {
            closeConnection();
        } catch (IOException e) {
        }
        System.exit(0);
    }

    public void connectionClosed() {

        System.out.println("Connection closed");
        clientUI.connectionChanged(false);

    }

    public void handleClientCommand(String message) {

        if (message.equals("#quit")) {
            clientUI.display("Shutting Down Client");
            quit();

        } else if (message.equals("#logoff")) {
            clientUI.display("Disconnecting from server");
            try {
                closeConnection();
            } catch (IOException e) {
            };

        } else if (message.indexOf("#setHost") == 0) {

            if (isConnected()) {
                clientUI.display("Cannot change host while connected");
            } else {
                setHost(message.substring(8).trim());
            }

        } else if (message.indexOf("#setPort") == 0) {

            if (isConnected()) {
                clientUI.display("Cannot change port while connected");
            } else {
                setPort(Integer.parseInt(message.substring(8).trim()));
            }

        } else if (message.equals("#login")) {

            if (isConnected()) {
                clientUI.display("already connected");
            } else {

                try {

                    openConnection();
                    login();
                } catch (IOException e) {
                    clientUI.display("failed to connect to server.");
                }
            }
        } else if (message.indexOf("#ftpUpload") == 0) {
            // Text-console version: #ftpUpload <path to file>
            String path = message.substring("#ftpUpload".length()).trim();
            try {
                uploadFile(new File(path));
                clientUI.display("Uploading " + new File(path).getName() + "...");
            } catch (IOException e) {
                clientUI.display("Upload failed: " + e.getMessage());
            }

        } else if (message.indexOf("#ftplist") == 0) {
            try {
                requestFileList();
            } catch (IOException e) {
                clientUI.display("Not connected to the server.");
            }

        } else if (message.indexOf("#ftpget") == 0) {
            // #ftpget <file name>
            String fileName = message.substring("#ftpget".length()).trim();
            if (fileName.isEmpty()) {
                clientUI.display("Usage: #ftpget <file name>");
                return;
            }
            try {
                requestFile(fileName);
            } catch (IOException e) {
                clientUI.display("Not connected to the server.");
            }

        } else {
            Envelope env = null;

            if (message.indexOf("#join") == 0 && message.indexOf(" ") > 0) {
                String command = "join";
                String arg
                        = message.substring(message.indexOf(" "), message.length());
                arg = arg.trim();
                env = new Envelope(command, arg, "");
            } else if (message.indexOf("#pm") == 0 && message.split(" ").length >= 3) {
                String command = "pm";
                String args[] = message.split(" ");
                String arg1 = args[1];

                env = new Envelope();
                env.setCommand(command);
                env.setArg1(arg1);

                String arg2 = message.substring(message.indexOf(arg1) + arg1.length(), message.length());
                env.setArg2(arg2);
            } else if (message.indexOf("#yell") == 0 && message.indexOf(" ") > 0) {
                String command = "yell";
                String arg1 = message.substring(message.indexOf(" "), message.length());
                arg1 = arg1.trim();
                env = new Envelope(command, arg1);
            } else if (message.indexOf("#who") == 0) {
                env = new Envelope();
                env.setCommand("who");
            }

            if (env == null) {
                clientUI.display("Unknown command: " + message);
                return;
            }

            try {
                sendToServer(env);
            } catch (Exception e) {
                clientUI.display("Not connected to the server.");
            }
        }
    }

    //Hook method implementations
    //These hooks are implemented from empty methods in the parent class
    @Override
    protected void connectionEstablished() {
        clientUI.connectionChanged(true);
    }

    @Override
    protected void connectionException(Exception exception) {
        System.out.println("The connection to the server has been lost. Please try again");
        clientUI.display("The connection to the server has been lost.");
        clientUI.connectionChanged(false);
    }

}
//End of ChatClient class
