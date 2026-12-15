package ServerFramework;

import java.util.List;

/**
 * This interface implements the abstract method used to display objects onto
 * the client or server UIs.
 * The extra methods are default methods: a text UI such as ClientConsole
 * gets a working version for free, while GUIConsole overrides them to
 * update its Swing components.
 */
public interface ChatIF {

    /**
     *Method that when overridden is used to display objects onto a UI.
     * @param message
     */
    public abstract void display(String message);

    /**
     * Called when the server sends the list of files in its uploads folder.
     * @param files
     */
    default void displayFileList(List<String> files) {
        display("Files on server (" + files.size() + "):");
        for (String f : files) {
            display("  " + f);
        }
    }

    /**
     * Called when the server sends the list of users who are online (who).
     * @param users
     */
    default void displayUserList(List<String> users) {
        display("Users online (" + users.size() + "):");
        for (String u : users) {
            display("  " + u);
        }
    }

    /**
     * Called after a downloaded file has been saved on this computer.
     * @param fileName
     * @param savedPath
     */
    default void fileDownloaded(String fileName, String savedPath) {
        display("Downloaded " + fileName + " to " + savedPath);
    }

    /**
     * Called when the connection to the server opens or closes.
     * GUIConsole overrides it to turn buttons on/off and clear the file list.
     * @param connected
     */
    default void connectionChanged(boolean connected) {
    }
}
