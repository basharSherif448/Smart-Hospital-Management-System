package FrontEnd.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.UIManager;

/** Modal error/feedback dialog helper with safe HTML escaping. */
public class ErrorBox extends JDialog {

    public ErrorBox(String errorMessage) {
        this(null, "Error", errorMessage);
    }

    public ErrorBox(Component parent, String title, String errorMessage) {
        super(parent instanceof java.awt.Frame ? (java.awt.Frame) parent : null, title, true);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(Color.WHITE);

        JPanel messagePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 16));
        messagePanel.setOpaque(false);
        JLabel iconLabel = new JLabel(UIManager.getIcon("OptionPane.errorIcon"));
        JLabel messageLabel = new JLabel("<html><body style='width: 280px; font-family: SansSerif; font-size: 11px;'>"
                + escapeHtml(errorMessage) + "</body></html>");
        messagePanel.add(iconLabel);
        messagePanel.add(messageLabel);
        add(messagePanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 10));
        buttonPanel.setBackground(new Color(248, 250, 252));
        buttonPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        JButton okButton = new JButton("OK");
        okButton.setPreferredSize(new Dimension(86, 30));
        okButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        okButton.setBackground(new Color(37, 99, 235));
        okButton.setForeground(Color.WHITE);
        okButton.setFocusPainted(false);
        okButton.setBorderPainted(false);
        okButton.setOpaque(true);
        okButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(okButton);

        buttonPanel.add(okButton);
        add(buttonPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(parent);
        setVisible(true);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        int res = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return res == JOptionPane.YES_OPTION;
    }

    public static void showCsvErrors(Component parent, int count, String formattedReport) {
        javax.swing.JTextArea area = new javax.swing.JTextArea(formattedReport);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setForeground(new Color(127, 29, 29));
        area.setBackground(new Color(254, 242, 242));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(area);
        scroll.setPreferredSize(new Dimension(680, Math.min(360, Math.max(140, count * 28 + 40))));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Color.WHITE);
        JLabel header = new JLabel(
                "<html><b>" + count + " error(s) occurred while reading CSV data files.</b><br/>"
                        + "Invalid rows were skipped (valid records were still loaded):</html>"
        );
        panel.add(header, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(parent, panel,
                "CSV File Reading Errors (" + count + ")",
                JOptionPane.WARNING_MESSAGE);
    }

    private static String escapeHtml(String s) {
        if (s == null) return "An unexpected error occurred.";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br/>");
    }
}
