package ServerFramework;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Enumeration;

/**
 * Swing client for chatting and transferring files with the EchoServer.
 *
 * Left side: chat. Right side: file transfer (browse, upload, list, download).
 * All server communication goes through the ChatClient; this class only
 * builds the window and reacts to the ChatIF callbacks.
 */
public class GUIConsole extends JFrame implements ChatIF {

    // Colours and fonts ************************************************
    private static final Color HEADER_BG = new Color(0x1E, 0x2A, 0x3A);
    private static final Color APP_BG = new Color(0xEE, 0xF2, 0xF7);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_BORDER = new Color(0xD5, 0xDD, 0xE8);
    private static final Color ACCENT = new Color(0x2F, 0x6F, 0xEB);
    private static final Color SUCCESS = new Color(0x1E, 0x9E, 0x6A);
    private static final Color DANGER = new Color(0xD6, 0x45, 0x45);
    private static final Color NEUTRAL = new Color(0x5B, 0x67, 0x7A);
    private static final Color MUTED_TEXT = new Color(0x6B, 0x77, 0x8C);

    private static final Font BASE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    private static final Font BOLD_FONT = BASE_FONT.deriveFont(Font.BOLD);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 19);
    private static final Font SECTION_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);

    // Client state *****************************************************
    ChatClient client;

    /** The file chosen with Browse, kept here until it is uploaded. */
    private File selectedFile;

    // Connection controls **********************************************
    private JTextField hostTxF = new JTextField("127.0.0.1", 10);
    private JTextField portTxF = new JTextField("5555", 5);
    private JTextField userTxF = new JTextField("guest", 9);
    private JButton connectB = makeButton("Connect", SUCCESS);
    private JButton disconnectB = makeButton("Disconnect", NEUTRAL);
    private JButton quitB = makeButton("Quit", DANGER);
    private JLabel statusPill = new JLabel();

    // Chat controls ****************************************************
    private JTextArea messageList = new JTextArea();
    private JTextField messageTxF = new JTextField();
    private JButton sendB = makeButton("Send", ACCENT);

    // File transfer controls *******************************************
    private JButton browseB = makeButton("Browse...", NEUTRAL);
    private JButton uploadB = makeButton("Upload", ACCENT);
    private JLabel selectedFileLB = new JLabel("No file selected");
    private JLabel selectedSizeLB = new JLabel(" ");

    // Status bar *******************************************************
    private JLabel statusBar = new JLabel("Enter a host, port and user name, then press Connect.");

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");

    public GUIConsole(String host, int port) {
        super("COMP 258 - Chat & File Transfer");

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1000, 640);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(APP_BG);
        setContentPane(root);

        root.add(buildTop(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        addListeners();
        updateControls(false);
        setVisible(true);
        userTxF.requestFocusInWindow();
    }

    // Layout ***********************************************************

    /** Title bar plus the host / port / user connection bar. */
    private JPanel buildTop() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel title = new JLabel("Chat & File Transfer");
        title.setFont(TITLE_FONT);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("COMP 258 Final Project  |  Client-Server Framework");
        subtitle.setFont(BASE_FONT);
        subtitle.setForeground(new Color(0xA9, 0xB7, 0xC9));

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        statusPill.setOpaque(true);
        statusPill.setFont(BOLD_FONT);
        statusPill.setForeground(Color.WHITE);
        statusPill.setBorder(new EmptyBorder(6, 14, 6, 14));
        JPanel pillHolder = new JPanel(new GridBagLayout());
        pillHolder.setOpaque(false);
        pillHolder.add(statusPill);
        header.add(pillHolder, BorderLayout.EAST);

        JPanel connection = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        connection.setBackground(CARD_BG);
        connection.setBorder(new MatteBorder(0, 0, 1, 0, CARD_BORDER));
        connection.add(fieldLabel("Host"));
        connection.add(hostTxF);
        connection.add(fieldLabel("Port"));
        connection.add(portTxF);
        connection.add(fieldLabel("User Name"));
        connection.add(userTxF);
        connection.add(connectB);
        connection.add(disconnectB);
        connection.add(Box.createHorizontalStrut(12));
        connection.add(quitB);

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(connection, BorderLayout.SOUTH);
        return top;
    }

    /** Chat on the left, file transfer on the right. */
    private JComponent buildCenter() {
        JPanel chat = buildChatCard();
        JPanel files = buildFileCard();
        // Starting widths: a bit more room for chat than for files
        chat.setPreferredSize(new Dimension(560, 400));
        files.setPreferredSize(new Dimension(400, 400));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, chat, files);
        split.setResizeWeight(0.6);
        split.setDividerSize(10);
        split.setBorder(new EmptyBorder(12, 12, 6, 12));
        split.setBackground(APP_BG);
        split.setContinuousLayout(true);
        return split;
    }

    private JPanel buildChatCard() {
        JPanel card = card("Chat");

        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);
        messageList.setFont(BASE_FONT);
        messageList.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(messageList);
        scroll.setBorder(new LineBorder(CARD_BORDER));
        card.add(scroll, BorderLayout.CENTER);

        JLabel hint = new JLabel("Commands: #who   #pm <user> <msg>   #join <room>   #yell <msg>");
        hint.setFont(BASE_FONT.deriveFont(12f));
        hint.setForeground(MUTED_TEXT);

        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        messageTxF.setFont(BASE_FONT);
        input.add(messageTxF, BorderLayout.CENTER);
        input.add(sendB, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(10, 0, 0, 0));
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(hint, BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildFileCard() {
        JPanel card = card("File Transfer");

        // 1. Upload section
        JPanel upload = new JPanel(new BorderLayout(8, 4));
        upload.setOpaque(false);
        upload.add(sectionLabel("Upload a file"), BorderLayout.NORTH);

        selectedFileLB.setFont(BOLD_FONT);
        selectedSizeLB.setFont(BASE_FONT.deriveFont(12f));
        selectedSizeLB.setForeground(MUTED_TEXT);
        JPanel fileInfo = new JPanel(new GridLayout(2, 1));
        fileInfo.setOpaque(false);
        fileInfo.add(selectedFileLB);
        fileInfo.add(selectedSizeLB);

        JPanel uploadButtons = new JPanel(new GridLayout(1, 2, 6, 0));
        uploadButtons.setOpaque(false);
        uploadButtons.add(browseB);
        uploadButtons.add(uploadB);

        upload.add(fileInfo, BorderLayout.CENTER);
        upload.add(uploadButtons, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(upload, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatusBar() {
        statusBar.setFont(BASE_FONT.deriveFont(12f));
        statusBar.setForeground(NEUTRAL);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(APP_BG);
        bar.setBorder(new EmptyBorder(2, 16, 8, 16));
        bar.add(statusBar, BorderLayout.WEST);
        return bar;
    }

    // Event handlers ***************************************************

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
    public void display(String message) {
        final String line = "[" + timeFormat.format(new Date()) + "]  " + message + "\n";
        SwingUtilities.invokeLater(() -> {
            messageList.append(line);
            messageList.setCaretPosition(messageList.getDocument().getLength());
        });
    }


    @Override
    public void connectionChanged(final boolean connected) {
        SwingUtilities.invokeLater(() -> {
            updateControls(connected);
            if (!connected) {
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

        statusPill.setText(connected ? "●  Connected" : "●  Disconnected");
        statusPill.setBackground(connected ? SUCCESS : DANGER);
    }

    private void setStatus(String text) {
        statusBar.setText(text);
    }

    private static JPanel card(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(new LineBorder(CARD_BORDER), new EmptyBorder(12, 14, 14, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(SECTION_FONT.deriveFont(16f));
        heading.setForeground(HEADER_BG);
        card.add(heading, BorderLayout.NORTH);
        return card;
    }

    private static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(BOLD_FONT.deriveFont(11f));
        l.setForeground(ACCENT);
        l.setBorder(new EmptyBorder(0, 0, 4, 0));
        return l;
    }

    private static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BOLD_FONT);
        l.setForeground(NEUTRAL);
        return l;
    }

    private static JButton makeButton(String text, Color color) {
        final JButton b = new JButton(text);
        b.setFont(BOLD_FONT);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        final Color hover = color.darker();
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (b.isEnabled()) {
                    b.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setBackground(color);
            }
        });
        return b;
    }

    /** Uses one font for every Swing component. */
    private static void setDefaultFont(Font font) {
        FontUIResource f = new FontUIResource(font);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, f);
            }
        }
    }

    //Test driver
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            setDefaultFont(BASE_FONT);
            new GUIConsole("127.0.0.1", EchoServer.DEFAULT_PORT);
        });
    }
}
