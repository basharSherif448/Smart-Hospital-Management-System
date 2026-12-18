package FrontEnd.util;

import javax.swing.*;
import java.awt.*;

public class ErrorBox extends JFrame {

    public ErrorBox(String errorMessage) {
        setTitle("Error");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout(15, 15));


        JPanel messagePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 15));
        JLabel iconLabel = new JLabel(UIManager.getIcon("OptionPane.errorIcon"));
        JLabel messageLabel = new JLabel("<html><body style='width: 220px;'>" + errorMessage + "</body></html>");

        messagePanel.add(iconLabel);
        messagePanel.add(messageLabel);
        add(messagePanel, BorderLayout.CENTER);


        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 10));
        JButton okButton = new JButton("OK");
        okButton.setPreferredSize(new Dimension(80, 28));
        okButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(okButton);

        buttonPanel.add(okButton);
        add(buttonPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null); // Centers on screen
        setVisible(true);
    }
}