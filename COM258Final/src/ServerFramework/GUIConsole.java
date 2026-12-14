package ServerFramework;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Swing client for chatting and sending files to the EchoServer.
 *
 * Top: host, port and user name. Center: chat. Right: file transfer.
 * All server communication goes through the ChatClient; this class only
 * builds the window and reacts to the ChatIF callbacks.
 */
public class GUIConsole extends JFrame implements ChatIF {

    ChatClient client;

    // The file chosen with Browse, kept here until it is uploaded
    private File selectedFile;

    private JTextField hostTxF = new JTextField("127.0.0.1", 10);
    private JTextField portTxF = new JTextField("5555", 5);
    private JTextField userTxF = new JTextField("guest", 9);
    private JButton connectB = new JButton("Connect");
    private JButton disconnectB = new JButton("Disconnect");
    private JButton quitB = new JButton("Quit");

    private JTextArea messageList = new JTextArea();
    private JTextField messageTxF = new JTextField();
    private JButton sendB = new JButton("Send");

    private JButton browseB = new JButton("Browse...");
    private JButton uploadB = new JButton("Upload");
    private JLabel selectedFileLB = new JLabel("No file selected");
    private JLabel selectedSizeLB = new JLabel(" ");
    private DefaultListModel<String> fileListModel = new DefaultListModel<>();
    private JList<String> fileList = new JList<>(fileListModel);
    private JButton refreshB = new JButton("Refresh");
    private JButton downloadB = new JButton("Download");
    private JButton openFolderB = new JButton("Open downloads folder");

    private JLabel statusBar = new JLabel("Enter a host, port and user name, then press Connect.");

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");

    public GUIConsole(String host, int port) {
        super("Simple Chat GUI");

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(5, 5));

        // Top: connection
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Host:"));
        top.add(hostTxF);
        top.add(new JLabel("Port:"));
        top.add(portTxF);
        top.add(new JLabel("User Name:"));
        top.add(userTxF);
        top.add(connectB);
        top.add(disconnectB);
        top.add(quitB);

