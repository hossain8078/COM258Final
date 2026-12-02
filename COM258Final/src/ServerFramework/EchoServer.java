package ServerFramework;

import java.util.ArrayList;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

        try {
            this.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    //Instance methods ************************************************
    /**
     * This method handles any messages received from the client.
     *
     * @param msg The message received from the client.
     * @param client The connection from which the message originated.
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);
        } else {
            // put the sender's name in front of chat messages
            String sender = getUserName(client);
            this.sendToAllClientsInRoom(sender + ": " + msg, client);
        }
    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        if (env.getCommand().equals("login")) {
            String userName = env.getArg1();
            userName = (userName == null) ? "" : userName.trim();
            if (userName.isEmpty()) {
                userName = "guest" + client.getId();
            }
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");
        } else if (env.getCommand().equals("join")) {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient("You are now in " + env.getArg1(), client);

        } else if (env.getCommand().equals("pm")) {
            String user = env.getArg1();
            String msg = env.getArg2().toString();

            msg = "(private) " + getUserName(client) + ": " + msg.trim();
            this.sendToAClient(msg, user);
        } else if (env.getCommand().equals("yell")) {
            this.sendToAllClients(getUserName(client) + " yelled: " + env.getArg1());
        } else if (env.getCommand().equals("who")) {
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);

        }
    }

    // returns the client's user name, or "unknown" if it has not logged in
    public String getUserName(ConnectionToClient client) {
        Object name = client.getInfo("userName");
        return (name == null) ? "unknown" : name.toString();
    }

    public void sendDirectlyToClient(Object message, ConnectionToClient client) {
        try {
            client.sendToClient(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ArrayList<String> getUsers() {

        ArrayList<String> users = new ArrayList<>();
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {

            ConnectionToClient c2c = (ConnectionToClient) clientThreadList[i];
            Object user = c2c.getInfo("userName");
            if (user != null) {
                users.add(user.toString());
            }

        }
        return users;
    }

    public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                Object thisUser = target.getInfo("userName");
                if (thisUser != null && thisUser.toString().equals(user)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        Object room = client.getInfo("room");
        if (room == null) {
            room = "lobby";
        }

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                Object targetRoom = target.getInfo("room");
                if (targetRoom == null) {
                    targetRoom = "lobby";
                }
                if (targetRoom.equals(room)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * starts listening for connections.
     */
    @Override
    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * stops listening for connections.
     */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    //Class methods ***************************************************
    /**
     * This method is responsible for the creation of the server instance (there
     * is no UI in this phase).
     *
     * @param args[0] The port number to listen on. Defaults to 5555 if no
     * argument is entered.
     */
    public static void main(String[] args) {
        int port = 0; //Port to listen on

        port = DEFAULT_PORT; //Set port to 5555

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    protected void clientDisconnected(ConnectionToClient client) {

        System.out.println("<Client disconected:" + client + ">");

    }

    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client disconected:" + client + " was removed from session>");
    }

}
//End of EchoServer class
