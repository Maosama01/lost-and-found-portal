package com.lostfound.gui;

import com.lostfound.model.User;
import com.lostfound.service.MatchService;
import com.lostfound.service.NotificationService;
import com.lostfound.service.PostService;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/**
 * Admin dashboard showing system statistics and user management options.
 */
public class AdminDashboard extends JFrame {

    private final User        admin;
    private final PostService postService;
    private final MatchService matchService;

    public AdminDashboard(User admin, PostService postService,
                          MatchService matchService, NotificationService notificationService) {
        this.admin        = admin;
        this.postService  = postService;
        this.matchService = matchService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Admin Dashboard — " + admin.getFullName());
        setSize(700, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("📊 Statistics",       createStatsPanel());
        tabs.addTab("📋 All Posts",        createAllPostsPanel());
        tabs.addTab("⚙️  System",          createSystemPanel());
        add(tabs);
    }

    private JPanel createStatsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel heading = new JLabel("System Statistics", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        panel.add(heading, BorderLayout.NORTH);

        Map<String, Long> postStats = postService.getPostStatistics();
        JTextArea statsArea = new JTextArea();
        statsArea.setEditable(false);
        statsArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        StringBuilder sb = new StringBuilder("=== POST STATISTICS ===\n\n");
        postStats.forEach((k, v) -> sb.append(String.format("  %-12s : %d%n", k.toUpperCase(), v)));

        sb.append("\n=== MATCH STATISTICS ===\n\n");
        Map<String, Long> matchStats = matchService.getMatchStatistics(0); // global (userId=0 → all)
        matchStats.forEach((k, v) -> sb.append(String.format("  %-12s : %d%n", k.toUpperCase(), v)));

        statsArea.setText(sb.toString());
        panel.add(new JScrollPane(statsArea), BorderLayout.CENTER);

        JButton refreshBtn = new JButton("🔄 Refresh");
        refreshBtn.addActionListener(e -> {
            Map<String, Long> fresh = postService.getPostStatistics();
            StringBuilder rs = new StringBuilder("=== POST STATISTICS ===\n\n");
            fresh.forEach((k, v) -> rs.append(String.format("  %-12s : %d%n", k.toUpperCase(), v)));
            statsArea.setText(rs.toString());
        });
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createAllPostsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextArea allPosts = new JTextArea();
        allPosts.setEditable(false);
        allPosts.setFont(new Font("Monospaced", Font.PLAIN, 11));

        StringBuilder sb = new StringBuilder();
        postService.getActivePostsSortedByDate().forEach(p ->
                sb.append(String.format("[%d] [%s] %s | %s | %s%n",
                        p.getPostId(), p.getPostType(), p.getTitle(),
                        p.getItemCategory(), p.getPostStatus())));
        allPosts.setText(sb.length() == 0 ? "No active posts." : sb.toString());

        panel.add(new JScrollPane(allPosts), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSystemPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.add(new JLabel("Admin: " + admin.getFullName()));
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Role: " + admin.getUserType()));
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Reputation: " + admin.getReputation()));
        return panel;
    }
}
