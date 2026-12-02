/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class SkillSwapApp extends JFrame {
    private SkillManager manager = new SkillManager();
    private JComboBox<String> userBox = new JComboBox<>();
    private DefaultTableModel postModel = new DefaultTableModel(new String[]{"ID", "Owner", "Teaches", "Wants"}, 0);
    private DefaultTableModel userModel = new DefaultTableModel(new String[]{"ID", "Name", "Role", "Max Swaps", "Done", "Points"}, 0);
    private DefaultTableModel swapModel = new DefaultTableModel(new String[]{"Swap ID", "Requester", "Provider", "Topic"}, 0);
    private JTable postTable = new JTable(postModel);

    public SkillSwapApp() {
        setTitle("SkillSwap UM — Peer Knowledge Sharing");
        setSize(880, 580);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Active Student:"));
        top.add(userBox);
        JButton swapBtn = new JButton("Swap Selected Skill");
        top.add(swapBtn);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Skill Marketplace", new JScrollPane(postTable));
        tabs.addTab("Students & Points", new JScrollPane(new JTable(userModel)));
        tabs.addTab("Swap History", new JScrollPane(new JTable(swapModel)));
        add(tabs, BorderLayout.CENTER);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setPreferredSize(new Dimension(280, 0));

        JTextField teachField = new JTextField();
        JTextField learnField = new JTextField();
        JButton postBtn = new JButton("Post Skill");
        JPanel postPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        postPanel.setBorder(BorderFactory.createTitledBorder("1. Offer a Skill"));
        postPanel.add(new JLabel("Skill You Teach:"));
        postPanel.add(teachField);
        postPanel.add(new JLabel("Skill You Want:"));
        postPanel.add(learnField);
        postPanel.add(postBtn);

        JTextField aiField = new JTextField();
        JButton aiBtn = new JButton("Ask AI Matchmaker");
        JPanel aiPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        aiPanel.setBorder(BorderFactory.createTitledBorder("2. AI Study Advisor"));
        aiPanel.add(new JLabel("Topic to Learn:"));
        aiPanel.add(aiField);
        aiPanel.add(aiBtn);

        JComboBox<String> roleBox = new JComboBox<>(new String[]{"UG", "PG"});
        JTextField idField = new JTextField();
        JTextField nameField = new JTextField();
        JButton regBtn = new JButton("Register");
        JPanel regPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        regPanel.setBorder(BorderFactory.createTitledBorder("3. Register Student"));
        regPanel.add(roleBox);
        regPanel.add(new JLabel("Matric ID:"));
        regPanel.add(idField);
        regPanel.add(new JLabel("Name:"));
        regPanel.add(nameField);
        regPanel.add(regBtn);

        right.add(postPanel);
        right.add(aiPanel);
        right.add(regPanel);
        add(right, BorderLayout.EAST);

        swapBtn.addActionListener(e -> {
            try {
                manager.doSwap(postTable.getSelectedRow(), getSelectedUserId());
                refreshTables();
                JOptionPane.showMessageDialog(this, "Swap recorded & saved to swaps.txt!");
            } catch (InvalidSwapException | QuotaExceededException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Swap Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        postBtn.addActionListener(e -> {
            try {
                manager.addPost(getSelectedUserId(), teachField.getText(), learnField.getText());
                teachField.setText("");
                learnField.setText("");
                refreshTables();
            } catch (InvalidSwapException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        aiBtn.addActionListener(e -> {
            try {
                String result = manager.askAi(getSelectedUserId(), aiField.getText());
                JOptionPane.showMessageDialog(this, result, "AI Study Advisor", JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidSwapException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "AI Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        regBtn.addActionListener(e -> {
            try {
                manager.registerUser((String) roleBox.getSelectedItem(), idField.getText(), nameField.getText());
                idField.setText("");
                nameField.setText("");
                refreshTables();
                JOptionPane.showMessageDialog(this, "Student registered!");
            } catch (InvalidSwapException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        refreshTables();
    }

    private String getSelectedUserId() {
        String item = (String) userBox.getSelectedItem();
        return item != null ? item.split(" - ")[0] : "";
    }

    private void refreshTables() {
        String prev = (String) userBox.getSelectedItem();
        userBox.removeAllItems();
        userModel.setRowCount(0);
        for (int i = 0; i < manager.userCount; i++) {
            User u = manager.users[i];
            userBox.addItem(u.getId() + " - " + u.getName() + " (" + u.getRole() + ")");
            userModel.addRow(new Object[]{u.getId(), u.getName(), u.getRole(), u.getMaxSwaps(), u.getSwapsDone(), u.getPoints()});
        }
        if (prev != null) userBox.setSelectedItem(prev);

        postModel.setRowCount(0);
        for (int i = 0; i < manager.postCount; i++) {
            SkillPost p = manager.posts[i];
            postModel.addRow(new Object[]{p.getPostId(), p.getOwnerName() + " (" + p.getOwnerId() + ")", p.getTeachSkill(), p.getLearnSkill()});
        }

        swapModel.setRowCount(0);
        for (int i = 0; i < manager.swapCount; i++) {
            SwapRecord s = manager.swaps[i];
            swapModel.addRow(new Object[]{s.getSwapId(), s.getRequesterId(), s.getProviderId(), s.getSkillTopic()});
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SkillSwapApp().setVisible(true));
    }
}