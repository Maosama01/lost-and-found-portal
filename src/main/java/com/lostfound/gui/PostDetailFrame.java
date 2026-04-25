package com.lostfound.gui;

import com.lostfound.exceptions.PostNotFoundException;
import com.lostfound.model.Match;
import com.lostfound.model.Post;
import com.lostfound.service.MatchService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Displays the full details of a post and its suggested matches.
 */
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
        setSize(620, 540);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.45);

        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.setFont(new Font("Monospaced", Font.PLAIN, 12));
        info.setText(String.format(
                "Title       : %s%nType        : %s%nCategory    : %s%nColor       : %s%n"
              + "Brand/Model : %s%nLocation    : %s%nDate        : %s%nStatus      : %s%nViews       : %d%n%n"
              + "Description :%n%s",
                post.getTitle(), post.getPostType(), post.getItemCategory(),
                post.getItemColor()    != null ? post.getItemColor()    : "–",
                post.getItemBrand()    != null ? post.getItemBrand()    : "–",
                post.getLocationName() != null ? post.getLocationName() : "–",
                post.getDateOccurred(), post.getPostStatus(), post.getViewCount(),
                post.getDescription()));
        split.setTopComponent(new JScrollPane(info));

        JPanel matchPanel = new JPanel();
        matchPanel.setLayout(new BoxLayout(matchPanel, BoxLayout.Y_AXIS));
        matchPanel.setBorder(BorderFactory.createTitledBorder("Suggested Matches"));

        try {
            List<Match> matches = matchService.getMatchesForPost(post.getPostId());
            if (matches.isEmpty()) {
                matchPanel.add(new JLabel("  No matches found yet. Check back in a few seconds."));
            } else {
                for (Match m : matches) {
                    matchPanel.add(buildMatchCard(m));
                    matchPanel.add(Box.createVerticalStrut(5));
                }
            }
        } catch (PostNotFoundException ex) {
            matchPanel.add(new JLabel("  Error: " + ex.getMessage()));
        }
        split.setBottomComponent(new JScrollPane(matchPanel));
        add(split);
    }

    private JPanel buildMatchCard(Match match) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180)),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        String opposite = post.getPostId() == match.getLostPost().getPostId()
                ? match.getFoundPost().getTitle() : match.getLostPost().getTitle();
        card.add(new JLabel(String.format(
                "<html><b>%.1f%%</b> — <i>%s</i> | Status: <b>%s</b><br><small>%s</small></html>",
                match.getMatchScore(), opposite, match.getMatchStatus(),
                match.getMatchReason() != null ? match.getMatchReason() : "")), BorderLayout.CENTER);

        JButton contactBtn = new JButton("Contact");
        contactBtn.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Messaging enabled after both parties confirm.", "Contact", JOptionPane.INFORMATION_MESSAGE));
        card.add(contactBtn, BorderLayout.EAST);
        return card;
    }
}
