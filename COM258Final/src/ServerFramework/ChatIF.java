package ServerFramework;

/**
 * This interface implements the abstract method used to display objects onto
 * the client or server UIs.
 *
 * The extra methods are default methods: a text UI such as ClientConsole
 * gets a working version for free, while GUIConsole overrides them to
 * update its Swing components.
 */
public interface ChatIF {

    //Method that when overridden is used to display objects onto a UI.
    public abstract void display(String message);

    /**
     * Called when the connection to the server opens or closes.
     */
    default void connectionChanged(boolean connected) {
    }
}
