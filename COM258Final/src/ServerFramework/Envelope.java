package ServerFramework;

import java.io.Serializable;

/**
 * An Envelope is the message object that carries a command between the
 * client and the server.
 *
 * command - what to do (e.g. "who", "#ftpUpload", "#ftplist", "#ftpget")
 * arg1    - a String argument (e.g. a user name or a file name)
 * arg2    - any Serializable object (e.g. a list of names or a byte[] of file data)
 */
public class Envelope implements Serializable {

    private static final long serialVersionUID = 1L;

    private String command;
    private String arg1;
    private Object arg2;
    
    //Makes a full Envelope with all three parts.
    public Envelope(String command, String arg1, Object arg2) {
        this.command = command;
        this.arg1 = arg1;
        this.arg2 = arg2;
    }
    //Makes an Envelope that has no data part.
    public Envelope(String command, String arg1) {
        this.command = command;
        this.arg1 = arg1;
        this.arg2 = null;
    }
    //Makes an empty Envelope.The caller fills them later with the setters. Example: ChatClient uses this for "pm" and "who".
    public Envelope() {
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getArg1() {
        return arg1;
    }

    public void setArg1(String arg1) {
        this.arg1 = arg1;
    }

    public Object getArg2() {
        return arg2;
    }
    //The server uses env.setArg2(users) in the "who" command to put the user list into the same Envelope before sending it back.
    public void setArg2(Object arg2) {
        this.arg2 = arg2;
    }

    /**
     * Readable description for server logs. A file's bytes are summarised as
     * a size instead of being printed.
     * @return 
     */
    @Override
    public String toString() {
        String data;
        if (arg2 instanceof byte[]) {
            data = ((byte[]) arg2).length + " bytes";
        } else {
            data = String.valueOf(arg2);
        }
        return "Envelope[" + command + ", " + arg1 + ", " + data + "]";
    }

}
