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

    public Envelope(String command, String arg1, Object arg2) {
        this.command = command;
        this.arg1 = arg1;
        this.arg2 = arg2;
    }

    public Envelope(String command, String arg1) {
        this.command = command;
        this.arg1 = arg1;
        this.arg2 = null;
    }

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

    public void setArg2(Object arg2) {
        this.arg2 = arg2;
    }

    /**
     * Readable description for server logs. A file's bytes are summarised as
     * a size instead of being printed.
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
