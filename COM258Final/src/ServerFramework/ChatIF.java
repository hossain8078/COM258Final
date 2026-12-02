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
}
