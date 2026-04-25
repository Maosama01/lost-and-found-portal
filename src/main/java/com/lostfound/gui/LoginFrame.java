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
 * Validates credentials via AuthService and opens the appropriate dashboard.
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
        setSize(420, 300);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel main = new JPanel(new GridBagLayout());
        main.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints g = new GridBagConstraints();
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.insets  = new Insets(6, 4, 6, 4);

        JLabel title = new JLabel("🔍  Lost & Found Portal", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        main.add(title, g);

        g.gridwidth = 1;

        g.gridx = 0; g.gridy = 1; g.weightx = 0.3;
        main.add(new JLabel("Username:"), g);
        usernameField = new JTextField(20);
        g.gridx = 1; g.weightx = 0.7;
        main.add(usernameField, g);

        g.gridx = 0; g.gridy = 2; g.weightx = 0.3;
        main.add(new JLabel("Password:"), g);
        passwordField = new JPasswordField(20);
        g.gridx = 1; g.weightx = 0.7;
        main.add(passwordField, g);

        g.gridx = 0; g.gridy = 3; g.weightx = 0.3;
        main.add(new JLabel("Role:"), g);
        roleCombo = new JComboBox<>(new String[]{"Student", "Admin"});
        g.gridx = 1; g.weightx = 0.7;
        main.add(roleCombo, g);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        loginButton    = new JButton("Login");
        registerButton = new JButton("Register");
        loginButton.setPreferredSize(new Dimension(100, 30));
        registerButton.setPreferredSize(new Dimension(100, 30));
        btnPanel.add(loginButton);
        btnPanel.add(registerButton);
        g.gridx = 0; g.gridy = 4; g.gridwidth = 2;
        main.add(btnPanel, g);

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
                SwingUtilities.invokeLater(() ->
                    new AdminDashboard(user, postService, matchService, notificationService).setVisible(true));
            } else {
                SwingUtilities.invokeLater(() ->
                    new StudentDashboard(user, postService, matchService, notificationService).setVisible(true));
            }
            dispose();
        } catch (InvalidLoginException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterFrame() {
        JOptionPane.showMessageDialog(this, "Registration form — implement RegisterFrame here.",
                "Register", JOptionPane.INFORMATION_MESSAGE);
    }
}
