package FrontEnd.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Shared CareFlow visual design tokens and reusable Swing component factories. */
public final class UiTheme {
    private UiTheme() { }

    // Palette inspired by CareFlow Hospital System mockups
    public static final Color SIDEBAR_BG = new Color(15, 42, 61);
    public static final Color SIDEBAR_BTN = new Color(22, 54, 77);
    public static final Color SIDEBAR_HOVER = new Color(30, 72, 102);
    public static final Color SIDEBAR_ACTIVE = new Color(37, 99, 235);
    public static final Color SIDEBAR_MUTED = new Color(165, 187, 204);

    public static final Color BG_APP = new Color(244, 247, 251);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SUBTLE = new Color(248, 250, 252);
    public static final Color BORDER = new Color(224, 231, 240);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    public static final Color TEXT_MUTED = new Color(148, 163, 184);

    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color TEAL = new Color(13, 148, 136);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color WARNING_BG = new Color(254, 243, 199);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color DANGER_BG = new Color(254, 226, 226);
    public static final Color INFO = new Color(2, 132, 199);
    public static final Color INFO_BG = new Color(224, 242, 254);
    public static final Color PURPLE = new Color(124, 58, 237);
    public static final Color PURPLE_BG = new Color(237, 233, 254);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font FONT_KPI = new Font("SansSerif", Font.BOLD, 24);

    public static void applySystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        UIManager.put("Panel.background", BG_APP);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("TabbedPane.background", Color.WHITE);
        UIManager.put("TabbedPane.selected", Color.WHITE);
        UIManager.put("ComboBox.background", Color.WHITE);
    }

    public static JPanel createCard() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        return card;
    }

    public static JPanel createKpiCard(String title, JLabel valueLabel, JLabel subtitleLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(6, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillRoundRect(14, 14, 28, 28, 8, 8);
                g2.dispose();
            }
        };
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        titleLbl.setForeground(TEXT_SECONDARY);
        titleLbl.setBorder(BorderFactory.createEmptyBorder(4, 38, 0, 0));

        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(TEXT_PRIMARY);
        valueLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 2, 0));

        subtitleLabel.setFont(FONT_SMALL);
        subtitleLabel.setForeground(TEXT_MUTED);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subtitleLabel, BorderLayout.SOUTH);
        return card;
    }

    public static JButton createButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(bg == Color.WHITE);
        if (bg == Color.WHITE) {
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1),
                    BorderFactory.createEmptyBorder(7, 14, 7, 14)
            ));
        } else {
            btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        }
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton primaryButton(String text) { return createButton(text, PRIMARY, Color.WHITE); }
    public static JButton successButton(String text) { return createButton(text, SUCCESS, Color.WHITE); }
    public static JButton tealButton(String text) { return createButton(text, TEAL, Color.WHITE); }
    public static JButton warningButton(String text) { return createButton(text, WARNING, Color.WHITE); }
    public static JButton dangerButton(String text) { return createButton(text, DANGER, Color.WHITE); }
    public static JButton secondaryButton(String text) { return createButton(text, Color.WHITE, TEXT_PRIMARY); }

    public static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setGridColor(new Color(238, 242, 246));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBackground(BG_SUBTLE);
        header.setForeground(TEXT_SECONDARY);
        header.setPreferredSize(new Dimension(header.getWidth(), 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(250, 252, 255));
                }
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static DefaultTableCellRenderer createStatusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String text = value == null ? "" : value.toString().trim().toUpperCase();
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

                if (isSelected) return lbl;

                switch (text) {
                    case "ACTIVE":
                    case "IN_STOCK":
                    case "PAID":
                    case "COMPLETED":
                    case "DISPENSED":
                    case "DONE":
                        lbl.setBackground(SUCCESS_BG);
                        lbl.setForeground(new Color(21, 128, 61));
                        break;
                    case "LOW_STOCK":
                    case "PARTIALLY_PAID":
                    case "PARTIALLY_DISPENSED":
                    case "WAITING":
                    case "HIGH":
                    case "SKIPPED":
                        lbl.setBackground(WARNING_BG);
                        lbl.setForeground(new Color(161, 98, 7));
                        break;
                    case "OUT_OF_STOCK":
                    case "UNPAID":
                    case "CANCELLED":
                    case "REJECTED":
                    case "INACTIVE":
                    case "NO_SHOW":
                    case "URGENT":
                        lbl.setBackground(DANGER_BG);
                        lbl.setForeground(new Color(185, 28, 28));
                        break;
                    case "BOOKED":
                    case "CHECKED_IN":
                    case "CALLED":
                    case "REQUESTED":
                    case "PENDING":
                    case "NORMAL":
                        lbl.setBackground(INFO_BG);
                        lbl.setForeground(new Color(3, 105, 161));
                        break;
                    case "IN_PROGRESS":
                    case "IN_CONSULTATION":
                        lbl.setBackground(PURPLE_BG);
                        lbl.setForeground(new Color(109, 40, 217));
                        break;
                    default:
                        lbl.setBackground(Color.WHITE);
                        lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        };
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_SECTION);
        l.setForeground(TEXT_PRIMARY);
        return l;
    }

    public static JLabel mutedLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_SMALL);
        l.setForeground(TEXT_SECONDARY);
        return l;
    }
}
