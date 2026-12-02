package ServerFramework;

import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */
public class ChatClient extends AbstractClient {
    //Instance variables **********************************************

    /**
     * The interface type variable. It allows the implementation of the display
     * method in the client.
     */
    ChatIF clientUI;
    private String userName;

    /**
     * Largest file that can be uploaded (50 MB). The whole file is sent in one
     * Envelope, so this keeps memory use reasonable.
     */
    public static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    /**
     * Folder where downloaded files are saved.
     */
    public static final File DOWNLOAD_FOLDER = new File("downloads");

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
            handleEvelopeFromServer(msg);
        } else {
            clientUI.display(msg.toString());
        }
    }

    public void handleEvelopeFromServer(Object msg) {
        Envelope env = (Envelope) msg;
        if (env.getCommand().equals("who")) {

            ArrayList<String> users = (ArrayList<String>) env.getArg2();
            System.out.println("count:" + users.size());
            for (int i = 0; i < users.size(); i++) {

                clientUI.display(users.get(i));
            }

        } else if (env.getCommand().equals("#ftplist")) {
            ArrayList<String> files = (ArrayList<String>) env.getArg2();
            clientUI.showFileList(files);
        } else if (env.getCommand().equals("#ftpget")) {
            saveDownload(env);
        }

    }

    /**
     * This method handles all data coming from the UI
     *
     * @param message The message from the UI.
     */
    public void handleMessageFromClientUI(String message) {

        // ignore empty messages (charAt(0) would crash on "")
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        message = message.trim();

        if (message.charAt(0) == '#') {

            handleClientCommand(message);

        } else {
            try {
                sendToServer(message);
            } catch (IOException e) {
                clientUI.display("Could not send message to server.  Terminating client.......");
                quit();
            }
        }
    }

    /**
     * Uploads a file to the server. The file is turned into a byte[] and sent
     * in an Envelope: command #ftpUpload, arg1 = file name, arg2 = the bytes.
     *
     * @param file the local file to upload
     * @throws IOException if the file can't be read or sent
     */
    public void uploadFile(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("Please choose a file first.");
        }
        if (file.length() > MAX_FILE_SIZE) {
            throw new IOException("File is too big (limit is 50 MB).");
        }
        if (!isConnected()) {
            throw new IOException("Not connected to the server.");
        }

        byte[] data = Files.readAllBytes(file.toPath());
        Envelope env = new Envelope("#ftpUpload", file.getName(), data);
        sendToServer(env);
    }

    /**
     * Asks the server for the list of files in its uploads folder.
     */
    public void requestFileList() throws IOException {
        sendToServer(new Envelope("#ftplist", ""));
    }

    /**
     * Asks the server for a file. The server replies with a #ftpget Envelope
     * holding the file contents.
     *
     * @param fileName name of the file in the server's uploads folder
     */
    public void requestFile(String fileName) throws IOException {
        sendToServer(new Envelope("#ftpget", fileName));
    }

    /**
     * Saves a file sent by the server into the downloads folder.
     */
    private void saveDownload(Envelope env) {
        String fileName = EchoServer.safeFileName(env.getArg1());
        if (fileName == null || !(env.getArg2() instanceof byte[])) {
            clientUI.display("Download failed: the server sent no file.");
            return;
        }
        try {
            DOWNLOAD_FOLDER.mkdirs();
            File target = new File(DOWNLOAD_FOLDER, fileName);
            Files.write(target.toPath(), (byte[]) env.getArg2());
            clientUI.fileDownloaded(target);
        } catch (IOException e) {
            clientUI.display("Download failed: " + e.getMessage());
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

    @Override
    protected void connectionEstablished() {
        clientUI.connectionChanged(true);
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
                clientUI.display("Host set to " + getHost());
            }

        } else if (message.indexOf("#setPort") == 0) {

            if (isConnected()) {
                clientUI.display("Cannot change port while connected");
            } else {
                try {
                    setPort(Integer.parseInt(message.substring(8).trim()));
                    clientUI.display("Port set to " + getPort());
                } catch (NumberFormatException e) {
                    clientUI.display("Port must be a number");
                }
            }

        } else if (message.equals("#login")) {

            if (isConnected()) {
                clientUI.display("already connected");
            } else {

                try {

                    openConnection();
                } catch (IOException e) {
                    clientUI.display("failed to connect to server.");
                }
            }
        } else {
            Envelope env = null;

            if (message.indexOf("#join") == 0) {
                if (message.indexOf(" ") < 0) {
                    clientUI.display("Usage: #join <room>");
                    return;
                }
                String command = "join";
                String arg
                        = message.substring(message.indexOf(" "), message.length());
                arg = arg.trim();
                env = new Envelope(command, arg, "");
            } else if (message.indexOf("#pm") == 0) {
                String command = "pm";
                String args[] = message.split(" ");
                if (args.length < 3) {
                    clientUI.display("Usage: #pm <user> <message>");
                    return;
                }
                String arg1 = args[1];

                env = new Envelope();
                env.setCommand(command);
                env.setArg1(arg1);

                String arg2 = message.substring(message.indexOf(arg1) + arg1.length(), message.length());
                env.setArg2(arg2);
            } else if (message.indexOf("#yell") == 0) {
                if (message.indexOf(" ") < 0) {
                    clientUI.display("Usage: #yell <message>");
                    return;
                }
                String command = "yell";
                String arg1 = message.substring(message.indexOf(" "), message.length());
                arg1 = arg1.trim();
                env = new Envelope(command, arg1);
            } else if (message.indexOf("#who") == 0) {
                env = new Envelope();
                env.setCommand("who");
            }

            // unknown command: don't send a null Envelope to the server
            if (env == null) {
                clientUI.display("Unknown command: " + message);
                return;
            }

            try {
                sendToServer(env);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    //Hook method implementations
    //These hooks are implemented from empty methods in the parent class
    @Override
    protected void connectionException(Exception exception) {
        System.out.println("The connection to the server has been lost. Please try again");
        clientUI.display("The connection to the server has been lost.");
        clientUI.connectionChanged(false);
    }

}
//End of ChatClient class
