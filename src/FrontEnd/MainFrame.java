package FrontEnd;

import FrontEnd.panels.AdminStaffPanel;
import FrontEnd.panels.AppointmentsPanel;
import FrontEnd.panels.BillingPanel;
import FrontEnd.panels.ConsultationsPanel;
import FrontEnd.panels.DashboardPanel;
import FrontEnd.panels.DepartmentPanel;
import FrontEnd.panels.DoctorsPanel;
import FrontEnd.panels.PatientsPanel;
import FrontEnd.panels.PharmacyPanel;
import FrontEnd.panels.QueuePanel;
import FrontEnd.panels.RefreshablePanel;
import FrontEnd.panels.ReportsPanel;
import FrontEnd.util.UiTheme;
import backend.model.People.Staff.User;
import backend.patterns.proxy.AuthProxy;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Main application window for CareFlow Smart Hospital Management System.
 * Communicates with the backend strictly through HospitalService (HospitalServiceProxy),
 * ensuring RBAC enforcement and activity logging for every action.
 */
public class MainFrame extends JFrame {
    private final HospitalService service;
    private final AuthProxy authProxy;

    private final JPanel contentPanel;
    private final JLabel headerTitle;
    private final JLabel headerSubtitle;
    private JButton activeButton;
    private final Map<String, JPanel> panels = new LinkedHashMap<>();

    public MainFrame(HospitalService service, AuthProxy authProxy) {
        if (service == null) {
            throw new IllegalArgumentException("HospitalService proxy cannot be null.");
        }
        this.service = service;
        this.authProxy = authProxy;
        User currentUser = service.getCurrentUser();

        setTitle("CareFlow — Smart Hospital Management System (" + currentUser.getRole() + ")");
        setSize(1280, 780);
        setMinimumSize(new Dimension(1024, 650));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Left Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(228, 0));

        // Brand block
        JPanel brandPanel = new JPanel();
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBackground(UiTheme.SIDEBAR_BG);
        brandPanel.setBorder(BorderFactory.createEmptyBorder(20, 18, 16, 18));

        JLabel brandLabel = new JLabel("+  CareFlow");
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel brandSub = new JLabel("HOSPITAL SYSTEM");
        brandSub.setForeground(UiTheme.SIDEBAR_MUTED);
        brandSub.setFont(new Font("SansSerif", Font.PLAIN, 10));
        brandSub.setBorder(BorderFactory.createEmptyBorder(2, 22, 0, 0));
        brandPanel.add(brandLabel);
        brandPanel.add(brandSub);
        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Navigation buttons (filtered by role via HospitalServiceProxy.canAccessModule)
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(UiTheme.SIDEBAR_BG);
        navList.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JButton firstBtn = null;
        String firstKey = null;

        firstBtn = addNavIfAllowed(navList, "DASHBOARD", "Overview", () -> new DashboardPanel(service), firstBtn);
        if (firstKey == null && firstBtn != null) firstKey = "Overview";

        firstBtn = addNavIfAllowed(navList, "PATIENTS", "Patients", () -> new PatientsPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "DEPARTMENTS", "Departments", () -> new DepartmentPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "DOCTORS", "Doctors", () -> new DoctorsPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "APPOINTMENTS", "Appointments", () -> new AppointmentsPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "QUEUE", "Patient Queue", () -> new QueuePanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "CONSULTATIONS", "Consultations", () -> new ConsultationsPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "PHARMACY", "Pharmacy", () -> new PharmacyPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "BILLING", "Billing", () -> new BillingPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "REPORTS", "Reports", () -> new ReportsPanel(service), firstBtn);
        firstBtn = addNavIfAllowed(navList, "ADMIN_STAFF", "Administration", () -> new AdminStaffPanel(service), firstBtn);

        sidebar.add(navList, BorderLayout.CENTER);

