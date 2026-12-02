package ru.nsu.guzenkov.lab4.client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class UIGenerator {
    private static final Color BACKGROUND_COLOR = new Color(45, 45, 45);
    private static final Color FOREGROUND_COLOR = Color.WHITE;

    private static final Font mainFont = new Font("Segoe UI", Font.PLAIN, 14);

    public static JTextField createStyledTextField() {
        JTextField field = new JTextField();
        field.setFont(mainFont);
        field.setForeground(FOREGROUND_COLOR);
        field.setBackground(new Color(80, 80, 80));
        field.setCaretColor(FOREGROUND_COLOR);
        return field;
    }

    public static JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(mainFont);
        field.setForeground(FOREGROUND_COLOR);
        field.setBackground(new Color(80, 80, 80));
        field.setCaretColor(FOREGROUND_COLOR);
        return field;
    }

    public static JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(mainFont);
        button.setForeground(FOREGROUND_COLOR);
        button.setBackground(color);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent evt) {
                button.setBackground(color.brighter());
            }

            public void mouseExited(MouseEvent evt) {
                button.setBackground(color);
            }
        });

        return button;
    }

    public static JLabel createStyledLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(mainFont);
        label.setForeground(FOREGROUND_COLOR);
        return label;
    }

    public static JButton createFileButton(String fileName, long fileSize) {
        String sizeText = formatFileSize(fileSize);
        JButton fileButton = new JButton(String.format("%s,   %s", fileName, sizeText));
        fileButton.setFont(mainFont);
        fileButton.setForeground(FOREGROUND_COLOR);
        fileButton.setBackground(BACKGROUND_COLOR);
        fileButton.setBorderPainted(false);
        return fileButton;
    }

    private static String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        int exp = (int) (Math.log(size) / Math.log(1024));
        String units = "KMGTPE".charAt(exp-1) + "B";
        return String.format("%.1f %s", size / Math.pow(1024, exp), units);
    }
}
