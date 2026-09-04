/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Server;

/**
 *
 * @author abrar
 */
import java.net.*; 
public class MultiClientServer { 
    public static void main(String[] args) { 
	try { 
            DatabaseManager.initialize();
            ServerSocket server = new ServerSocket(5000); 
            System.out.println("Server running..."); 
		while (true) {
                    Socket socket = server.accept(); 
                    new ClientHandler(socket).start(); 
		} 
        } catch (Exception e) {
            e.printStackTrace(); 
	} 
    } 
}