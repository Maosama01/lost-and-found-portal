package com.lostfound.gui;

import com.lostfound.model.Match;
import com.lostfound.model.User;
import com.lostfound.model.enums.MatchStatus;
import com.lostfound.service.MatchService;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Dedicated frame listing all matches for a user, grouped by status tabs.
 */
public class MatchesFrame extends JFrame {

    private final User         currentUser;
    private final MatchService matchService;

    public MatchesFrame(User currentUser, MatchService matchService) {
        this.currentUser  = currentUser;
        this.matchService = matchService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("My Matches — " + currentUser.getFullName());
        setSize(700, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        List<Match> all = matchService.getMatchesForUser(currentUser.getUserId());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("💡 Suggested",  buildList(filter(all, MatchStatus.SUGGESTED)));
        tabs.addTab("✅ Confirmed",  buildList(filter(all, MatchStatus.CONFIRMED)));
        tabs.addTab("🎉 Resolved",   buildList(filter(all, MatchStatus.RESOLVED)));
        tabs.addTab("✗ Rejected",    buildList(filter(all, MatchStatus.REJECTED)));
        add(tabs);
    }

    private List<Match> filter(List<Match> all, MatchStatus status) {
        return all.stream().filter(m -> m.getMatchStatus() == status).collect(Collectors.toList());
    }

    private JScrollPane buildList(List<Match> matches) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        if (matches.isEmpty()) {
            panel.add(new JLabel("  No matches in this category."));
        } else {
            for (Match m : matches) {
                JPanel card = new JPanel(new BorderLayout());
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                        BorderFactory.createEmptyBorder(6, 8, 6, 8)));
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                card.add(new JLabel(String.format(
                        "<html><b>%.1f%%</b> — Lost: %s ↔ Found: %s<br><small>%s</small></html>",
                        m.getMatchScore(), m.getLostPost().getTitle(),
                        m.getFoundPost().getTitle(),
                        m.getMatchReason() != null ? m.getMatchReason() : "")),
                        BorderLayout.CENTER);
                panel.add(card);
                panel.add(Box.createVerticalStrut(5));
            }
        }
        return new JScrollPane(panel);
    }
}
