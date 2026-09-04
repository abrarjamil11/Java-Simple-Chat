/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Server;

/**
 *
 * @author abrar
 */

import java.io.*;
import java.net.*;
import java.util.*;

public class ClientHandler extends Thread {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;

    public PrintWriter getOut() {
        return out;
    }

    // username → client
    public static Map<String, ClientHandler> users = new HashMap<>();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            String input;

            // 👇 MAIN LOOP (client messages)
            while ((input = in.readLine()) != null) {

                /* ======================
                   USER JOIN HANDLING
                   ====================== */
                if (input.startsWith("JOIN ")) {
                    username = input.substring(5);

                    // ✅ AFTER USER JOIN (HERE!)
                    users.put(username, this);
                    
                    // Send previous history
                    for (String histMsg : DatabaseManager.getPublicHistory(50)) {
                        out.println(histMsg);
                    }
                    
                    broadcast("➥ " + username + " joined the chat");
                    sendUserList();
                    sendGroupList();
                }

                /* ======================
                   GROUP MESSAGE
                   ====================== */
                else if (input.startsWith("MSG ")) {
                    String message = input.substring(4);
                    DatabaseManager.saveMessage(username, null, message);
                    broadcast(username + ": " + message);
                }

                /* ======================
                   PRIVATE MESSAGE
                   ====================== */
                else if (input.startsWith("PM ")) {
                    handlePrivateMessage(input);
                }
                
                /* ======================
                   GROUP CREATION
                   ====================== */
                else if (input.startsWith("CREATE_GROUP ")) {
                    // CREATE_GROUP <Name> <user1,user2,user3>
                    String[] parts = input.split(" ", 3);
                    if (parts.length >= 3) {
                        String groupName = parts[1];
                        String[] membersArr = parts[2].split(",");
                        List<String> members = new ArrayList<>(Arrays.asList(membersArr));
                        if (!members.contains(username)) members.add(username); // Ensure creator is memeber
                        
                        GroupManager.createGroup(groupName, members);
                        
                        // Notify members (Reload their group list)
                        for (String member : members) {
                            ClientHandler ch = users.get(member);
                            if (ch != null) ch.sendGroupList();
                        }
                    }
                }
                
                /* ======================
                   GROUP MESSAGING
                   ====================== */
                else if (input.startsWith("GRP_MSG ")) {
                    // Client sends: GRP_MSG <groupId> <message>
                    String[] parts = input.split(" ", 3);
                    if (parts.length >= 3) {
                        String groupId = parts[1];
                        String msg = parts[2];
                        GroupManager.broadcastToGroup(groupId, msg, username);
                    }
                }
                
                /* ======================
                   IMAGE & VIDEO
                   ====================== */
                else if (input.startsWith("IMG ") || input.startsWith("VID ")) {
                    DatabaseManager.saveMessage(username, null, input); // Save the whole raw command
                    broadcast(input); // Relay raw command, client parses sender from context or we append it? 
                    // WAIT: The current broadcast doesn't prepend sender for MSG, it does: broadcast(username + ": " + message);
                    // For IMG/VID, the client needs to know WHO sent it.
                    // Protocol change: Server rewrites to "IMG <username> <base64>"?
                    // OR: "server_broadcast: IMG <username> <base64>"
                    // Let's stick to consistent format.
                    // Existing MSG sends: "username: message"
                    // checking broadcast method: client.out.println(msg);
                    
                    // Let's change protocol slightly:
                    // Client sends: IMG <base64>
                    // Server broadcasts: IMG <username> <base64>
                    
                    String type = input.startsWith("IMG ") ? "IMG " : "VID ";
                    String content = input.substring(4);
                    String outMsg = type + username + " " + content;
                    
                    DatabaseManager.saveMessage(username, null, outMsg); 
                    broadcast(outMsg);
                }
            }

        } catch (Exception e) {
            System.out.println(username + " disconnected");

        } finally {
            /* ======================
               USER LEAVE HANDLING
               ====================== */
            if (username != null) {

                // ✅ AFTER USER LEAVE (HERE!)
                users.remove(username);
                broadcast("🚫 " + username + " left the chat");
                sendUserList();
            }

            try {
                socket.close();
            } catch (IOException e) {}
        }
    }

    /* ======================
       SEND ONLINE USER LIST
       ====================== */
    private void sendUserList() {
        StringBuilder sb = new StringBuilder("USERS ");
        for (String user : users.keySet()) {
            sb.append(user).append(",");
        }
        broadcast(sb.toString());
    }

    private void sendGroupList() {
        // Protocol: GROUPS <id:name>,<id:name>...
        List<String> groups = DatabaseManager.getUserGroups(username);
        StringBuilder sb = new StringBuilder("GROUPS ");
        for (String g : groups) {
            sb.append(g).append(",");
        }
        out.println(sb.toString());
    }

    /* ======================
       PRIVATE MESSAGE LOGIC
       ====================== */
    private void handlePrivateMessage(String input) {
        String[] parts = input.split(" ", 3);
        if (parts.length < 3) {
            out.println("⚠️ Invalid private message.");
            return;
        }

        String targetUser = parts[1];
        String message = parts[2];

        ClientHandler receiver = users.get(targetUser);

        if (receiver != null) {
            DatabaseManager.saveMessage(username, targetUser, message);
            receiver.out.println("🔒 " + username + " (private): " + message);
            out.println("🔒 To " + targetUser + ": " + message);
        } else {
            out.println("❌ User '" + targetUser + "' not online.");
        }
    }

    /* ======================
       BROADCAST MESSAGE
       ====================== */
    private void broadcast(String msg) {
        for (ClientHandler client : users.values()) {
            client.out.println(msg);
        }
    }
}