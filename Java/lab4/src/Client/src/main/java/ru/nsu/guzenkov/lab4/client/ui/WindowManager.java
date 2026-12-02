package ru.nsu.guzenkov.lab4.client.ui;

import ru.nsu.guzenkov.lab4.client.chatclient.Client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static ru.nsu.guzenkov.lab4.client.ui.UIGenerator.*;

public class WindowManager implements ClientListener {
    private final Client client;
    private final JFrame frame;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainPanel = new JPanel(cardLayout);

    private JPanel chatArea;
    private DefaultListModel<String> userListModel;
    private JTextField hostField, loginField, messageField, portField;
    private JPasswordField passwordField;

    private static final Color BACKGROUND_COLOR = new Color(45, 45, 45);
    private static final Color FOREGROUND_COLOR = Color.WHITE;
    private static final Color ACCENT_COLOR = new Color(0, 150, 136);

    private final Font mainFont = new Font("Segoe UI", Font.PLAIN, 14);
    private final Font titleFont = new Font("Segoe UI", Font.BOLD, 16);

    public WindowManager(Client client) {
        this.client = client;
        this.client.setListener(this);
        frame = new JFrame("Chat Client");
        initializeAuthPanel();
        initializeChatPanel();
        setupFrame();
    }

    private void setupFrame() {
        frame.add(mainPanel);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                client.disconnect();
                System.exit(0);
            }
        });
        showAuth();
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND_COLOR);
        frame.setVisible(true);
    }

    private void showAuth() {
        cardLayout.show(mainPanel, "auth");
        frame.setSize(250, 300);
        loginField.requestFocusInWindow();
    }

    private void showChat() {
        cardLayout.show(mainPanel, "chat");
        frame.setSize(800, 600);
        chatArea.removeAll();
        messageField.requestFocusInWindow();
    }

    private void initializeAuthPanel() {
        JPanel authPanel = new JPanel(new GridBagLayout());
        authPanel.setBackground(BACKGROUND_COLOR);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel("Chat Login");
        titleLabel.setFont(titleFont);
        titleLabel.setForeground(ACCENT_COLOR);
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        authPanel.add(titleLabel, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        authPanel.add(createStyledLabel("Host:"), gbc);
        gbc.gridy = 2;
        authPanel.add(createStyledLabel("Port"), gbc);
        gbc.gridy = 3;
        authPanel.add(createStyledLabel("Login:"), gbc);
        gbc.gridy = 4;
        authPanel.add(createStyledLabel("Password:"), gbc);


        gbc.gridy = 1;
        gbc.gridx = 1;
        gbc.weightx = 1;
        hostField = createStyledTextField();
        hostField.setText("localhost");
        authPanel.add(hostField, gbc);

        gbc.gridy = 2;
        portField = createStyledTextField();
        portField.setText("1234");
        authPanel.add(portField, gbc);

        gbc.gridy = 3;
        loginField = createStyledTextField();
        authPanel.add(loginField, gbc);

        gbc.gridy = 4;
        passwordField = createStyledPasswordField();
        authPanel.add(passwordField, gbc);

        gbc.gridy = 5;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        JButton connectButton = createStyledButton("Connect", ACCENT_COLOR);
        connectButton.addActionListener(e -> attemptConnection());
        authPanel.add(connectButton, gbc);

        mainPanel.add(authPanel, "auth");

    }

    private void initializeChatPanel() {
        JPanel chatPanel = new JPanel(new BorderLayout(10, 10));
        chatPanel.setBackground(BACKGROUND_COLOR);

        chatArea = new JPanel();
        chatArea.setLayout(new BoxLayout(chatArea, BoxLayout.Y_AXIS));
        chatArea.setBackground(BACKGROUND_COLOR);
        chatArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(null);
        chatScroll.getVerticalScrollBar().setUI(new ScrollBar());
        chatScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        userListModel = new DefaultListModel<>();
        JList<String> userList = new JList<>(userListModel);
        userList.setBackground(new Color(60, 60, 60));
        userList.setForeground(FOREGROUND_COLOR);
        userList.setFont(mainFont);
        userList.setSelectionBackground(ACCENT_COLOR);

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setPreferredSize(new Dimension(150, 0));
        userScroll.setBorder(BorderFactory.createTitledBorder("Online Users"));

        JPanel inputPanel = new JPanel(new BorderLayout(10, 10));
        inputPanel.setBackground(BACKGROUND_COLOR);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        messageField = createStyledTextField();
        messageField.addActionListener(e -> sendMessage());
        JButton sendButton = createStyledButton("Send", ACCENT_COLOR);
        sendButton.addActionListener(e -> sendMessage());
        JButton fileButton = createStyledButton("File", ACCENT_COLOR);
        fileButton.addActionListener(e -> sendFile());

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        inputPanel.add(fileButton, BorderLayout.WEST);

        chatPanel.add(chatScroll, BorderLayout.CENTER);
        chatPanel.add(userScroll, BorderLayout.EAST);
        chatPanel.add(inputPanel, BorderLayout.SOUTH);

        mainPanel.add(chatPanel, "chat");
    }

    private void attemptConnection() {
        String host = hostField.getText();
        String port = portField.getText();
        String login = loginField.getText();
        String password = new String(passwordField.getPassword());

        if (host.isEmpty()) {
            onError("Host name expected");
            return;
        }
        if (port.isEmpty()) {
            onError("Port expected");
            return;
        }
        if (login.isEmpty()) {
            onError("Login expected");
            return;
        }
        if (password.isEmpty()) {
            onError("Password expected");
            return;
        }

        client.connect(host, Integer.parseInt(port));
        client.login(login, password);
    }

    private void sendMessage() {
        String message = messageField.getText();
        if(!message.isEmpty()) {
            client.sendMessage(message);
            messageField.setText("");
        }
    }

    private void sendFile() {
        JFileChooser fileChooser = new JFileChooser();
        if(fileChooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            client.sendFile(file);
        }
    }

    @Override
    public void onMessageReceived(String nick, String message) {
        SwingUtilities.invokeLater(() ->
            showMessage(String.format("[%s]: %s", nick, message))
        );
    }

    @Override
    public void onUsersUpdated(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            users.forEach(userListModel::addElement);
        });
    }

    @Override
    public void onFileReceived(String userName, String fileName, String fileId, long fileSize) {
        SwingUtilities.invokeLater(() -> {
            JButton fileButton = createFileButton(fileName, fileSize);
            fileButton.addActionListener(e -> downloadFile(fileId));
            showMessage(String.format("[%s sent the file]:", userName));
            chatArea.add(fileButton);
            chatArea.revalidate();
        });
    }

    private void downloadFile(String fileId) {
        JFileChooser dir = new JFileChooser();
        dir.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (dir.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            Path path = dir.getSelectedFile().toPath();
            client.downloadFile(fileId, path);
        }
    }

    @Override
    public void onError(String errorMessage) {
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(frame, errorMessage)
        );
    }

    @Override
    public void onConnectionStatusChanged(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            if(connected) showChat();
            else showAuth();
        });
    }

    @Override
    public void onUserLogin(String nickname) {
        SwingUtilities.invokeLater(() -> {
            showMessage(String.format("[User %s logged in]\n", nickname));
            client.getUsers();
        });
    }

    @Override
    public void onUserLogout(String nickname) {
        SwingUtilities.invokeLater(() -> {
            showMessage(String.format("[User %s logged out]\n", nickname));
            client.getUsers();
        });
    }

    private void showMessage(String message) {
        JLabel msgLabel = new JLabel(message);
        msgLabel.setForeground(FOREGROUND_COLOR);
        msgLabel.setFont(mainFont);
        chatArea.add(msgLabel);
        chatArea.revalidate();
    }
}
