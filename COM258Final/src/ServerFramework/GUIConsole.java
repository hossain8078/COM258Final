package ServerFramework;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Swing client for chatting and sending files to the EchoServer.
 *
 * Same layout as the Simple Chat GUI: the chat at the top, then the
 * Host, Port, User Id and Message boxes, then the buttons in two columns.
 * Save downloads the file chosen in Server Files.
 * All server communication goes through the ChatClient; this class only
 * builds the window and reacts to the ChatIF callbacks.
 */
public class GUIConsole extends JFrame implements ChatIF {

    ChatClient client;

    // The file chosen with Browse, kept here until it is uploaded
    private File selectedFile;

    private JTextArea messageList = new JTextArea();

    private JTextField hostTxF = new JTextField("localhost");
    private JTextField portTxF = new JTextField("5555");
    private JTextField userTxF = new JTextField("guest");
    private JTextField messageTxF = new JTextField();
    private JLabel selectedFileLB = new JLabel("No file selected");

    private JButton userListB = new JButton("User List");
    private JComboBox<String> userCB = new JComboBox<>();
    private JButton pmB = new JButton("PM");
    private JButton sendB = new JButton("Send");
    private JButton loginB = new JButton("Login");
    private JButton logoffB = new JButton("Logoff");
    private JButton browseB = new JButton("Browse");
    private JButton uploadB = new JButton("Upload");
    private JButton fileListB = new JButton("File List");
    private JComboBox<String> fileCB = new JComboBox<>();
    private JButton saveB = new JButton("Save");
    private JButton quitB = new JButton("Quit");

