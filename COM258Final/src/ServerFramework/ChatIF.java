package ServerFramework;

/**
 * This interface implements the abstract method used to display objects onto
 * the client or server UIs.
 */
public interface ChatIF {

    //Method that when overridden is used to display objects onto a UI.
    public abstract void display(String message);

    /**
     * Called when the client connects or disconnects, so a UI can turn its
     * buttons on and off. Does nothing by default (e.g. ClientConsole).
     *
     * @param connected true if the client is now connected
     */
    default void connectionChanged(boolean connected) {
    }

    /**
     * Called when the server sends the list of files in its uploads folder.
     * By default the names are just displayed one per line.
     *
     * @param files the file names on the server
     */
    default void showFileList(java.util.List<String> files) {
        display("Files on server (" + files.size() + "):");
        for (String name : files) {
            display("  " + name);
        }
    }

    /**
     * Called after a file from the server has been saved locally.
     *
     * @param file where the downloaded file was saved
     */
    default void fileDownloaded(java.io.File file) {
        display("Downloaded " + file.getName() + " to " + file.getAbsolutePath());
    }
}
