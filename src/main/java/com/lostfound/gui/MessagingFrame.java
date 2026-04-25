package com.lostfound.gui;

import com.lostfound.model.Match;
import com.lostfound.model.Message;
import com.lostfound.model.User;
import com.lostfound.service.NotificationService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

/**
 * Messaging frame for exchanging messages between two matched users.
 * Accessible from the student dashboard after a match is CONFIRMED.
 */
public class MessagingFrame extends JFrame {

    private final Match               match;
    private final User                currentUser;
    private final NotificationService notificationService;

    private JTextArea  conversationArea;
    private JTextField inputField;

    public MessagingFrame(Match match, User currentUser, NotificationService notificationService) {
        this.match               = match;
        this.currentUser         = currentUser;
        this.notificationService = notificationService;
        initializeUI();
    }

    private void initializeUI() {
        String other = currentUser.getUserId() == match.getLostPost().getUser().getUserId()
                ? match.getFoundPost().getUser().getFullName()
                : match.getLostPost().getUser().getFullName();

        setTitle("Messages with " + other);
        setSize(500, 450);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        conversationArea = new JTextArea();
        conversationArea.setEditable(false);
        conversationArea.setLineWrap(true);
        conversationArea.setWrapStyleWord(true);
        conversationArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        loadConversation();

        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputField = new JTextField();
        JButton sendBtn = new JButton("Send");
        sendBtn.addActionListener(this::onSend);
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendBtn,    BorderLayout.EAST);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));

        add(new JScrollPane(conversationArea), BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
    }

    private void loadConversation() {
        conversationArea.setText("");
        List<Message> msgs = notificationService.getConversation(match.getMatchId());
        for (Message m : msgs) {
            String side = m.getSender().getUserId() == currentUser.getUserId() ? "You" : m.getSender().getFullName();
            conversationArea.append("[" + m.getCreatedAt().toLocalTime().withNano(0) + "] "
                    + side + ": " + m.getContent() + "\n");
        }
    }

    private void onSend(ActionEvent e) {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        User receiver = currentUser.getUserId() == match.getLostPost().getUser().getUserId()
                ? match.getFoundPost().getUser()
                : match.getLostPost().getUser();

        Message msg = new Message(0, match, currentUser, receiver, text);
        notificationService.sendMessage(msg);
        inputField.setText("");
        loadConversation();
    }
}
