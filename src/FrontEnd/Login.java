package FrontEnd;

import FrontEnd.util.ErrorBox;
import backend.managers.UserManager;
import backend.model.People.Staff.User;
import backend.model.enums.Role;
import backend.util.ValidationHelper;
import java.awt.*;
import javax.swing.*;

public class Login {
    private final JTextField usernameField = new JTextField(25);
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JComboBox<Role> roleComboBox = new JComboBox<>(Role.values());

    private final JButton loginButton = new JButton("Login");
    private final JButton exitButton = new JButton("Exit");
    private final JFrame loginFrame = new JFrame();

    private final UserManager userManager = UserManager.getInstance();

    public Login() {
        initializeLoginGui();
    }

    public void initializeLoginGui() {
        // Configure top-level frame properties
        loginFrame.setTitle("Smart Hospital Management System");
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setMinimumSize(new Dimension(460, 390));
        loginFrame.setResizable(false);

        // Outer background container providing padding around the white card
        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(new Color(240, 245, 250));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        // Central white card holding title, inputs, and buttons
        JPanel cardPanel = new JPanel(new BorderLayout(0, 20));
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 240)),
                BorderFactory.createEmptyBorder(25, 30, 25, 30)
        ));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel titleLabel = new JLabel("Smart Hospital Management System");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(new Color(15, 20, 40));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Please sign in to continue");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(100, 120, 140));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(6));
        titlePanel.add(subtitleLabel);

        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 5, 8, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("SansSerif", Font.BOLD, 13);
        Font fieldFont = new Font("SansSerif", Font.PLAIN, 14);

        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setFont(labelFont);
        usernameLabel.setForeground(new Color(15, 20, 40));

        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setFont(labelFont);
        passwordLabel.setForeground(new Color(15, 20, 40));

        JLabel roleLabel = new JLabel("Account Role:");
        roleLabel.setFont(labelFont);
        roleLabel.setForeground(new Color(15, 20, 40));

        usernameField.setFont(fieldFont);
        usernameField.setPreferredSize(new Dimension(200, 32));
        passwordField.setFont(fieldFont);
        passwordField.setPreferredSize(new Dimension(200, 32));
        roleComboBox.setFont(fieldFont);
        roleComboBox.setPreferredSize(new Dimension(200, 32));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        inputPanel.add(usernameLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputPanel.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        inputPanel.add(passwordLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputPanel.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        inputPanel.add(roleLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputPanel.add(roleComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setOpaque(false);

        Font buttonFont = new Font("SansSerif", Font.BOLD, 13);

        loginButton.setText("Login");
        loginButton.setFont(buttonFont);
        loginButton.setPreferredSize(new Dimension(130, 38));
        loginButton.setBackground(new Color(25, 170, 82));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);

        exitButton.setText("Exit");
        exitButton.setFont(buttonFont);
        exitButton.setPreferredSize(new Dimension(130, 38));
        exitButton.setBackground(new Color(246, 0, 0));
        exitButton.setForeground(Color.WHITE);
        exitButton.setFocusPainted(false);

        buttonPanel.add(loginButton);
        buttonPanel.add(exitButton);

        loginButton.addActionListener(e -> checkLogin());
        passwordField.addActionListener(e -> checkLogin());
        exitButton.addActionListener(e -> loginFrame.dispose());

        cardPanel.add(titlePanel, BorderLayout.NORTH);
        cardPanel.add(inputPanel, BorderLayout.CENTER);
        cardPanel.add(buttonPanel, BorderLayout.SOUTH);

        rootPanel.add(cardPanel, BorderLayout.CENTER);
        loginFrame.setContentPane(rootPanel);
        loginFrame.getRootPane().setDefaultButton(loginButton);

        loginFrame.pack();
        loginFrame.setLocationRelativeTo(null);
        loginFrame.setVisible(true);
    }

    private void checkLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        Role selectedRole = (Role) roleComboBox.getSelectedItem();

        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            new ErrorBox("Please enter both username and password.");
            return;
        }
        if (selectedRole == null) {
            new ErrorBox("Please select an account role.");
            return;
        }

        User loggedInUser = userManager.authenticate(username, password);
        if (loggedInUser == null) {
            new ErrorBox("Invalid username or password.");
            passwordField.setText("");
            passwordField.requestFocus();
            return;
        }

        if (loggedInUser.getRole() != selectedRole) {
            new ErrorBox("Role mismatch: this account is not registered as " + selectedRole + ".");
            passwordField.setText("");
            passwordField.requestFocus();
            return;
        }

        loginFrame.dispose();
        MainFrame mainFrame = new MainFrame();
        mainFrame.setVisible(true);
    }
}