    public GUIConsole(String host, int port) {
        super("Simple Chat GUI");

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(350, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Top: the chat messages
        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);
        add(new JScrollPane(messageList), BorderLayout.CENTER);

        // Bottom: the same text boxes and buttons as the Simple Chat GUI
        JPanel chatPanel = new JPanel(new GridLayout(0, 2, 5, 5));
        chatPanel.add(label("Host:"));
        chatPanel.add(hostTxF);
        chatPanel.add(label("Port:"));
        chatPanel.add(portTxF);
        chatPanel.add(label("User Id:"));
        chatPanel.add(userTxF);
        chatPanel.add(label("Message:"));
        chatPanel.add(messageTxF);
        chatPanel.add(userListB);
        chatPanel.add(userCB);
        chatPanel.add(pmB);
        chatPanel.add(sendB);
        chatPanel.add(loginB);
        chatPanel.add(logoffB);
        chatPanel.add(browseB);
        chatPanel.add(saveB);
        chatPanel.add(quitB);
        chatPanel.add(new JLabel());

        // Under it: the new file transfer parts
        JPanel filePanel = new JPanel(new GridLayout(0, 2, 5, 5));
        filePanel.add(label("Selected File:"));
        filePanel.add(selectedFileLB);
        filePanel.add(uploadB);
        filePanel.add(fileListB);
        filePanel.add(label("Server Files:"));
        filePanel.add(fileCB);

        JPanel bottom = new JPanel(new BorderLayout(0, 5));
        bottom.add(chatPanel, BorderLayout.NORTH);
        bottom.add(new JSeparator(), BorderLayout.CENTER);
        bottom.add(filePanel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        addListeners();
        updateControls(false);
        setVisible(true);
    }

    // Labels are on the right side of their cell, next to the text box
    private JLabel label(String text) {
        return new JLabel(text, SwingConstants.RIGHT);
    }

    // Event handlers

    private void addListeners() {
        loginB.addActionListener(e -> login());
        logoffB.addActionListener(e -> send("#logoff"));
        quitB.addActionListener(e -> quit());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quit();
            }
        });

        // Send with the button or the Enter key
        ActionListener sendAction = e -> {
            String text = messageTxF.getText();
            if (!text.trim().isEmpty()) {
                send(text);
                messageTxF.setText("");
            }
        };
        sendB.addActionListener(sendAction);
        messageTxF.addActionListener(sendAction);

        userListB.addActionListener(e -> send("#who"));
        pmB.addActionListener(e -> sendPrivateMessage());
        browseB.addActionListener(e -> browse());
        uploadB.addActionListener(e -> upload());
        fileListB.addActionListener(e -> refreshFileList());
        saveB.addActionListener(e -> download());
        fileCB.addActionListener(e -> updateControls(isConnected()));
    }

    private void login() {
        final String host = hostTxF.getText().trim();
        final String userName = userTxF.getText().trim();
        final int port;
        try {
            port = Integer.parseInt(portTxF.getText().trim());
        } catch (NumberFormatException ex) {
            display("The port must be a number, for example 5555.");
            return;
        }
        if (userName.isEmpty()) {
            display("Please enter a User Id.");
            return;
        }

        loginB.setEnabled(false);
        display("Connecting to " + host + ":" + port + "...");

        // Opening a socket can take a moment, so do it off the Swing thread
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                connectToServer(host, port, userName);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshFileList();
                } catch (Exception ex) {
                    display("Could not connect to " + host + ":" + port + ". Is the server running?");
                    updateControls(false);
                }
            }
        }.execute();
    }

    /** Sends the message box text only to the user chosen in the user list. */
    private void sendPrivateMessage() {
        String user = (String) userCB.getSelectedItem();
        String text = messageTxF.getText().trim();
        if (user == null) {
            display("Press User List first, then choose a user.");
            return;
        }
        if (text.isEmpty()) {
            display("Type a message, then press PM.");
            return;
        }
        send("#pm " + user + " " + text);
        display("To " + user + ": " + text);
        messageTxF.setText("");
    }

    /** Opens a JFileChooser and remembers the chosen file. */
    private void browse() {
        JFileChooser chooser = new JFileChooser();
        if (selectedFile != null) {
            chooser.setCurrentDirectory(selectedFile.getParentFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            selectedFileLB.setText(selectedFile.getName());
            selectedFileLB.setToolTipText(selectedFile.getAbsolutePath());
            updateControls(isConnected());
        }
    }

    /** Sends the selected file to the server in the background. */
    private void upload() {
        if (selectedFile == null || !isConnected()) {
            return;
        }
        final File file = selectedFile;
        uploadB.setEnabled(false);
        display("Uploading " + file.getName() + "...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.uploadFile(file);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    display("Upload failed: " + cause.getMessage());
                }
                updateControls(isConnected());
            }
        }.execute();
    }

    private void refreshFileList() {
        if (!isConnected()) {
            return;
        }
        try {
            client.requestFileList();
        } catch (IOException ex) {
            display("Could not reach the server.");
        }
    }

    /** Save: downloads the file chosen in Server Files into the local downloads folder. */
    private void download() {
        String fileName = (String) fileCB.getSelectedItem();
        if (fileName == null || !isConnected()) {
            return;
        }
        try {
            client.requestFile(fileName);
            display("Downloading " + fileName + "...");
        } catch (IOException ex) {
            display("Could not reach the server.");
        }
    }

    private void quit() {
        if (client != null) {
            client.quit(); // closes the connection and exits
        }
        System.exit(0);
    }

    // ChatIF

    public void send(String message) {
        if (client == null) {
            display("Not connected. Press Login first.");
            return;
        }
        client.handleMessageFromClientUI(message);
    }

    /** Adds a line to the chat. Safe to call from the network thread. */
    @Override
    public void display(String message) {
        final String line = message + "\n";
        SwingUtilities.invokeLater(() -> {
            messageList.append(line);
            messageList.setCaretPosition(messageList.getDocument().getLength());
        });
    }

    /** Puts the online users in the drop-down next to User List. */
    @Override
    public void displayUserList(final List<String> users) {
        ChatIF.super.displayUserList(users); // also show the names in the chat
        SwingUtilities.invokeLater(() -> {
            userCB.removeAllItems();
            for (String u : users) {
                userCB.addItem(u);
            }
            updateControls(isConnected());
        });
    }

    /** Puts the files from the server's uploads folder in the Server Files drop-down. */
    @Override
    public void displayFileList(final List<String> files) {
        SwingUtilities.invokeLater(() -> {
            Object selected = fileCB.getSelectedItem();
            fileCB.removeAllItems();
            for (String f : files) {
                fileCB.addItem(f);
            }
            if (selected != null) {
                fileCB.setSelectedItem(selected);
            }
            display(files.size() + (files.size() == 1 ? " file" : " files") + " on the server.");
            updateControls(isConnected());
        });
    }

    @Override
    public void fileDownloaded(String fileName, String savedPath) {
        display("Downloaded " + fileName + " to " + savedPath);
    }

    @Override
    public void connectionChanged(final boolean connected) {
        SwingUtilities.invokeLater(() -> {
            if (!connected) {
                userCB.removeAllItems();
                fileCB.removeAllItems();
            }
            updateControls(connected);
        });
    }

    public void connectToServer(String host, int port, String userName) throws IOException {
        client = new ChatClient(host, port, this, userName);
    }

    // Helpers

    private boolean isConnected() {
        return client != null && client.isConnected();
    }

    /** Enables only the controls that make sense right now. */
    private void updateControls(boolean connected) {
        hostTxF.setEnabled(!connected);
        portTxF.setEnabled(!connected);
        userTxF.setEnabled(!connected);
        loginB.setEnabled(!connected);
        logoffB.setEnabled(connected);
        sendB.setEnabled(connected);
        messageTxF.setEnabled(connected);
        userListB.setEnabled(connected);
        userCB.setEnabled(connected);
        pmB.setEnabled(connected && userCB.getItemCount() > 0);
        uploadB.setEnabled(connected && selectedFile != null);
        fileListB.setEnabled(connected);
        fileCB.setEnabled(connected);
        saveB.setEnabled(connected && fileCB.getSelectedItem() != null);
    }

    //Test driver
    public static void main(String[] args) {
        new GUIConsole("localhost", EchoServer.DEFAULT_PORT);
    }
}
