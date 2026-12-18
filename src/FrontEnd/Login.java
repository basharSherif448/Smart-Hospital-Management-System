package FrontEnd;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.enums.Role;
import backend.patterns.proxy.AuthProxy;
import backend.patterns.proxy.HospitalService;
import backend.util.ValidationHelper;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * CareFlow Login Window.
 * Authenticates strictly through AuthProxy (Proxy #1 between Login and MainFrame),
 * which checks the account directly inside the selected role's manager.
 */
public class Login {
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JComboBox<Role> roleComboBox = new JComboBox<>(Role.values());
    private final JCheckBox showPasswordCheck = new JCheckBox("Show password");

    private final JButton loginButton = UiTheme.tealButton("Sign In");
    private final JButton exitButton = UiTheme.dangerButton("Exit");
    private final JFrame loginFrame = new JFrame();

    private final AuthProxy authProxy;

    public Login() {
        this(new AuthProxy());
    }

    public Login(AuthProxy authProxy) {
        if (authProxy == null) {
            throw new IllegalArgumentException("AuthProxy cannot be null.");
        }
        this.authProxy = authProxy;
        initializeLoginGui();
    }

    public void initializeLoginGui() {
        loginFrame.setTitle("CareFlow — Smart Hospital Management System");
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setMinimumSize(new Dimension(480, 490));
        loginFrame.setResizable(false);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(UiTheme.BG_APP);
        rootPanel.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        JPanel cardPanel = new JPanel(new BorderLayout(0, 18));
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                BorderFactory.createEmptyBorder(26, 30, 22, 30)
        ));

        // Brand Header
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel badge = new JLabel("  + CareFlow  ");
        badge.setFont(new Font("SansSerif", Font.BOLD, 14));
        badge.setForeground(Color.WHITE);
        badge.setOpaque(true);
        badge.setBackground(UiTheme.SIDEBAR_BG);
        badge.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel("Smart Hospital Management System");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Authenticated via Role-Based Auth Proxy");
        subtitleLabel.setFont(UiTheme.FONT_SMALL);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        titlePanel.add(badge);
        titlePanel.add(Box.createVerticalStrut(12));
        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitleLabel);

        // Input Form
        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 4, 7, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setFont(UiTheme.FONT_BOLD);
        usernameLabel.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setFont(UiTheme.FONT_BOLD);
        passwordLabel.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel roleLabel = new JLabel("Account Role");
        roleLabel.setFont(UiTheme.FONT_BOLD);
        roleLabel.setForeground(UiTheme.TEXT_PRIMARY);

        usernameField.setFont(UiTheme.FONT_BODY);
        usernameField.setPreferredSize(new Dimension(220, 34));
        passwordField.setFont(UiTheme.FONT_BODY);
        passwordField.setPreferredSize(new Dimension(220, 34));
        roleComboBox.setFont(UiTheme.FONT_BODY);
        roleComboBox.setPreferredSize(new Dimension(220, 34));

        showPasswordCheck.setOpaque(false);
        showPasswordCheck.setFont(UiTheme.FONT_SMALL);
        showPasswordCheck.setForeground(UiTheme.TEXT_SECONDARY);
        char defaultEcho = passwordField.getEchoChar();
        showPasswordCheck.addActionListener(e ->
                passwordField.setEchoChar(showPasswordCheck.isSelected() ? (char) 0 : defaultEcho));

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.0;
        inputPanel.add(usernameLabel, gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        inputPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        inputPanel.add(passwordLabel, gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        inputPanel.add(passwordField, gbc);

        gbc.gridx = 1; gbc.gridy = 2; gbc.insets = new Insets(0, 4, 6, 4);
        inputPanel.add(showPasswordCheck, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.0; gbc.insets = new Insets(7, 4, 7, 4);
        inputPanel.add(roleLabel, gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        inputPanel.add(roleComboBox, gbc);

        // Buttons + Quick Reference Hint
        JPanel southPanel = new JPanel(new BorderLayout(0, 14));
        southPanel.setOpaque(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttonPanel.setOpaque(false);
        loginButton.setPreferredSize(new Dimension(140, 38));
        exitButton.setPreferredSize(new Dimension(110, 38));
        buttonPanel.add(loginButton);
        buttonPanel.add(exitButton);



        southPanel.add(buttonPanel, BorderLayout.NORTH);

        loginButton.addActionListener(e -> checkLogin());
        passwordField.addActionListener(e -> checkLogin());
        exitButton.addActionListener(e -> System.exit(0));

        cardPanel.add(titlePanel, BorderLayout.NORTH);
        cardPanel.add(inputPanel, BorderLayout.CENTER);
        cardPanel.add(southPanel, BorderLayout.SOUTH);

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
            new ErrorBox(loginFrame, "Missing Credentials", "Please enter both username and password.");
            return;
        }
        if (selectedRole == null) {
            new ErrorBox(loginFrame, "Missing Role", "Please select an account role.");
            return;
        }

        try {
            // Proxy #1 verifies against the selected role's manager and returns Proxy #2
            HospitalService sessionService = authProxy.openSession(username, password, selectedRole);
            loginFrame.dispose();
            MainFrame mainFrame = new MainFrame(sessionService, authProxy);
            mainFrame.setVisible(true);
        } catch (IllegalArgumentException | SecurityException ex) {
            new ErrorBox(loginFrame, "Sign-In Failed", ex.getMessage());
            passwordField.setText("");
            passwordField.requestFocus();
        } catch (RuntimeException ex) {
            new ErrorBox(loginFrame, "System Error", "Unable to start session: " + ex.getMessage());
        }
    }
}
