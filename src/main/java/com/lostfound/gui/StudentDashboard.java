package com.lostfound.gui;

import com.lostfound.exceptions.InvalidMatchException;
import com.lostfound.exceptions.PostNotFoundException;
import com.lostfound.model.Match;
import com.lostfound.model.Post;
import com.lostfound.model.User;
import com.lostfound.service.MatchService;
import com.lostfound.service.NotificationService;
import com.lostfound.service.PostService;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Main dashboard for student users. Contains 4 tabbed panels:
 * My Posts | Browse | My Matches | Messages
 */
public class StudentDashboard extends JFrame {

    private final User                currentUser;
    private final PostService         postService;
    private final MatchService        matchService;
    private final NotificationService notificationService;

    public StudentDashboard(User currentUser, PostService postService,
                            MatchService matchService, NotificationService notificationService) {
        this.currentUser         = currentUser;
        this.postService         = postService;
        this.matchService        = matchService;
        this.notificationService = notificationService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Lost & Found Portal — " + currentUser.getFullName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("📋 My Posts",   createMyPostsPanel());
        tabs.addTab("🔍 Browse",     createBrowsePanel());
        tabs.addTab("🤝 My Matches", createMatchesPanel());
        tabs.addTab("💬 Messages",   createMessagesPanel());

        JLabel statusBar = new JLabel(
                "  Logged in as: " + currentUser.getUsername()
              + "  |  Reputation: " + currentUser.getReputation() + " / 100"
              + "  |  Unread: " + notificationService.getUnreadCount(currentUser.getUserId()),
                SwingConstants.LEFT);
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 11));

        add(tabs,      BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    // ── Tab: My Posts ─────────────────────────────────────────────

    private JPanel createMyPostsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton createBtn = new JButton("+ Create New Post");
        createBtn.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel postsContainer = new JPanel();
        postsContainer.setLayout(new BoxLayout(postsContainer, BoxLayout.Y_AXIS));

        createBtn.addActionListener(e -> {
            CreatePostFrame cpf = new CreatePostFrame(currentUser, postService);
            cpf.setVisible(true);
            // Refresh after the user closes the create-post window
            cpf.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosed(java.awt.event.WindowEvent we) {
                    refreshPostList(postsContainer, postService.getPostsByUser(currentUser.getUserId()));
                }
            });
        });

        refreshPostList(postsContainer, postService.getPostsByUser(currentUser.getUserId()));

        panel.add(createBtn,               BorderLayout.NORTH);
        panel.add(new JScrollPane(postsContainer), BorderLayout.CENTER);
        return panel;
    }

    // ── Tab: Browse ───────────────────────────────────────────────

    private JPanel createBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JTextField  searchField = new JTextField(18);
        JButton     searchBtn   = new JButton("Search");
        JComboBox<String> catCombo = new JComboBox<>(new String[]{
                "All", "Electronics", "Accessory", "Book", "Clothing", "Keys", "Wallet", "Other"});
        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"All", "LOST", "FOUND"});
        searchBar.add(new JLabel("Keyword:"));
        searchBar.add(searchField);
        searchBar.add(new JLabel("Category:"));
        searchBar.add(catCombo);
        searchBar.add(new JLabel("Type:"));
        searchBar.add(typeCombo);
        searchBar.add(searchBtn);

        JPanel resultsContainer = new JPanel();
        resultsContainer.setLayout(new BoxLayout(resultsContainer, BoxLayout.Y_AXIS));

        searchBtn.addActionListener(e -> {
            resultsContainer.removeAll();
            String kw   = searchField.getText().trim();
            String cat  = (String) catCombo.getSelectedItem();
            String type = (String) typeCombo.getSelectedItem();

            List<Post> results = kw.isEmpty()
                    ? postService.getActivePostsSortedByDate()
                    : postService.searchPosts(kw);

            if (!"All".equals(cat))  results = results.stream().filter(p -> p.getItemCategory() != null && p.getItemCategory().equalsIgnoreCase(cat)).collect(Collectors.toList());
            if (!"All".equals(type)) results = results.stream().filter(p -> p.getPostType().name().equals(type)).collect(Collectors.toList());

            refreshPostList(resultsContainer, results);
        });

        // Show all active posts on load
        refreshPostList(resultsContainer, postService.getActivePostsSortedByDate());

        panel.add(searchBar,                     BorderLayout.NORTH);
        panel.add(new JScrollPane(resultsContainer), BorderLayout.CENTER);
        return panel;
    }

    // ── Tab: My Matches ───────────────────────────────────────────

    private JPanel createMatchesPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel matchContainer = new JPanel();
        matchContainer.setLayout(new BoxLayout(matchContainer, BoxLayout.Y_AXIS));

        List<Match> matches = matchService.getMatchesForUser(currentUser.getUserId());
        if (matches.isEmpty()) {
            matchContainer.add(new JLabel("  No matches yet — create a post and let the engine work!"));
        } else {
            for (Match m : matches) {
                matchContainer.add(createMatchCard(m));
                matchContainer.add(Box.createVerticalStrut(6));
            }
        }

        JButton refreshBtn = new JButton("🔄 Refresh Matches");
        refreshBtn.addActionListener(e -> {
            matchContainer.removeAll();
            List<Match> fresh = matchService.getMatchesForUser(currentUser.getUserId());
            if (fresh.isEmpty()) {
                matchContainer.add(new JLabel("  No matches yet."));
            } else {
                for (Match m : fresh) {
                    matchContainer.add(createMatchCard(m));
                    matchContainer.add(Box.createVerticalStrut(6));
                }
            }
            matchContainer.revalidate();
            matchContainer.repaint();
        });

        panel.add(refreshBtn,                     BorderLayout.NORTH);
        panel.add(new JScrollPane(matchContainer), BorderLayout.CENTER);
        return panel;
    }

    // ── Tab: Messages ─────────────────────────────────────────────

    private JPanel createMessagesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(
                "  💬 Select a confirmed match to start messaging. Use MatchesFrame for details.",
                SwingConstants.CENTER), BorderLayout.CENTER);
        return panel;
    }

    // ── Helper: post card ─────────────────────────────────────────

    private void refreshPostList(JPanel container, List<Post> posts) {
        container.removeAll();
        if (posts.isEmpty()) {
            container.add(new JLabel("  No posts found."));
        } else {
            for (Post p : posts) {
                container.add(createPostCard(p));
                container.add(Box.createVerticalStrut(4));
            }
        }
        container.revalidate();
        container.repaint();
    }

    private JPanel createPostCard(Post post) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        String label = String.format("[%s]  %s  |  %s  |  %s  |  Views: %d  |  %s",
                post.getPostType(), post.getTitle(), post.getItemCategory(),
                post.getLocationName() != null ? post.getLocationName() : "–",
                post.getViewCount(), post.getPostStatus());
        card.add(new JLabel(label), BorderLayout.CENTER);

        JButton detailBtn = new JButton("View");
        detailBtn.addActionListener(e -> {
            postService.incrementViews(post.getPostId());
            try {
                new PostDetailFrame(postService.getPostById(post.getPostId()), matchService).setVisible(true);
            } catch (PostNotFoundException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        card.add(detailBtn, BorderLayout.EAST);
        return card;
    }

    // ── Helper: match card ────────────────────────────────────────

    private JPanel createMatchCard(Match match) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        String html = String.format(
                "<html><b>Score: %.1f%%</b>  |  Status: <b>%s</b><br>"
              + "Lost: %s  ↔  Found: %s<br>"
              + "<i>%s</i></html>",
                match.getMatchScore(), match.getMatchStatus(),
                match.getLostPost().getTitle(), match.getFoundPost().getTitle(),
                match.getMatchReason() != null ? match.getMatchReason() : "");
        card.add(new JLabel(html), BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton confirmBtn = new JButton("✓ Confirm");
        JButton rejectBtn  = new JButton("✗ Reject");
        JButton resolveBtn = new JButton("✅ Resolve");

        confirmBtn.addActionListener(e -> {
            try {
                matchService.confirmMatch(match.getMatchId(), currentUser.getUserId());
                JOptionPane.showMessageDialog(this, "Match confirmed!", "Done", JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        rejectBtn.addActionListener(e -> {
            try {
                matchService.rejectMatch(match.getMatchId(), currentUser.getUserId());
                JOptionPane.showMessageDialog(this, "Match rejected.", "Done", JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        resolveBtn.addActionListener(e -> {
            try {
                matchService.resolveMatch(match.getMatchId());
                JOptionPane.showMessageDialog(this, "Item recovered! 🎉", "Resolved", JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btns.add(confirmBtn);
        btns.add(rejectBtn);
        btns.add(resolveBtn);
        card.add(btns, BorderLayout.EAST);
        return card;
    }
}
