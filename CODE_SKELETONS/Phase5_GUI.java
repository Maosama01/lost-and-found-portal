// ═══════════════════════════════════════════════════════════════════
// LOGINFRAME.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.gui;

import com.lostfound.exceptions.InvalidLoginException;
import com.lostfound.model.User;
import com.lostfound.model.enums.UserType;
import com.lostfound.service.AuthService;
import com.lostfound.service.MatchService;
import com.lostfound.service.NotificationService;
import com.lostfound.service.PostService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Login screen — the application entry point for users.
 */
public class LoginFrame extends JFrame {

    private final AuthService         authService;
    private final PostService         postService;
    private final MatchService        matchService;
    private final NotificationService notificationService;

    private JTextField     usernameField;
    private JPasswordField passwordField;
    private JComboBox<String> roleCombo;
    private JButton        loginButton;
    private JButton        registerButton;

    public LoginFrame(AuthService authService, PostService postService,
                      MatchService matchService, NotificationService notificationService) {
        this.authService         = authService;
        this.postService         = postService;
        this.matchService        = matchService;
        this.notificationService = notificationService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Lost & Found Portal — Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 320);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel main = new JPanel(new GridBagLayout());
        main.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 4, 6, 4);

        // Title
        JLabel title = new JLabel("🔍 Lost & Found Portal", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        main.add(title, gbc);

        gbc.gridwidth = 1;

        // Username
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        main.add(new JLabel("Username:"), gbc);
        usernameField = new JTextField(20);
        gbc.gridx = 1; gbc.weightx = 0.7;
        main.add(usernameField, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.3;
        main.add(new JLabel("Password:"), gbc);
        passwordField = new JPasswordField(20);
        gbc.gridx = 1; gbc.weightx = 0.7;
        main.add(passwordField, gbc);

        // Role
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.3;
        main.add(new JLabel("Role:"), gbc);
        roleCombo = new JComboBox<>(new String[]{"Student", "Admin"});
        gbc.gridx = 1; gbc.weightx = 0.7;
        main.add(roleCombo, gbc);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        loginButton    = new JButton("Login");
        registerButton = new JButton("Register");
        loginButton.setPreferredSize(new Dimension(100, 30));
        registerButton.setPreferredSize(new Dimension(100, 30));
        btnPanel.add(loginButton);
        btnPanel.add(registerButton);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        main.add(btnPanel, gbc);

        loginButton.addActionListener(this::onLoginClicked);
        registerButton.addActionListener(e -> openRegisterFrame());

        add(main);
        setVisible(true);
    }

    private void onLoginClicked(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username and password are required.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            User user = authService.login(username, password);
            JOptionPane.showMessageDialog(this, user.getWelcomeMessage(),
                    "Login Successful", JOptionPane.INFORMATION_MESSAGE);
            if (user.getUserType() == UserType.ADMIN) {
                new AdminDashboard(user, postService, matchService, notificationService)
                        .setVisible(true);
            } else {
                new StudentDashboard(user, postService, matchService, notificationService)
                        .setVisible(true);
            }
            dispose();
        } catch (InvalidLoginException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterFrame() {
        // TODO: implement RegisterFrame and launch it
        JOptionPane.showMessageDialog(this, "Registration coming soon!",
                "Register", JOptionPane.INFORMATION_MESSAGE);
    }
}

// ═══════════════════════════════════════════════════════════════════
// STUDENTDASHBOARD.java
// ═══════════════════════════════════════════════════════════════════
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

/**
 * Main dashboard for student users. Contains 4 tabs.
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
        tabs.addTab("📋 My Posts",    createMyPostsPanel());
        tabs.addTab("🔍 Browse",      createBrowsePanel());
        tabs.addTab("🤝 My Matches",  createMatchesPanel());
        tabs.addTab("💬 Messages",    createMessagesPanel());

        // Status bar showing reputation
        JLabel statusBar = new JLabel(
                "  Logged in as: " + currentUser.getUsername()
                + "  |  Reputation: " + currentUser.getReputation() + "/100",
                SwingConstants.LEFT);
        statusBar.setBorder(BorderFactory.createEtchedBorder());

        add(tabs, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private JPanel createMyPostsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton createBtn = new JButton("+ Create New Post");
        createBtn.addActionListener(e ->
                new CreatePostFrame(currentUser, postService).setVisible(true));
        panel.add(createBtn, BorderLayout.NORTH);

        JPanel postsGrid = new JPanel();
        postsGrid.setLayout(new BoxLayout(postsGrid, BoxLayout.Y_AXIS));
        refreshMyPosts(postsGrid);

        panel.add(new JScrollPane(postsGrid), BorderLayout.CENTER);
        return panel;
    }

    private void refreshMyPosts(JPanel postsGrid) {
        postsGrid.removeAll();
        List<Post> myPosts = postService.getPostsByUser(currentUser.getUserId());
        for (Post post : myPosts) {
            postsGrid.add(createPostCard(post));
            postsGrid.add(Box.createVerticalStrut(4));
        }
        if (myPosts.isEmpty()) postsGrid.add(new JLabel("  No posts yet. Create one!"));
        postsGrid.revalidate();
        postsGrid.repaint();
    }

    private JPanel createBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField searchField = new JTextField(20);
        JButton searchBtn = new JButton("Search");
        JComboBox<String> catCombo = new JComboBox<>(new String[]{
                "All", "Electronics", "Accessory", "Book", "Clothing", "Keys", "Other"});
        searchBar.add(new JLabel("Search:"));
        searchBar.add(searchField);
        searchBar.add(new JLabel("  Category:"));
        searchBar.add(catCombo);
        searchBar.add(searchBtn);
        panel.add(searchBar, BorderLayout.NORTH);

        JPanel results = new JPanel();
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));

        searchBtn.addActionListener(e -> {
            results.removeAll();
            String kw  = searchField.getText().trim();
            String cat = (String) catCombo.getSelectedItem();
            List<Post> found = kw.isEmpty()
                    ? postService.getActivePostsSortedByDate()
                    : postService.searchPosts(kw);
            if (!"All".equals(cat)) {
                found = found.stream().filter(p -> p.getItemCategory().equalsIgnoreCase(cat))
                        .collect(java.util.stream.Collectors.toList());
            }
            for (Post p : found) {
                results.add(createPostCard(p));
                results.add(Box.createVerticalStrut(4));
            }
            if (found.isEmpty()) results.add(new JLabel("  No results found."));
            results.revalidate();
            results.repaint();
        });

        panel.add(new JScrollPane(results), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMatchesPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel matchList = new JPanel();
        matchList.setLayout(new BoxLayout(matchList, BoxLayout.Y_AXIS));

        List<Match> matches = matchService.getMatchesForUser(currentUser.getUserId());
        for (Match m : matches) {
            matchList.add(createMatchCard(m));
            matchList.add(Box.createVerticalStrut(6));
        }
        if (matches.isEmpty()) matchList.add(new JLabel("  No matches yet."));

        panel.add(new JScrollPane(matchList), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMessagesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("  💬 Messaging — select a confirmed match to start chatting.",
                SwingConstants.CENTER), BorderLayout.CENTER);
        return panel;
    }

    /** Creates a compact card UI for a Post. */
    private JPanel createPostCard(Post post) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        String info = "[" + post.getPostType() + "] " + post.getTitle()
                + "  |  " + post.getItemCategory()
                + "  |  " + post.getLocationName()
                + "  |  Views: " + post.getViewCount()
                + "  |  Status: " + post.getPostStatus();
        card.add(new JLabel(info), BorderLayout.CENTER);

        JButton detailBtn = new JButton("Details");
        detailBtn.addActionListener(e -> {
            postService.incrementViews(post.getPostId());
            try {
                new PostDetailFrame(postService.getPostById(post.getPostId()), matchService)
                        .setVisible(true);
            } catch (PostNotFoundException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        card.add(detailBtn, BorderLayout.EAST);
        return card;
    }

    /** Creates a card UI for a Match with Confirm/Reject/Resolve buttons. */
    private JPanel createMatchCard(Match match) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(100, 149, 237)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        String info = String.format("Score: %.1f%%  |  %s → %s  |  Status: %s",
                match.getMatchScore(),
                match.getLostPost().getTitle(),
                match.getFoundPost().getTitle(),
                match.getMatchStatus());
        JLabel label = new JLabel("<html>" + info
                + "<br><i>" + match.getMatchReason() + "</i></html>");
        card.add(label, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton confirmBtn = new JButton("✓ Confirm");
        JButton rejectBtn  = new JButton("✗ Reject");
        JButton resolveBtn = new JButton("✅ Resolve");

        confirmBtn.addActionListener(e -> {
            try {
                matchService.confirmMatch(match.getMatchId(), currentUser.getUserId());
                JOptionPane.showMessageDialog(this, "Match confirmed!", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        rejectBtn.addActionListener(e -> {
            try {
                matchService.rejectMatch(match.getMatchId(), currentUser.getUserId());
                JOptionPane.showMessageDialog(this, "Match rejected.", "Rejected",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        resolveBtn.addActionListener(e -> {
            try {
                matchService.resolveMatch(match.getMatchId());
                JOptionPane.showMessageDialog(this, "Match resolved! Item recovered. 🎉", "Resolved",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (InvalidMatchException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        btnPanel.add(confirmBtn);
        btnPanel.add(rejectBtn);
        btnPanel.add(resolveBtn);
        card.add(btnPanel, BorderLayout.EAST);
        return card;
    }
}

// ═══════════════════════════════════════════════════════════════════
// CREATEPOSTFRAME.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.gui;

import com.lostfound.exceptions.DuplicatePostException;
import com.lostfound.model.FoundPost;
import com.lostfound.model.LostPost;
import com.lostfound.model.Post;
import com.lostfound.model.User;
import com.lostfound.service.PostService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;

/**
 * Frame for creating a new LOST or FOUND post.
 */
public class CreatePostFrame extends JFrame {

    private final User        currentUser;
    private final PostService postService;

    private JTextField     titleField, locationField, colorField, brandField;
    private JTextArea      descArea;
    private JComboBox<String> typeCombo, categoryCombo;

    public CreatePostFrame(User currentUser, PostService postService) {
        this.currentUser = currentUser;
        this.postService = postService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Create New Post");
        setSize(480, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        titleField    = addLabeledField(panel, "Title *:");
        typeCombo     = addLabeledCombo(panel, "Type *:", new String[]{"LOST", "FOUND"});
        categoryCombo = addLabeledCombo(panel, "Category *:", new String[]{
                "Electronics", "Accessory", "Book", "Clothing", "Keys", "Wallet", "Other"});

        panel.add(new JLabel("Description *:"));
        descArea = new JTextArea(4, 30);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        panel.add(new JScrollPane(descArea));
        panel.add(Box.createVerticalStrut(6));

        locationField = addLabeledField(panel, "Location:");
        colorField    = addLabeledField(panel, "Color:");
        brandField    = addLabeledField(panel, "Brand/Model:");

        JButton submitBtn = new JButton("Submit Post");
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitBtn.addActionListener(this::onSubmitPost);
        panel.add(Box.createVerticalStrut(10));
        panel.add(submitBtn);

        add(new JScrollPane(panel));
    }

    private JTextField addLabeledField(JPanel panel, String label) {
        panel.add(new JLabel(label));
        JTextField field = new JTextField(30);
        panel.add(field);
        panel.add(Box.createVerticalStrut(6));
        return field;
    }

    private JComboBox<String> addLabeledCombo(JPanel panel, String label, String[] options) {
        panel.add(new JLabel(label));
        JComboBox<String> combo = new JComboBox<>(options);
        panel.add(combo);
        panel.add(Box.createVerticalStrut(6));
        return combo;
    }

    private void onSubmitPost(ActionEvent e) {
        String title    = titleField.getText().trim();
        String desc     = descArea.getText().trim();
        String location = locationField.getText().trim();
        String color    = colorField.getText().trim();
        String brand    = brandField.getText().trim();
        String type     = (String) typeCombo.getSelectedItem();
        String category = (String) categoryCombo.getSelectedItem();

        if (title.length() < 5) {
            JOptionPane.showMessageDialog(this, "Title must be at least 5 characters.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (desc.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Description is required.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Post post;
        if ("LOST".equals(type)) {
            post = new LostPost(0, title, desc, currentUser, category, location, LocalDate.now());
        } else {
            post = new FoundPost(0, title, desc, currentUser, category, location, LocalDate.now());
        }
        post.setItemColor(color.isEmpty() ? null : color);
        post.setItemBrand(brand.isEmpty() ? null : brand);

        try {
            postService.createPost(post);
            JOptionPane.showMessageDialog(this,
                    "Post created! The matching engine will find potential matches shortly.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (DuplicatePostException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Duplicate Post", JOptionPane.WARNING_MESSAGE);
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// POSTDETAILFRAME.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.gui;

import com.lostfound.model.Match;
import com.lostfound.model.Post;
import com.lostfound.service.MatchService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Shows full details of a post along with its suggested matches. */
public class PostDetailFrame extends JFrame {

    private final Post         post;
    private final MatchService matchService;

    public PostDetailFrame(Post post, MatchService matchService) {
        this.post         = post;
        this.matchService = matchService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Post Details — " + post.getTitle());
        setSize(600, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // Post info
        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.setText(
                "Title:       " + post.getTitle()        + "\n"
              + "Type:        " + post.getPostType()      + "\n"
              + "Category:    " + post.getItemCategory()  + "\n"
              + "Color:       " + post.getItemColor()     + "\n"
              + "Brand:       " + post.getItemBrand()     + "\n"
              + "Location:    " + post.getLocationName()  + "\n"
              + "Date:        " + post.getDateOccurred()  + "\n"
              + "Status:      " + post.getPostStatus()    + "\n"
              + "Views:       " + post.getViewCount()     + "\n\n"
              + "Description:\n" + post.getDescription()
        );
        main.add(new JScrollPane(info), BorderLayout.CENTER);

        // Matches section
        JPanel matchPanel = new JPanel();
        matchPanel.setLayout(new BoxLayout(matchPanel, BoxLayout.Y_AXIS));
        matchPanel.setBorder(BorderFactory.createTitledBorder("🤝 Suggested Matches"));

        try {
            List<Match> matches = matchService.getMatchesForPost(post.getPostId());
            if (matches.isEmpty()) {
                matchPanel.add(new JLabel("  No matches found yet. Check back in a few seconds."));
            } else {
                for (Match m : matches) {
                    matchPanel.add(createMatchCard(m));
                    matchPanel.add(Box.createVerticalStrut(4));
                }
            }
        } catch (Exception ex) {
            matchPanel.add(new JLabel("  Error loading matches: " + ex.getMessage()));
        }

        main.add(new JScrollPane(matchPanel), BorderLayout.SOUTH);
        add(main);
    }

    private JPanel createMatchCard(Match match) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(BorderFactory.createLineBorder(new Color(100, 149, 237)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        String oppositeTitle = post.getPostId() == match.getLostPost().getPostId()
                ? match.getFoundPost().getTitle()
                : match.getLostPost().getTitle();

        card.add(new JLabel(String.format(
                "<html><b>Match with:</b> %s<br>"
              + "<b>Score:</b> %.1f%%  |  <b>Status:</b> %s<br>"
              + "<i>%s</i></html>",
                oppositeTitle, match.getMatchScore(),
                match.getMatchStatus(), match.getMatchReason()
        )), BorderLayout.CENTER);

        JButton contactBtn = new JButton("Contact User");
        contactBtn.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Messaging available after both parties confirm the match.",
                "Contact", JOptionPane.INFORMATION_MESSAGE));
        card.add(contactBtn, BorderLayout.EAST);
        return card;
    }
}

// ═══════════════════════════════════════════════════════════════════
// ADMINDASHBOARD.java  (stub)
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.gui;

import com.lostfound.model.User;
import com.lostfound.service.MatchService;
import com.lostfound.service.NotificationService;
import com.lostfound.service.PostService;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/** Admin dashboard showing statistics and user management. */
public class AdminDashboard extends JFrame {

    private final User        admin;
    private final PostService postService;

    public AdminDashboard(User admin, PostService postService,
                          MatchService matchService, NotificationService notificationService) {
        this.admin       = admin;
        this.postService = postService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Admin Dashboard — " + admin.getFullName());
        setSize(700, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel heading = new JLabel("🛡️  Admin Control Panel", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        panel.add(heading, BorderLayout.NORTH);

        // Statistics
        Map<String, Long> stats = postService.getPostStatistics();
        JTextArea statsArea = new JTextArea();
        statsArea.setEditable(false);
        StringBuilder sb = new StringBuilder("=== Post Statistics ===\n\n");
        stats.forEach((k, v) -> sb.append(String.format("%-12s : %d%n", k.toUpperCase(), v)));
        statsArea.setText(sb.toString());
        panel.add(new JScrollPane(statsArea), BorderLayout.CENTER);

        add(panel);
    }
}
