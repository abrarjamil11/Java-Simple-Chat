package Client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class ChatWindow extends JFrame {

    // UI Components
    private JPanel rightPanel; // The main chat area container
    private JPanel chatPanel; // The vertical box for messages
    private JScrollPane chatScroll;
    private JTextField messageField;
    private JLabel chatTitle;
    private String username;
    
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    
    private JList<String> groupList;
    private DefaultListModel<String> groupListModel;

    // State
    private ChatClient client;
    private String currentChatId = "General"; // "General", username, or groupId
    private boolean isGroupChat = false;
    
    // History Cache: ChatID -> List of Messages (HTML/Raw)
    private Map<String, List<String>> chatHistory = new HashMap<>();
    // Group name -> Group ID mapping
    private Map<String, String> groupNameToId = new HashMap<>();



    public ChatWindow(ChatClient client) {
        this.client = client;

        setTitle("ChatApp - " + client.getUsername());
        setSize(680, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Initialize History for General
        chatHistory.put("General Group", new ArrayList<>());

        /* ================= LEFT SIDEBAR ================= */
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setPreferredSize(new Dimension(230, 0));
        leftPanel.setBackground(new Color(255, 255, 255));
        leftPanel.setBorder(BorderFactory.createMatteBorder(0, 3, 2, 2, Color.LIGHT_GRAY));

        // Header (My Profile)
        JPanel leftHeader = new JPanel(new BorderLayout());
        leftHeader.setBackground(new Color(240, 240, 240));
        leftHeader.setBorder(new EmptyBorder(10, 15, 10, 15));
        JLabel myLabel = new JLabel("🙂 " + client.getUsername());
        myLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        
        JButton newGroupBtn = new JButton("Create Group");
        newGroupBtn.setMargin(new Insets(2, 5, 2, 5));
        newGroupBtn.addActionListener(e -> showCreateGroupDialog());
        
        leftHeader.add(myLabel, BorderLayout.CENTER);
        leftHeader.add(newGroupBtn, BorderLayout.EAST);
        
        // Lists (Tabbed or Split)
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        styleList(userList);
        userList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && userList.getSelectedValue() != null) {
                groupList.clearSelection();
                switchToChat(userList.getSelectedValue(), false);
            }
        });

        groupListModel = new DefaultListModel<>();
        groupList = new JList<>(groupListModel);
        styleList(groupList);
        groupList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && groupList.getSelectedValue() != null) {
                userList.clearSelection();

                String groupName = groupList.getSelectedValue();
                String groupId = groupNameToId.get(groupName);
                

                if (groupId != null) {
                    switchToChat(groupId + ":" + groupName, true);
                }
            }
        });

        
        

        // Split Pane for Users/Groups
        JPanel listsPanel = new JPanel(new GridLayout(2, 1));
        
        JPanel p1 = new JPanel(new BorderLayout());
        p1.add(new JLabel("  Direct Messages"), BorderLayout.NORTH);
        p1.add(new JScrollPane(userList), BorderLayout.CENTER);
        
        JPanel p2 = new JPanel(new BorderLayout());
        p2.add(new JLabel("  Groups"), BorderLayout.NORTH);
        p2.add(new JScrollPane(groupList), BorderLayout.CENTER);
        
        listsPanel.add(p1);
        listsPanel.add(p2);

        leftPanel.add(leftHeader, BorderLayout.NORTH);
        leftPanel.add(listsPanel, BorderLayout.CENTER);

        /* ================= RIGHT CHAT AREA ================= */
        rightPanel = new JPanel(new BorderLayout());
        
        // Chat Header
        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(new Color(18, 140, 126));
        chatHeader.setBorder(new EmptyBorder(10, 20, 10, 20));
        chatTitle = new JLabel("General Group");
        chatTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        chatTitle.setForeground(new Color(0, 0, 0));
        chatHeader.add(chatTitle, BorderLayout.WEST);
        
        // Chat Body
        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(new Color(236, 229, 221));
        
        chatScroll = new JScrollPane(chatPanel);
        chatScroll.setBorder(null);

        // Chat Input
        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setBackground(new Color(240, 240, 240));
        inputPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton attachBtn = new JButton("📎");
        attachBtn.addActionListener(e -> chooseFile());
        
        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        
        JButton sendBtn = new JButton("➤");
        sendBtn.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        inputPanel.add(attachBtn, BorderLayout.WEST);
        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);

        rightPanel.add(chatHeader, BorderLayout.NORTH);
        rightPanel.add(chatScroll, BorderLayout.CENTER);
        rightPanel.add(inputPanel, BorderLayout.SOUTH);

        /* ================= MAIN ADD ================= */
        add(leftPanel, BorderLayout.WEST);
        add(rightPanel, BorderLayout.CENTER);

        // Default to General (or first user)
        switchToChat("General Group", false);
        
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    
    
    private void styleList(JList<?> list) {
        list.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        list.setFixedCellHeight(40);
        list.setSelectionBackground(new Color(230, 230, 230));
        list.setSelectionForeground(Color.BLACK);
    }

    /* ================= LOGIC ================= */

    private void switchToChat(String id, boolean isGroup) {
        this.currentChatId = id;
        this.isGroupChat = isGroup;
        
        String name = isGroup ? id.split(":")[1] : id;
        chatTitle.setText(name);
        
        // Render History
        chatPanel.removeAll();
        chatPanel.revalidate();
        chatPanel.repaint();
        
        if (!chatHistory.containsKey(id)) {
            chatHistory.put(id, new ArrayList<>());
        }
        
        for (String msg : chatHistory.get(id)) {
            renderMessageBubble(msg);
        }
    }
    
    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) return;
        
        if (currentChatId.equals("General Group")) {
             client.sendGroupMessage(text); // Default global chat
        } else if (isGroupChat) {
             String groupId = currentChatId.split(":")[0];
             client.sendGroupChatMessage(groupId, text);
        } else {
             client.sendPrivateMessage(currentChatId, text);
             // Echo to self for PM
             addMessage("ME: " + text); // We need to handle "ME" specially in addMessage or just mock it here
        }
        messageField.setText("");
    }
    
    public void addMessage(String msg) {
        // Decide which chat this belongs to
        // MSG format: "sender: text"
        // PM format: "🔒 sender (private): text" or "🔒 To target: text"
        // GRP format: handled in addGroupMessage
        
        // For simple "General" chat (legacy MSG)
        // We treat that as "General" ID
        
        String targetChatId = "General Group";
        
        if (msg.startsWith("🔒 To ")) {
            // Outgoing PM: "🔒 To User: hello"
            String user = msg.split(":")[0].substring(5).trim();
            targetChatId = user;
        } else if (msg.startsWith("🔒 ")) {
            // Incoming PM: "🔒 User (private): hello"
             String user = msg.split(" ")[1];
             targetChatId = user;
        }
        
        storeAndRender(targetChatId, msg);
    }
    
    public void addGroupMessage(String groupId, String sender, String content) {
        // Find the group name from ID if possible, but our key is "ID:Name"
        // We need to match the ID
        String targetKey = null;
        for (String key : chatHistory.keySet()) {
             if (key.startsWith(groupId + ":")) {
                 targetKey = key;
                 break;
             }
        }
        if (targetKey == null) return; // Group not known yet?
        
        String displayMsg = sender + ": " + content;
        storeAndRender(targetKey, displayMsg);
    }
    
    private void storeAndRender(String chatId, String msg) {
        SwingUtilities.invokeLater(() -> {
            if (!chatHistory.containsKey(chatId)) chatHistory.put(chatId, new ArrayList<>());
            chatHistory.get(chatId).add(msg);
            
            if (currentChatId.equals(chatId)) {
                renderMessageBubble(msg);
            } else {
                // Optional: Show unread indicator
            }
        });
    }

    private void renderMessageBubble(String msg) {
        // Logic similar to previous addMessage, but purely for UI
        String sender = "";
        String text = "";
        Component contentComp;

        // Parse (Simplified for brevity, assumes standard formats or IMG/VID prefixes preserved in history)
        if (msg.startsWith("IMG ")) {
             // ... parse IMG
             String[] parts = msg.split(" ", 3);
             if (parts.length >= 3) {
                  sender = parts[1];
                  contentComp = renderImage(parts[2]);
             } else contentComp = new JLabel();
        } else if (msg.startsWith("VID ")) {
             // ... parse VID
             String[] parts = msg.split(" ", 4);
             if (parts.length >= 4) {
                  sender = parts[1];
                  contentComp = renderVideo(parts[2], parts[3]);
             } else contentComp = new JLabel();
        } else {
             // Text
             if (msg.contains(":")) {
                 String[] parts = msg.split(":", 2);
                 sender = parts[0];
                 text = parts[1];
             } else {
                 text = msg;
             }
            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            /* Sender label (small, top-left) */
            if (!sender.isEmpty() && currentChatId.equals("General Group")) {
                JLabel senderLabel = new JLabel(sender);
                senderLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                senderLabel.setForeground(Color.GRAY);
                senderLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                textPanel.add(senderLabel);
            }

            /* Message text */
            JLabel messageLabel = new JLabel(
                "<html><p style='width:220px; margin:0'>" + text + "</p></html>"
            );
            messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            
            textPanel.add(messageLabel);

            contentComp = textPanel;
        }
        
        boolean isMe = sender.contains(client.getUsername()) || msg.startsWith("🔒 To ") || sender.equals("ME");
        
        Color bubbleColor = isMe ? new Color(50, 217, 112) : new Color(106, 208, 252);
        RoundedBubble bubble = new RoundedBubble(bubbleColor, 18); // 18 = roundness
        bubble.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        bubble.add(contentComp, BorderLayout.CENTER);

        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(5, 10, 5, 10));
        
        if (isMe) wrapper.add(bubble, BorderLayout.EAST);
        else wrapper.add(bubble, BorderLayout.WEST);
        
        chatPanel.add(wrapper);
        chatPanel.add(Box.createVerticalStrut(2));
        
        chatPanel.revalidate();
        chatPanel.repaint();
        SwingUtilities.invokeLater(() -> chatScroll.getVerticalScrollBar().setValue(chatScroll.getVerticalScrollBar().getMaximum()));
    }
    
    class RoundedBubble extends JPanel {
        private final int radius;
        private final Color bg;

        public RoundedBubble(Color bg, int radius) {
            this.bg = bg;
            this.radius = radius;
            setOpaque(false);
            setLayout(new BorderLayout());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    
    // Updates
    public void updateUserList(String users) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            userListModel.addElement("General Group"); // Always have general
            
            String[] list = users.split(",");
            for (String u : list) {
                if (!u.isEmpty() && !u.equals(client.getUsername())) userListModel.addElement(u);
            }
        });
    }
    
    public void updateGroupList(String groupsProp) {
        SwingUtilities.invokeLater(() -> {
            groupListModel.clear();
            groupNameToId.clear();

            String[] list = groupsProp.split(",");
            for (String g : list) {
                if (!g.isEmpty() && g.contains(":")) {
                    String[] parts = g.split(":", 2);
                    String groupId = parts[0];
                    String groupName = parts[1];

                    groupNameToId.put(groupName, groupId);
                    groupListModel.addElement(groupName); // ✅ show name only
                }
            }
        });
    }

    
    private void showCreateGroupDialog() {
        // Modal to select users
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JTextField nameField = new JTextField();
        
        // Mocking user selection for simplicity (comma separated)
        // In real app, use CheckBox list
        JTextArea membersField = new JTextArea(3, 20);
        membersField.setText("user1,user2");
        
        panel.add(new JLabel("Group Name:"), BorderLayout.NORTH);
        panel.add(nameField, BorderLayout.CENTER);
        panel.add(new JScrollPane(membersField), BorderLayout.SOUTH);
        
        int res = JOptionPane.showConfirmDialog(this, panel, "Create Group", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            String mems = membersField.getText().trim();
            if (!name.isEmpty()) {
                client.createGroup(name, mems);
            }
        }
    }
    
    private void chooseFile() {
         JFileChooser fileChooser = new JFileChooser();
        int ret = fileChooser.showOpenDialog(this);
        if (ret == JFileChooser.APPROVE_OPTION) {
            File f = fileChooser.getSelectedFile();
            String name = f.getName().toLowerCase();
            if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
                client.sendImage(f);
            } else if (name.endsWith(".mp4") || name.endsWith(".avi") || name.endsWith(".mov")) {
                client.sendVideo(f);
            }
        }
    }
    
    // ... renderImage / renderVideo helpers (Same as before) ...
    private Component renderImage(String base64) {
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            BufferedImage img = ImageIO.read(bis);
            if (img != null) {
                Image scaled = img.getScaledInstance(360, -1, Image.SCALE_SMOOTH);
                return new JLabel(new ImageIcon(scaled));
            }
        } catch (Exception e) {}
        return new JLabel("[Image]");
    }

    private Component renderVideo(String filename, String base64) {
        JButton btn = new JButton("▶ " + filename);
        btn.addActionListener(e -> {
            try {
                byte[] bytes = Base64.getDecoder().decode(base64);
                File temp = new File(System.getProperty("java.io.tmpdir"), filename);
                FileOutputStream fos = new FileOutputStream(temp);
                fos.write(bytes);
                fos.close();
                Desktop.getDesktop().open(temp);
            } catch (Exception ex) { }
        });
        return btn;
    }
}