        // Bottom User Card + Logout
        JPanel userFooter = new JPanel(new BorderLayout(0, 8));
        userFooter.setBackground(new Color(12, 34, 50));
        userFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(34, 66, 89)),
                BorderFactory.createEmptyBorder(12, 14, 14, 14)
        ));

        JPanel userInfo = new JPanel();
        userInfo.setLayout(new BoxLayout(userInfo, BoxLayout.Y_AXIS));
        userInfo.setOpaque(false);
        JLabel nameLbl = new JLabel(currentUser.getName());
        nameLbl.setForeground(Color.WHITE);
        nameLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel roleLbl = new JLabel(currentUser.getRole().name() + "  •  " + currentUser.getId());
        roleLbl.setForeground(UiTheme.SIDEBAR_MUTED);
        roleLbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        userInfo.add(nameLbl);
        userInfo.add(Box.createVerticalStrut(2));
        userInfo.add(roleLbl);

        JButton logoutBtn = UiTheme.createButton("Sign Out", new Color(185, 28, 28), Color.WHITE);
        logoutBtn.setPreferredSize(new Dimension(0, 30));
        logoutBtn.addActionListener(e -> performLogout());

        userFooter.add(userInfo, BorderLayout.CENTER);
        userFooter.add(logoutBtn, BorderLayout.SOUTH);
        sidebar.add(userFooter, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);

        // Right Area (Header + Content)
        JPanel rightArea = new JPanel(new BorderLayout());
        rightArea.setBackground(UiTheme.BG_APP);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 22, 14, 22)
        ));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        headerTitle = new JLabel("Overview");
        headerTitle.setFont(UiTheme.FONT_TITLE);
        headerTitle.setForeground(UiTheme.TEXT_PRIMARY);
        headerTitle.setPreferredSize(new Dimension(380, 28));
        headerSubtitle = new JLabel("Hospital operations  •  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
        headerSubtitle.setFont(UiTheme.FONT_SMALL);
        headerSubtitle.setForeground(UiTheme.TEXT_SECONDARY);
        titleStack.add(headerTitle);
        titleStack.add(headerSubtitle);
        header.add(titleStack, BorderLayout.WEST);

        JPanel rightBadges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightBadges.setOpaque(false);
        JLabel rolePill = new JLabel("  " + currentUser.getRole().name() + "  ");
        rolePill.setFont(new Font("SansSerif", Font.BOLD, 11));
        rolePill.setForeground(UiTheme.PRIMARY);
        rolePill.setOpaque(true);
        rolePill.setBackground(UiTheme.INFO_BG);
        rolePill.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JLabel statusBadge = new JLabel("  ● Online  ");
        statusBadge.setForeground(new Color(21, 128, 61));
        statusBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusBadge.setOpaque(true);
        statusBadge.setBackground(UiTheme.SUCCESS_BG);
        statusBadge.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        rightBadges.add(rolePill);
        rightBadges.add(statusBadge);
        header.add(rightBadges, BorderLayout.EAST);

        rightArea.add(header, BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(UiTheme.BG_APP);
        rightArea.add(contentPanel, BorderLayout.CENTER);
        add(rightArea, BorderLayout.CENTER);

        // Open default panel
        if (firstBtn != null && firstKey != null) {
            setActiveButton(firstBtn);
            switchPanel(firstKey, panels.get(firstKey));
        }
    }

    private JButton addNavIfAllowed(JPanel navList, String moduleKey, String label, Supplier<JPanel> panelFactory, JButton firstBtn) {
        if (!service.canAccessModule(moduleKey)) {
            return firstBtn;
        }
        JPanel panel = panelFactory.get();
        panels.put(label, panel);
        JButton btn = createNavButton(label, panel);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
        return firstBtn == null ? btn : firstBtn;
    }

    private JButton createNavButton(String text, JPanel targetPanel) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(UiTheme.SIDEBAR_BG);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(204, 38));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 12));

        btn.addActionListener(e -> {
            setActiveButton(btn);
            switchPanel(text, targetPanel);
        });
        return btn;
    }

    private void setActiveButton(JButton btn) {
        if (activeButton != null) {
            activeButton.setBackground(UiTheme.SIDEBAR_BG);
        }
        activeButton = btn;
        activeButton.setBackground(UiTheme.SIDEBAR_ACTIVE);
    }

    private void switchPanel(String title, JPanel panel) {
        headerTitle.setText(title);
        if (headerTitle.getParent() != null) {
            headerTitle.getParent().revalidate();
            headerTitle.getParent().repaint();
        }
        if (panel instanceof RefreshablePanel) {
            ((RefreshablePanel) panel).refreshData();
        }
        contentPanel.removeAll();
        contentPanel.add(panel, BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void performLogout() {
        if (authProxy != null) {
            authProxy.logout();
            dispose();
            new Login(authProxy);
        } else {
            dispose();
            new Login();
        }
    }
}
