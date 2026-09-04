/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Client;

/**
 *
 * @author abrar
 */

import java.io.*;
import java.net.*;
import javax.swing.JOptionPane;


public class ChatClient {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private ChatWindow window;
    private String username;

    public ChatClient(String ip, int port, String username) {
    this.username = username;

    try {
        socket = new Socket(ip, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        // Send username to server
        out.println("JOIN " + username);

        window = new ChatWindow(this);

        new Thread(() -> {
            try {
                String msg;
                while ((msg = in.readLine()) != null) {
                    if (msg.startsWith("USERS ")) {
                        window.updateUserList(msg.substring(6));
                    } else if (msg.startsWith("GROUPS ")) {
                        window.updateGroupList(msg.substring(7));
                    } else if (msg.startsWith("GRP_MSG ")) {
                        // GRP_MSG <groupId> <sender> <message>
                        String[] parts = msg.split(" ", 4);
                        if (parts.length >= 4) {
                            String groupId = parts[1];
                            String sender = parts[2];
                            String content = parts[3];
                            window.addGroupMessage(groupId, sender, content);
                        }
                    } else {
                        window.addMessage(msg);
                    }
                }

            } catch (Exception e) {
                window.addMessage("Disconnected from server.");
            }
        }).start();

    } catch (Exception e) {
        javax.swing.JOptionPane.showMessageDialog(null,
                "Cannot connect to server",
                "Error",
                javax.swing.JOptionPane.ERROR_MESSAGE);
    }
}

    public void sendMessage(String msg) {
        out.println(msg);
    }
    
    public void sendGroupMessage(String msg) {
        out.println("MSG " + msg);
    }
    
    // NEW: Targeted group message
    public void sendGroupChatMessage(String groupId, String msg) {
        // GRP_MSG <groupId> <msg>
        out.println("GRP_MSG " + groupId + " " + msg);
    }
    
    public void createGroup(String groupName, String membersCsv) {
        // CREATE_GROUP <Name> <user1,user2>
        out.println("CREATE_GROUP " + groupName + " " + membersCsv);
    }

    public void sendPrivateMessage(String user, String msg) {
        out.println("PM " + user + " " + msg);
    }
    
    public void sendImage(File file) {
        try {
            String base64 = encodeFileToBase64(file);
            out.println("IMG " + base64);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void sendVideo(File file) {
        try {
            String base64 = encodeFileToBase64(file);
            // Protocol: VID <filename> <base64>
            out.println("VID " + file.getName() + " " + base64);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String encodeFileToBase64(File file) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        byte[] bytes = new byte[(int) file.length()];
        fileInputStream.read(bytes);
        fileInputStream.close();
        return java.util.Base64.getEncoder().encodeToString(bytes);
    }
    
    public String getUsername() {
        return username;
    }



    public static void main(String[] args) {
        String username = javax.swing.JOptionPane.showInputDialog(
            null,
            "Enter your username:",
            "Login",
            javax.swing.JOptionPane.PLAIN_MESSAGE
        );
        if (username == null || username.trim().isEmpty()) {
        System.exit(0);
        }

        new ChatClient("127.0.0.1", 5000, username.trim());
    }
}
