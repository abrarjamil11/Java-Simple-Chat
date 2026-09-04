package Server;

import java.util.*;

public class GroupManager {
    
    public static void createGroup(String groupName, List<String> members) {
        String groupId = UUID.randomUUID().toString();
        DatabaseManager.createGroup(groupId, groupName, members);
    }
    
    public static void broadcastToGroup(String groupId, String msg, String sender) {
        // 1. Get members from DB
        List<String> members = DatabaseManager.getGroupMembers(groupId);
        
        // 2. Save message to DB (group history)
        DatabaseManager.saveGroupMessage(sender, null, groupId, msg);
        
        // 3. Send to ALL online members (INCLUDING sender)
        for (String member : members) {
            ClientHandler client = ClientHandler.users.get(member);
            if (client != null) {
                // Protocol: GRP_MSG <groupId> <sender> <message>
                client.getOut().println(
                    "GRP_MSG " + groupId + " " + sender + " " + msg
                );
            }
        }
    }
}