        // Center: chat
        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);
        JPanel messageRow = new JPanel(new BorderLayout(5, 5));
        messageRow.add(new JLabel("Message:"), BorderLayout.WEST);
        messageRow.add(messageTxF, BorderLayout.CENTER);
        messageRow.add(sendB, BorderLayout.EAST);
        JPanel chat = new JPanel(new BorderLayout(5, 5));
        chat.add(new JScrollPane(messageList), BorderLayout.CENTER);
        chat.add(messageRow, BorderLayout.SOUTH);

        // Right: file transfer
        JPanel files = new JPanel(new GridLayout(5, 1, 5, 5));
        files.add(new JLabel("File Transfer"));
        files.add(selectedFileLB);
        files.add(selectedSizeLB);
        files.add(browseB);
        files.add(uploadB);
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel serverFiles = new JPanel(new BorderLayout(5, 5));
        serverFiles.add(new JLabel("Files on the server:"), BorderLayout.NORTH);
        serverFiles.add(new JScrollPane(fileList), BorderLayout.CENTER);
        JPanel serverButtons = new JPanel(new GridLayout(3, 1, 5, 5));
        serverButtons.add(refreshB);
        serverButtons.add(downloadB);
        serverButtons.add(openFolderB);
        serverFiles.add(serverButtons, BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout(5, 5));
        right.add(files, BorderLayout.NORTH);
        right.add(serverFiles, BorderLayout.CENTER);
        right.setPreferredSize(new Dimension(220, 0));

        add(top, BorderLayout.NORTH);
        add(chat, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(statusBar, BorderLayout.SOUTH);

        addListeners();
        updateControls(false);
        setVisible(true);
    }

    // Event handlers 

    private void addListeners() {
        connectB.addActionListener(e -> connectPressed());
        disconnectB.addActionListener(e -> send("#logoff"));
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

        browseB.addActionListener(e -> browse());
        uploadB.addActionListener(e -> upload());
        refreshB.addActionListener(e -> refreshFileList());
        downloadB.addActionListener(e -> download());
        openFolderB.addActionListener(e -> openDownloadsFolder());

        // Double-click a file to download it
        fileList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && fileList.getSelectedValue() != null) {
                    download();
                }
            }
        });
        fileList.addListSelectionListener(e -> updateControls(isConnected()));
    }

    private void connectPressed() {
        final String host = hostTxF.getText().trim();
        final String userName = userTxF.getText().trim();
        final int port;
        try {
            port = Integer.parseInt(portTxF.getText().trim());
        } catch (NumberFormatException ex) {
            setStatus("The port must be a number, for example 5555.");
            return;
        }
        if (userName.isEmpty()) {
            setStatus("Please enter a user name.");
            userTxF.requestFocusInWindow();
            return;
        }

        connectB.setEnabled(false);
        setStatus("Connecting to " + host + ":" + port + "...");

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
                    setStatus("Connected to " + host + ":" + port + " as " + userName + ".");
                    refreshFileList();
                } catch (Exception ex) {
                    setStatus("Could not connect to " + host + ":" + port + ". Is the server running?");
                    updateControls(false);
                }
            }
        }.execute();
    }

    /** Opens a JFileChooser and remembers the chosen file. */
    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a file to upload");
        if (selectedFile != null) {
            chooser.setCurrentDirectory(selectedFile.getParentFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            selectedFileLB.setText(selectedFile.getName());
            selectedFileLB.setToolTipText(selectedFile.getAbsolutePath());
            selectedSizeLB.setText(EchoServer.formatSize(selectedFile.length())
                    + "  |  " + selectedFile.getParent());
            setStatus("Selected " + selectedFile.getName() + ". Press Upload to send it to the server.");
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
        setStatus("Uploading " + file.getName() + "...");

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
                    setStatus("Sent " + file.getName() + " to the server.");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setStatus("Upload failed: " + cause.getMessage());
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
            setStatus("Could not reach the server.");
        }
    }

    private void download() {
        String fileName = fileList.getSelectedValue();
        if (fileName == null || !isConnected()) {
            return;
        }
        try {
            client.requestFile(fileName);
            setStatus("Downloading " + fileName + "...");
        } catch (IOException ex) {
            setStatus("Could not reach the server.");
        }
    }

    private void openDownloadsFolder() {
        File folder = new File(ChatClient.DOWNLOAD_FOLDER);
        folder.mkdirs();
        try {
            Desktop.getDesktop().open(folder);
        } catch (Exception ex) {
            setStatus("Downloads folder: " + folder.getAbsolutePath());
        }
    }

    private void quit() {
        if (client != null) {
            client.quit(); // closes the connection and exits
        }
        System.exit(0);
    }

    // ChatIF ***********************************************************

    public void send(String message) {
        if (client == null) {
            display("Not connected. Press Connect first.");
            return;
        }
        client.handleMessageFromClientUI(message);
    }

    /** Adds a line to the chat. Safe to call from the network thread. */
    @Override
    public void display(String message) {
        final String line = "[" + timeFormat.format(new Date()) + "]  " + message + "\n";
        SwingUtilities.invokeLater(() -> {
            messageList.append(line);
            messageList.setCaretPosition(messageList.getDocument().getLength());
        });
    }

    /**
     *
     * @param files
     */
    @Override
    public void displayFileList(final List<String> files) {
        SwingUtilities.invokeLater(() -> {
            String selected = fileList.getSelectedValue();
            fileListModel.clear();
            for (String f : files) {
                fileListModel.addElement(f);
            }
            if (selected != null) {
                fileList.setSelectedValue(selected, true);
            }
            setStatus(files.size() + (files.size() == 1 ? " file" : " files") + " on the server.");
            updateControls(isConnected());
        });
    }

    @Override
    public void fileDownloaded(String fileName, String savedPath) {
        display("Downloaded " + fileName + " to " + savedPath);
        SwingUtilities.invokeLater(() -> setStatus("Saved " + fileName + " to " + savedPath));
    }

    @Override
    public void connectionChanged(final boolean connected) {
        SwingUtilities.invokeLater(() -> {
            updateControls(connected);
            if (!connected) {
                fileListModel.clear();
                setStatus("Disconnected.");
            }
        });
    }

    public void connectToServer(String host, int port, String userName) throws IOException {
        client = new ChatClient(host, port, this, userName);
    }

    // Helpers **********************************************************

    private boolean isConnected() {
        return client != null && client.isConnected();
    }

    /** Enables only the controls that make sense right now. */
    private void updateControls(boolean connected) {
        hostTxF.setEnabled(!connected);
        portTxF.setEnabled(!connected);
        userTxF.setEnabled(!connected);
        connectB.setEnabled(!connected);
        disconnectB.setEnabled(connected);
        sendB.setEnabled(connected);
        messageTxF.setEnabled(connected);
        uploadB.setEnabled(connected && selectedFile != null);
        refreshB.setEnabled(connected);
        downloadB.setEnabled(connected && fileList.getSelectedValue() != null);
    }

    private void setStatus(String text) {
        statusBar.setText(text);
    }

    //Test driver
    public static void main(String[] args) {
        new GUIConsole("127.0.0.1", EchoServer.DEFAULT_PORT);
    }
}
