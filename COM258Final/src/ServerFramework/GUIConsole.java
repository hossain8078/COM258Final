package ServerFramework;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;

/**
 * Swing client for the chat and file transfer system. The window has a
 * header with the connection status, a connection bar, a chat panel on the
 * left and a file transfer panel on the right.
 */
public class GUIConsole extends JFrame implements ChatIF {

    ChatClient client;
    private boolean connected = false;  // last state reported by connectionChanged

    // colours and fonts used across the window
    private static final Color HEADER_BG = new Color(33, 43, 54);
    private static final Color ACCENT = new Color(0, 120, 212);
    private static final Color GREEN = new Color(46, 160, 67);
    private static final Color RED = new Color(207, 34, 46);
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 18);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);

    // header
    private JLabel statusBadge = new JLabel(" Disconnected ");

    // connection bar
    private JTextField hostTxF = new JTextField("127.0.0.1", 10);
    private JTextField portTxF = new JTextField("5555", 5);
    private JTextField userTxF = new JTextField("", 10);
    private JButton connectB = new JButton("Connect");
    private JButton disconnectB = new JButton("Disconnect");
    private JButton quitB = new JButton("Quit");

    // chat panel
    private JTextArea messageList = new JTextArea();
    private JTextField messageTxF = new JTextField();
    private JButton sendB = new JButton("Send");

    // file transfer panel
    private File selectedFile;  // the file picked with Browse, kept by the client
    private JButton browseB = new JButton("Browse...");
    private JButton uploadB = new JButton("Upload");
    private JLabel selectedFileLB = new JLabel("No file selected");
    private JLabel selectedSizeLB = new JLabel(" ");
    private DefaultListModel<String> serverFilesModel = new DefaultListModel<>();
    private JList<String> serverFilesList = new JList<>(serverFilesModel);
    private JButton refreshB = new JButton("Refresh");
    private JButton downloadB = new JButton("Download");
    private JButton openDownloadsB = new JButton("Open downloads folder");

    public GUIConsole(String host, int port) {
        super("COMP 258 Chat & File Transfer");

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(950, 600);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBorder(new EmptyBorder(10, 10, 10, 10));
        center.add(buildConnectionBar(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildChatPanel(), buildFilePanel());
        split.setResizeWeight(0.6);
        split.setBorder(null);
        center.add(split, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);
        setContentPane(root);

        addEventHandlers();
        connectionChanged(false);
        setVisible(true);
    }

    //Layout ************************************************************
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("COMP 258 Chat & File Transfer");
        title.setFont(TITLE_FONT);
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        statusBadge.setOpaque(true);
        statusBadge.setForeground(Color.WHITE);
        statusBadge.setFont(BODY_FONT.deriveFont(Font.BOLD));
        statusBadge.setBorder(new EmptyBorder(4, 10, 4, 10));
        header.add(statusBadge, BorderLayout.EAST);
        return header;
    }

    private JPanel buildConnectionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBorder(titled("Connection"));
        bar.add(new JLabel("Host:"));
        bar.add(hostTxF);
        bar.add(new JLabel("Port:"));
        bar.add(portTxF);
        bar.add(new JLabel("User Name:"));
        bar.add(userTxF);
        styleButton(connectB, ACCENT);
        bar.add(connectB);
        bar.add(disconnectB);
        bar.add(quitB);
        return bar;
    }

    private JPanel buildChatPanel() {
        JPanel chat = new JPanel(new BorderLayout(5, 5));
        chat.setBorder(titled("Chat"));

        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);
        messageList.setFont(BODY_FONT);
        chat.add(new JScrollPane(messageList), BorderLayout.CENTER);

        JPanel sendRow = new JPanel(new BorderLayout(5, 5));
        sendRow.add(messageTxF, BorderLayout.CENTER);
        styleButton(sendB, ACCENT);
        sendRow.add(sendB, BorderLayout.EAST);
        chat.add(sendRow, BorderLayout.SOUTH);
        return chat;
    }

    private JPanel buildFilePanel() {
        JPanel files = new JPanel(new BorderLayout(5, 5));
        files.setBorder(titled("File Transfer"));
        files.setMinimumSize(new Dimension(300, 200));

        // top part: choose a local file
        JPanel choose = new JPanel(new GridLayout(0, 1, 4, 4));
        choose.setBorder(new EmptyBorder(4, 4, 8, 4));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(browseB);
        styleButton(uploadB, ACCENT);
        buttons.add(uploadB);
        choose.add(buttons);
        selectedFileLB.setFont(BODY_FONT.deriveFont(Font.BOLD));
        choose.add(selectedFileLB);
        selectedSizeLB.setFont(BODY_FONT);
        selectedSizeLB.setForeground(Color.GRAY);
        choose.add(selectedSizeLB);
        files.add(choose, BorderLayout.NORTH);

        // Middle part: files stored on the server
        JPanel server = new JPanel(new BorderLayout(4, 4));
        server.setBorder(titled("Files on server"));
        serverFilesList.setFont(BODY_FONT);
        serverFilesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        server.add(new JScrollPane(serverFilesList), BorderLayout.CENTER);
        JPanel listButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        listButtons.add(refreshB);
        styleButton(downloadB, GREEN);
        listButtons.add(downloadB);
        listButtons.add(openDownloadsB);
        server.add(listButtons, BorderLayout.SOUTH);
        files.add(server, BorderLayout.CENTER);

        return files;
    }

    private TitledBorder titled(String text) {
        TitledBorder border = BorderFactory.createTitledBorder(text);
        border.setTitleFont(BODY_FONT.deriveFont(Font.BOLD));
        return border;
    }

    private void styleButton(JButton b, Color color) {
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setFocusPainted(false);
    }

    // Event handlers ****************************************************
    private void addEventHandlers() {
        sendB.addActionListener(e -> sendFromField());
        messageTxF.addActionListener(e -> sendFromField()); // Enter key sends

        connectB.addActionListener(e -> {
            String userName = userTxF.getText().trim();
            if (userName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a user name, user name cannot be empty.");
                return;
            }
            try {
                int port = Integer.parseInt(portTxF.getText().trim());
                connectToServer(hostTxF.getText().trim(), port, userName);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid port number.\nPlease enter a numeric value between 1 and 65535.");
            }
        });

        disconnectB.addActionListener(e -> {
            if (client != null && client.isConnected()) {
                client.handleMessageFromClientUI("#logoff");
            }
        });

        quitB.addActionListener(e -> quitApp());

        browseB.addActionListener(e -> browseForFile());
        uploadB.addActionListener(e -> uploadSelectedFile());
        refreshB.addActionListener(e -> refreshFileList());
        downloadB.addActionListener(e -> downloadSelectedFile());
        openDownloadsB.addActionListener(e -> openDownloadsFolder());
        serverFilesList.addListSelectionListener(e -> updateFileButtons());
        serverFilesList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {  // double-click downloads
                    downloadSelectedFile();
                }
            }
        });

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                quitApp();
            }
        });
    }

    // Opens a JFileChooser and remembers the chosen file
    private void browseForFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a file to upload");
        if (selectedFile != null) {
            chooser.setCurrentDirectory(selectedFile.getParentFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            selectedFileLB.setText(selectedFile.getName());
            selectedSizeLB.setText(formatSize(selectedFile.length()));
            updateFileButtons();
        }
    }

    // Sends the selected file in the background so the window doesn't freeze
    private void uploadSelectedFile() {
        if (selectedFile == null) {
            JOptionPane.showMessageDialog(this, "Choose a file with Browse first.");
            return;
        }
        File file = selectedFile;
        uploadB.setEnabled(false);
        display("Uploading " + file.getName() + " (" + formatSize(file.length()) + ")...");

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
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    display("Upload failed. Please check your connection and try again. " + cause.getMessage());
                }
                updateFileButtons();
            }
        }.execute();
    }

    // Sends #ftplist; the answer arrives in showFileList()
    private void refreshFileList() {
        try {
            client.requestFileList();
        } catch (Exception ex) {
            display("Unable to retrieve server files. " + ex.getMessage());
        }
    }

    // Sends #ftpget for the file picked in the list
    private void downloadSelectedFile() {
        String name = serverFilesList.getSelectedValue();
        if (name == null) {
            JOptionPane.showMessageDialog(this, "Pick a file from the list first.");
            return;
        }
        if (!connected) {
            display("Not connected.");
            return;
        }
        try {
            display("Downloading " + name + "...");
            client.requestFile(name);
        } catch (Exception ex) {
            display("Download failed: The selected file could not be downloaded. " + ex.getMessage());
        }
    }

    private void openDownloadsFolder() {
        File folder = ChatClient.DOWNLOAD_FOLDER;
        folder.mkdirs();
        try {
            Desktop.getDesktop().open(folder);
        } catch (Exception ex) {
            display("Downloads are saved in " + folder.getAbsolutePath());
        }
    }

    // Upload only works when connected and a file has been chosen
    private void updateFileButtons() {
        uploadB.setEnabled(connected && selectedFile != null);
        refreshB.setEnabled(connected);
        downloadB.setEnabled(connected && serverFilesList.getSelectedValue() != null);
    }

    // Turns a byte count into text like "12.3 KB"
    static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " bytes";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }

    private void sendFromField() {
        String text = messageTxF.getText();
        if (text.trim().isEmpty()) {
            return;
        }
        send(text);
        messageTxF.setText("");
    }

    private void quitApp() {
        try {
            if (client != null && client.isConnected()) {
                client.closeConnection();
            }
        } catch (IOException ex) {
        }
        dispose();
        System.exit(0);
    }

    // ChatIF methods ****************************************************
    public void send(String message) {
        if (client == null || !client.isConnected()) {
            display("Message not sent. No active connection. ");
            return;
        }
        client.handleMessageFromClientUI(message);
    }

    public void display(String message) {
        // messages come from the client thread, so update Swing on the EDT
        SwingUtilities.invokeLater(() -> {
            messageList.append(message + "\n");
            messageList.setCaretPosition(messageList.getDocument().getLength());
        });
    }

    @Override
    public void connectionChanged(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            this.connected = connected;
            statusBadge.setText(connected ? " Connected " : " Disconnected ");
            statusBadge.setBackground(connected ? GREEN : RED);
            if (!connected) {
                serverFilesModel.clear();
            }
            connectB.setEnabled(!connected);
            disconnectB.setEnabled(connected);
            hostTxF.setEnabled(!connected);
            portTxF.setEnabled(!connected);
            userTxF.setEnabled(!connected);
            sendB.setEnabled(connected);
            messageTxF.setEnabled(connected);
            updateFileButtons();
        });
    }

    @Override
    public void showFileList(java.util.List<String> files) {
        SwingUtilities.invokeLater(() -> {
            String selected = serverFilesList.getSelectedValue();
            serverFilesModel.clear();
            for (String name : files) {
                serverFilesModel.addElement(name);
            }
            serverFilesList.setSelectedValue(selected, true);  // keep selection
        });
    }

    @Override
    public void fileDownloaded(File file) {
        display("Downloaded " + file.getName() + " (" + formatSize(file.length())
                + ") to " + file.getParentFile().getAbsolutePath());
    }

    public void connectToServer(String host, int port, String userName) {
        try {
            client = new ChatClient(host, port, this, userName);
            display("Connected to " + host + ":" + port + " as " + userName);
            client.requestFileList();  // fill the server file list straight away
        } catch (IOException exception) {
            display("Could not connect to " + host + ":" + port
                    + ". Is the server running?");
            connectionChanged(false);
        }
    }

    // Test driver
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GUIConsole("127.0.0.1", 5555));
    }
}
