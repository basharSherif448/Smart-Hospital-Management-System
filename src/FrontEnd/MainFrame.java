package FrontEnd;

import backend.handler.BillingManager;
import backend.handler.DepartmentManager;
import backend.handler.DoctorManager;
import backend.handler.PatientManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class MainFrame extends JFrame {
    private static final Color SIDEBAR_BG = new Color(15, 42, 61);
    private static final Color SIDEBAR_BTN = new Color(24, 58, 82);
    private static final Color SIDEBAR_ACTIVE = new Color(41, 108, 168);
    private static final Color CONTENT_BG = new Color(244, 247, 251);

    private final JPanel contentPanel;
    private final JLabel headerTitle;
    private JButton activeButton;

    private final JPanel departmentPanel;
    private final JPanel doctorPanel;
    private final JPanel patientPanel;
    private final JPanel billingPanel;

    public MainFrame(DepartmentManager deptMgr, DoctorManager docMgr,
                     PatientManager patMgr, BillingManager billMgr) {
        setTitle("+Damanhour - Smart Hospital Management System");
        setSize(1150, 720);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        
        departmentPanel = new DepartmentPanel(deptMgr);
        doctorPanel = createPlaceholder("Doctors Panel");
        patientPanel = createPlaceholder("Patients Panel");
        billingPanel = createPlaceholder("Billing Panel");

        // Left Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(210, 0));

        JLabel brandLabel = new JLabel("+Damanhour ", SwingConstants.CENTER);
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        brandLabel.setBorder(BorderFactory.createEmptyBorder(22, 10, 22, 10));
        sidebar.add(brandLabel, BorderLayout.NORTH);

        JPanel navList = new JPanel(new GridLayout(6, 1, 0, 8));
        navList.setBackground(SIDEBAR_BG);
        navList.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JButton deptBtn = createNavButton("Departments", departmentPanel);
        JButton docBtn = createNavButton("Doctors", doctorPanel);
        JButton patBtn = createNavButton("Patients", patientPanel);
        JButton billBtn = createNavButton("Billing", billingPanel);

        navList.add(deptBtn);
        navList.add(docBtn);
        navList.add(patBtn);
        navList.add(billBtn);
        sidebar.add(navList, BorderLayout.CENTER);

        JLabel footerLabel = new JLabel("Hospital System", SwingConstants.CENTER);
        footerLabel.setForeground(new Color(170, 190, 205));
        footerLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footerLabel.setBorder(BorderFactory.createEmptyBorder(12, 10, 18, 10));
        sidebar.add(footerLabel, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);

        // Right Area (Top Header + Content)
        JPanel rightArea = new JPanel(new BorderLayout());
        rightArea.setBackground(CONTENT_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 236)),
                BorderFactory.createEmptyBorder(16, 22, 16, 22)
        ));

        headerTitle = new JLabel("Departments");
        headerTitle.setFont(new Font("SansSerif", Font.BOLD, 20));
        headerTitle.setForeground(new Color(20, 35, 50));
        header.add(headerTitle, BorderLayout.WEST);

        JLabel statusBadge = new JLabel("Online");
        statusBadge.setForeground(new Color(22, 130, 76));
        statusBadge.setFont(new Font("SansSerif", Font.BOLD, 13));
        header.add(statusBadge, BorderLayout.EAST);

        rightArea.add(header, BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(CONTENT_BG);
        rightArea.add(contentPanel, BorderLayout.CENTER);

        add(rightArea, BorderLayout.CENTER);

        // Default view on launch
        setActiveButton(deptBtn);
        switchPanel("Departments", departmentPanel);
    }

    private JButton createNavButton(String text, JPanel targetPanel) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setForeground(Color.WHITE);
        btn.setBackground(SIDEBAR_BTN);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 12));

        btn.addActionListener(e -> {
            setActiveButton(btn);
            switchPanel(text, targetPanel);
        });
        return btn;
    }

    private void setActiveButton(JButton btn) {
        if (activeButton != null) {
            activeButton.setBackground(SIDEBAR_BTN);
        }
        activeButton = btn;
        activeButton.setBackground(SIDEBAR_ACTIVE);
    }

    private void switchPanel(String title, JPanel panel) {
        headerTitle.setText(title);
        contentPanel.removeAll();
        contentPanel.add(panel, BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JPanel createPlaceholder(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CONTENT_BG);
        JLabel label = new JLabel(title + " (Coming Soon)", SwingConstants.CENTER);
        label.setFont(new Font("SansSerif", Font.PLAIN, 16));
        label.setForeground(new Color(100, 115, 130));
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }
}