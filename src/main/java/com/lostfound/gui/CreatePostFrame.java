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
 * Validates all required fields before calling PostService.
 */
public class CreatePostFrame extends JFrame {

    private final User        currentUser;
    private final PostService postService;

    private JTextField         titleField;
    private JTextField         locationField;
    private JTextField         colorField;
    private JTextField         brandField;
    private JTextArea          descArea;
    private JComboBox<String>  typeCombo;
    private JComboBox<String>  categoryCombo;

    public CreatePostFrame(User currentUser, PostService postService) {
        this.currentUser = currentUser;
        this.postService = postService;
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Create New Post");
        setSize(480, 540);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        // Title
        panel.add(boldLabel("Title *"));
        titleField = new JTextField(30);
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(titleField);
        panel.add(gap());

        // Type
        panel.add(boldLabel("Type *"));
        typeCombo = new JComboBox<>(new String[]{"LOST", "FOUND"});
        typeCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(typeCombo);
        panel.add(gap());

        // Category
        panel.add(boldLabel("Category *"));
        categoryCombo = new JComboBox<>(new String[]{
                "Electronics", "Accessory", "Book", "Clothing", "Keys", "Wallet", "ID Card", "Other"});
        categoryCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(categoryCombo);
        panel.add(gap());

        // Description
        panel.add(boldLabel("Description * (used for keyword extraction)"));
        descArea = new JTextArea(4, 30);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        panel.add(descScroll);
        panel.add(gap());

        // Location
        panel.add(boldLabel("Location"));
        locationField = new JTextField(30);
        locationField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(locationField);
        panel.add(gap());

        // Color
        panel.add(boldLabel("Color"));
        colorField = new JTextField(30);
        colorField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(colorField);
        panel.add(gap());

        // Brand / Model
        panel.add(boldLabel("Brand / Model"));
        brandField = new JTextField(30);
        brandField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panel.add(brandField);
        panel.add(Box.createVerticalStrut(14));

        // Submit
        JButton submitBtn = new JButton("Submit Post");
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        submitBtn.addActionListener(this::onSubmit);
        panel.add(submitBtn);

        add(new JScrollPane(panel));
    }

    private void onSubmit(ActionEvent e) {
        String title    = titleField.getText().trim();
        String desc     = descArea.getText().trim();
        String location = locationField.getText().trim();
        String color    = colorField.getText().trim();
        String brand    = brandField.getText().trim();
        String type     = (String) typeCombo.getSelectedItem();
        String category = (String) categoryCombo.getSelectedItem();

        if (title.length() < 5) {
            JOptionPane.showMessageDialog(this, "Title must be at least 5 characters.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (desc.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Description is required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Post post;
        if ("LOST".equals(type)) {
            post = new LostPost(0, title, desc, currentUser, category,
                    location.isEmpty() ? null : location, LocalDate.now());
        } else {
            post = new FoundPost(0, title, desc, currentUser, category,
                    location.isEmpty() ? null : location, LocalDate.now());
        }
        if (!color.isEmpty()) post.setItemColor(color);
        if (!brand.isEmpty()) post.setItemBrand(brand);

        try {
            postService.createPost(post);
            JOptionPane.showMessageDialog(this,
                    "Post created! The matching engine will process it within ~2 seconds.",
                    "Success ✅", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (DuplicatePostException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Duplicate Post", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JLabel boldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        return lbl;
    }

    private Component gap() { return Box.createVerticalStrut(6); }
}
