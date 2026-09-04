package Server;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String URL = "jdbc:sqlite:chat.db";

    public static void initialize() {
        String sqlMessages = "CREATE TABLE IF NOT EXISTS messages (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "sender TEXT NOT NULL," +
                     "receiver TEXT," + // NULL for public, User for private
                     "group_id TEXT," + // NEW: for group messages
                     "content TEXT," +
                     "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP" +
                     ");";
        
        String sqlGroups = "CREATE TABLE IF NOT EXISTS groups (" +
                           "id TEXT PRIMARY KEY, " +
                           "name TEXT NOT NULL);";

        String sqlMembers = "CREATE TABLE IF NOT EXISTS group_members (" +
                            "group_id TEXT, " +
                            "username TEXT, " +
                            "PRIMARY KEY (group_id, username));";
        
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlMessages);
            stmt.execute(sqlGroups);
            stmt.execute(sqlMembers);
            System.out.println("Database initialized (Tables: messages, groups, group_members).");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void saveMessage(String sender, String receiver, String content) {
        saveGroupMessage(sender, receiver, null, content);
    }
    
    public static void saveGroupMessage(String sender, String receiver, String groupId, String content) {
        String sql = "INSERT INTO messages(sender, receiver, group_id, content) VALUES(?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, sender);
            pstmt.setString(2, receiver);
            pstmt.setString(3, groupId);
            pstmt.setString(4, content);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public static void createGroup(String groupId, String name, List<String> members) {
        String sqlGroup = "INSERT INTO groups(id, name) VALUES(?, ?)";
        String sqlMember = "INSERT INTO group_members(group_id, username) VALUES(?, ?)";
        
        try (Connection conn = DriverManager.getConnection(URL)) {
             conn.setAutoCommit(false);
             try (PreparedStatement pg = conn.prepareStatement(sqlGroup);
                  PreparedStatement pm = conn.prepareStatement(sqlMember)) {
                 
                 pg.setString(1, groupId);
                 pg.setString(2, name);
                 pg.executeUpdate();
                 
                 for (String member : members) {
                     pm.setString(1, groupId);
                     pm.setString(2, member);
                     pm.executeUpdate();
                 }
                 conn.commit();
             } catch(SQLException ex) {
                 conn.rollback();
                 ex.printStackTrace();
             }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public static List<String> getUserGroups(String username) {
        List<String> groups = new ArrayList<>();
        String sql = "SELECT g.id, g.name FROM groups g " +
                     "JOIN group_members gm ON g.id = gm.group_id " +
                     "WHERE gm.username = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            while(rs.next()) {
                groups.add(rs.getString("id") + ":" + rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return groups;
    }
    
    public static List<String> getGroupMembers(String groupId) {
         List<String> members = new ArrayList<>();
         String sql = "SELECT username FROM group_members WHERE group_id = ?";
         try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, groupId);
            ResultSet rs = pstmt.executeQuery();
            while(rs.next()) {
                members.add(rs.getString("username"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return members;
    }

    public static List<String> getPublicHistory(int limit) {
        List<String> history = new ArrayList<>();
        // Get last N messages, then sort them chronologically
        String sql = "SELECT sender, content, timestamp FROM (" +
                     "  SELECT sender, content, timestamp FROM messages " +
                     "  WHERE receiver IS NULL " +
                     "  ORDER BY timestamp DESC LIMIT ?" +
                     ") ORDER BY timestamp ASC";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                String sender = rs.getString("sender");
                String content = rs.getString("content");
                // Format: "sender: content" or similar, to match chat format
                history.add(sender + ": " + content);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }
}
