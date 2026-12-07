/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package ServerFramework;

/**
 * This interface implements the abstract method used to display objects onto
 * the client or server UIs.
 */
public interface ChatIF {

    //Method that when overridden is used to display objects onto a UI.
    public abstract void display(String message);
}
