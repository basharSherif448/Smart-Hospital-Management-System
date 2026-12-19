package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.Payment;
import backend.model.People.Patient;
import backend.model.People.Staff.Doctor;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Master-Detail Billing & Payments Panel modeled after PDF p.8 mockup. */
public class BillingPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;

    private final DefaultTableModel invListModel;
    private final JTable invListTable;
    private final JComboBox<String> stateFilter = new JComboBox<>(new String[]{"All", "UNPAID", "PARTIALLY_PAID", "PAID", "CANCELLED"});

    private final JLabel invTitleLbl = new JLabel("Select an invoice");
    private final JLabel invMetaLbl = UiTheme.mutedLabel("");
    private final DefaultTableModel itemsModel;
    private final DefaultTableModel paymentsModel;

    private final JLabel subtotalVal = new JLabel("EGP 0.00");
    private final JLabel discountVal = new JLabel("EGP 0.00");
    private final JLabel totalVal = new JLabel("EGP 0.00");
    private final JLabel paidVal = new JLabel("EGP 0.00");
    private final JLabel dueVal = new JLabel("EGP 0.00");

    public BillingPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        boolean canWrite = service.getCurrentRole() == Role.ADMIN || service.getCurrentRole() == Role.ACCOUNTANT;

        // Left: Invoice list
        JPanel leftCard = UiTheme.createCard();
        leftCard.setPreferredSize(new Dimension(360, 0));
        JPanel leftTop = new JPanel(new BorderLayout(6, 6));
        leftTop.setOpaque(false);
        leftTop.add(UiTheme.sectionTitle("Invoices"), BorderLayout.WEST);
        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        leftFilters.setOpaque(false);
        stateFilter.addActionListener(e -> loadInvoices());
        leftFilters.add(stateFilter);
        if (canWrite) {
            JButton newInvBtn = UiTheme.primaryButton("+ New");
            newInvBtn.addActionListener(e -> openNewInvoiceDialog());
            leftFilters.add(newInvBtn);
        }
        leftTop.add(leftFilters, BorderLayout.EAST);
        leftCard.add(leftTop, BorderLayout.NORTH);

        invListModel = new DefaultTableModel(new String[]{"Invoice ID", "Patient", "Total", "Due", "State"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        invListTable = new JTable(invListModel);
        UiTheme.styleTable(invListTable);
        invListTable.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        invListTable.getSelectionModel().addListSelectionListener(e -> showSelectedInvoice());
        leftCard.add(new JScrollPane(invListTable), BorderLayout.CENTER);

        // Right: Selected Invoice Detail + Summary
        JPanel rightPanel = new JPanel(new BorderLayout(12, 12));
        rightPanel.setOpaque(false);

        JPanel detailHeader = UiTheme.createCard();
        invTitleLbl.setFont(UiTheme.FONT_TITLE);
        detailHeader.add(invTitleLbl, BorderLayout.NORTH);
        detailHeader.add(invMetaLbl, BorderLayout.CENTER);
        rightPanel.add(detailHeader, BorderLayout.NORTH);

        JPanel itemsCard = UiTheme.createCard();
        itemsCard.add(UiTheme.sectionTitle("Invoice Items"), BorderLayout.NORTH);
        itemsModel = new DefaultTableModel(new String[]{"Description", "Qty", "Unit Price", "Amount"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable itemsTable = new JTable(itemsModel);
        UiTheme.styleTable(itemsTable);
        itemsCard.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        JPanel payHistCard = UiTheme.createCard();
        payHistCard.add(UiTheme.sectionTitle("Payment History"), BorderLayout.NORTH);
        paymentsModel = new DefaultTableModel(new String[]{"Payment ID", "Amount", "Method", "Timestamp"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable payTable = new JTable(paymentsModel);
        UiTheme.styleTable(payTable);
        payHistCard.add(new JScrollPane(payTable), BorderLayout.CENTER);

        JSplitPane tablesSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, itemsCard, payHistCard);
        tablesSplit.setResizeWeight(0.55);
        tablesSplit.setBorder(null);
        rightPanel.add(tablesSplit, BorderLayout.CENTER);

        // Payment Summary Card
        JPanel summaryCard = UiTheme.createCard();
        summaryCard.setPreferredSize(new Dimension(210, 0));
        summaryCard.add(UiTheme.sectionTitle("Payment Summary"), BorderLayout.NORTH);
        JPanel sumGrid = new JPanel(new GridLayout(5, 2, 6, 10));
        sumGrid.setOpaque(false);
        sumGrid.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
        sumGrid.add(UiTheme.mutedLabel("Subtotal")); sumGrid.add(rightBold(subtotalVal, UiTheme.TEXT_PRIMARY));
        sumGrid.add(UiTheme.mutedLabel("Discount")); sumGrid.add(rightBold(discountVal, UiTheme.TEXT_SECONDARY));
        sumGrid.add(new JLabel("Total")); sumGrid.add(rightBold(totalVal, UiTheme.TEXT_PRIMARY));
        sumGrid.add(UiTheme.mutedLabel("Paid")); sumGrid.add(rightBold(paidVal, UiTheme.SUCCESS));
        sumGrid.add(new JLabel("Remaining")); sumGrid.add(rightBold(dueVal, UiTheme.DANGER));
        summaryCard.add(sumGrid, BorderLayout.CENTER);

        if (canWrite) {
            JPanel btnStack = new JPanel(new GridLayout(2, 1, 0, 8));
            btnStack.setOpaque(false);
            JButton payBtn = UiTheme.primaryButton("Process Payment");
            JButton cancelBtn = UiTheme.dangerButton("Cancel Invoice");
            payBtn.addActionListener(e -> processPayment());
            cancelBtn.addActionListener(e -> cancelSelectedInvoice());
            btnStack.add(payBtn);
            btnStack.add(cancelBtn);
            summaryCard.add(btnStack, BorderLayout.SOUTH);
        }

        rightPanel.add(summaryCard, BorderLayout.EAST);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightPanel);
        mainSplit.setResizeWeight(0.32);
        mainSplit.setBorder(null);
        add(mainSplit, BorderLayout.CENTER);

        refreshData();
    }

    private JLabel rightBold(JLabel lbl, Color color) {
        lbl.setHorizontalAlignment(JLabel.RIGHT);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(color);
        return lbl;
    }

    @Override
    public void refreshData() {
        loadInvoices();
    }

    private void loadInvoices() {
        String prevId = getSelectedInvoiceId();
        invListModel.setRowCount(0);
        String filter = (String) stateFilter.getSelectedItem();
        int reselect = -1;
        for (Invoice inv : service.getAllInvoices()) {
            if (filter != null && !"All".equals(filter) && !inv.getState().name().equals(filter)) continue;
            Patient p = service.findPatientById(inv.getPatientId());
            if (inv.getId().equals(prevId)) reselect = invListModel.getRowCount();
            invListModel.addRow(new Object[]{
                inv.getId(), p != null ? p.getName() : inv.getPatientId(),
                String.format("%.2f", inv.getTotal()),
                String.format("%.2f", inv.getBalanceDue()),
                inv.getState().name()
            });
        }
        if (reselect >= 0) {
            invListTable.setRowSelectionInterval(reselect, reselect);
        } else if (invListModel.getRowCount() > 0) {
            invListTable.setRowSelectionInterval(0, 0);
        }
        showSelectedInvoice();
    }

    private String getSelectedInvoiceId() {
        int vr = invListTable.getSelectedRow();
        if (vr < 0) return null;
        return invListModel.getValueAt(invListTable.convertRowIndexToModel(vr), 0).toString();
    }

    private void showSelectedInvoice() {
        itemsModel.setRowCount(0);
        paymentsModel.setRowCount(0);
        String id = getSelectedInvoiceId();
        Invoice inv = id != null ? service.findInvoiceById(id) : null;
        if (inv == null) {
            invTitleLbl.setText("No invoice selected");
            invMetaLbl.setText("");
            subtotalVal.setText("EGP 0.00"); discountVal.setText("EGP 0.00");
            totalVal.setText("EGP 0.00"); paidVal.setText("EGP 0.00"); dueVal.setText("EGP 0.00");
            return;
        }
        Patient p = service.findPatientById(inv.getPatientId());
        invTitleLbl.setText("Invoice " + inv.getId() + "   [" + inv.getState() + "]");
        invMetaLbl.setText("Patient: " + (p != null ? p.getName() : inv.getPatientId())
                + "  •  " + inv.getPatientId() + "  •  Date: " + inv.getIssueDate()
                + (inv.getAppointmentId().isEmpty() ? "" : "  •  Appt: " + inv.getAppointmentId()));

        for (InvoiceItem item : inv.getItems()) {
            itemsModel.addRow(new Object[]{
                item.getDescription(), item.getQuantity(),
                String.format("EGP %.2f", item.getUnitPrice()),
                String.format("EGP %.2f", item.getLineTotal())
            });
        }
        for (Payment pay : inv.getPayments()) {
            paymentsModel.addRow(new Object[]{
                pay.getId(), String.format("EGP %.2f", pay.getAmount()),
                pay.getMethod(), pay.getTimestamp().toString().replace('T', ' ')
            });
        }
        subtotalVal.setText(String.format("EGP %.2f", inv.getSubtotal()));
        discountVal.setText(String.format("EGP %.2f", inv.getDiscount()));
        totalVal.setText(String.format("EGP %.2f", inv.getTotal()));
        paidVal.setText(String.format("EGP %.2f", inv.getAmountPaid()));
        dueVal.setText(String.format("EGP %.2f", inv.getBalanceDue()));
    }

    private void processPayment() {
        String id = getSelectedInvoiceId();
        if (id == null) { ErrorBox.showWarning(this, "Selection Required", "Select an invoice first."); return; }
        Invoice inv = service.findInvoiceById(id);
        if (inv == null) return;

        List<backend.patterns.prototype.PaymentMethodPrototype> prototypes = service.getPaymentMethodPrototypes();
        JTextField amtF = new JTextField(String.format("%.2f", inv.getBalanceDue()));
        JComboBox<backend.patterns.prototype.PaymentMethodPrototype> methodBox = new JComboBox<>(
                prototypes.toArray(new backend.patterns.prototype.PaymentMethodPrototype[0]));
        JTextField refF = new JTextField(20);
        JLabel noteLbl = UiTheme.mutedLabel("");
        JLabel refLbl = new JLabel("Reference:");

        Runnable updateHint = () -> {
            backend.patterns.prototype.PaymentMethodPrototype sel =
                    (backend.patterns.prototype.PaymentMethodPrototype) methodBox.getSelectedItem();
            if (sel != null) {
                refF.setToolTipText(sel.getReferenceHint());
                refLbl.setText(sel.getMethodName() + " Ref:");
                noteLbl.setText("<html><body style='width:260px'>"
                        + sel.getProcessingNote()
                        + " (Settlement: " + (sel.getSettlementDays() == 0 ? "Instant" : sel.getSettlementDays() + " day(s)")
                        + ")<br/><i>Hint: " + sel.getReferenceHint() + "</i></body></html>");
            }
        };
        methodBox.addActionListener(e -> updateHint.run());
        updateHint.run();

        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        p.add(new JLabel("Amount (max " + String.format("%.2f", inv.getBalanceDue()) + "):"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; p.add(amtF, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; p.add(new JLabel("Payment Method:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; p.add(methodBox, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; p.add(refLbl, gbc);
        gbc.gridx = 1; gbc.weightx = 1; p.add(refF, gbc);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; p.add(noteLbl, gbc);

        int res = JOptionPane.showConfirmDialog(this, p, "Process Payment — " + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            double amt = Double.parseDouble(amtF.getText().trim());
            backend.patterns.prototype.PaymentMethodPrototype sel =
                    (backend.patterns.prototype.PaymentMethodPrototype) methodBox.getSelectedItem();
            if (sel == null) throw new IllegalArgumentException("Select a payment method.");
            Payment pay = service.recordPayment(id, amt, sel.getMethodName(), refF.getText().trim());
            refreshData();
            ErrorBox.showSuccess(this, "Payment recorded: " + pay.getId()
                    + "\nMethod: " + pay.getMethod()
                    + String.format("\nAmount: EGP %.2f", pay.getAmount()));
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void cancelSelectedInvoice() {
        String id = getSelectedInvoiceId();
        if (id == null) { ErrorBox.showWarning(this, "Selection Required", "Select an invoice first."); return; }
        if (!ErrorBox.confirm(this, "Cancel Invoice", "Cancel invoice " + id + "?")) return;
        try {
            service.cancelInvoice(id);
            refreshData();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void openNewInvoiceDialog() {
        List<Patient> patients = service.getAllPatients();
        if (patients.isEmpty()) { ErrorBox.showWarning(this, "No Patients", "Register a patient first."); return; }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Create New Invoice", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(560, 440);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel(new GridBagLayout());
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> patBox = new JComboBox<>();
        for (Patient pt : patients) patBox.addItem(pt.getId() + " - " + pt.getName());
        JComboBox<String> apptBox = new JComboBox<>();
        JTextField discF = new JTextField("0.0");

        Runnable loadAppts = () -> {
            apptBox.removeAllItems();
            apptBox.addItem("(None)");
            int pi = patBox.getSelectedIndex();
            if (pi < 0 || pi >= patients.size()) return;
            Patient pt = patients.get(pi);
            for (Appointment a : service.getPatientAppointments(pt.getId())) {
                if (a.getStatus() != backend.model.enums.AppointmentStatus.CANCELLED
                        && a.getStatus() != backend.model.enums.AppointmentStatus.NO_SHOW) {
                    apptBox.addItem(a.getId() + " (" + a.getDoctorId() + ")");
                }
            }
        };
        patBox.addActionListener(e -> loadAppts.run());
        loadAppts.run();

        gbc.gridx = 0; gbc.gridy = 0; top.add(new JLabel("Patient:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; top.add(patBox, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; top.add(new JLabel("Appointment:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; top.add(apptBox, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; top.add(new JLabel("Discount (EGP):"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; top.add(discF, gbc);

        DefaultTableModel draft = new DefaultTableModel(new String[]{"Description", "Qty", "Unit Price"}, 0);
        JTable draftTbl = new JTable(draft);
        UiTheme.styleTable(draftTbl);

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JTextField descF = new JTextField("Consultation Fee", 16);
        JTextField qtyF = new JTextField("1", 4);
        JTextField priceF = new JTextField("450", 6);
        JButton addItemBtn = UiTheme.secondaryButton("+ Add Line");
        addItemBtn.addActionListener(e -> {
            try {
                draft.addRow(new Object[]{descF.getText().trim(),
                    Integer.parseInt(qtyF.getText().trim()),
                    Double.parseDouble(priceF.getText().trim())});
            } catch (RuntimeException ex) { ErrorBox.showError(dlg, ex.getMessage()); }
        });
        JButton autoFeeBtn = UiTheme.secondaryButton("Use Doctor Fee");
        autoFeeBtn.addActionListener(e -> {
            String sel = (String) apptBox.getSelectedItem();
            if (sel != null && sel.contains("(") && sel.contains(")")) {
                String docId = sel.substring(sel.indexOf('(') + 1, sel.indexOf(')'));
                Doctor d = service.findDoctorById(docId);
                if (d != null) {
                    draft.addRow(new Object[]{d.getDepartment().getName() + " Consultation (" + d.getName() + ")", 1, d.getConsultationFee()});
                }
            } else {
                ErrorBox.showWarning(dlg, "No Appointment", "Select an appointment first to auto-add the doctor's consultation fee.");
            }
        });
        addRow.add(descF); addRow.add(new JLabel("Qty:")); addRow.add(qtyF);
        addRow.add(new JLabel("Price:")); addRow.add(priceF);
        addRow.add(addItemBtn); addRow.add(autoFeeBtn);

        JPanel center = new JPanel(new BorderLayout(4, 4));
        center.add(addRow, BorderLayout.NORTH);
        center.add(new JScrollPane(draftTbl), BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton create = UiTheme.primaryButton("Create Invoice");
        create.addActionListener(e -> {
            try {
                Patient pt = patients.get(patBox.getSelectedIndex());
                String aSel = (String) apptBox.getSelectedItem();
                String apptId = (aSel != null && !aSel.startsWith("(")) ? aSel.split(" ")[0] : "";
                List<InvoiceItem> items = new ArrayList<>();
                for (int i = 0; i < draft.getRowCount(); i++) {
                    items.add(new InvoiceItem("TMP-" + i, "TMP",
                            draft.getValueAt(i, 0).toString(),
                            Integer.parseInt(draft.getValueAt(i, 1).toString()),
                            Double.parseDouble(draft.getValueAt(i, 2).toString())));
                }
                Invoice inv = service.createInvoice(pt.getId(), apptId, items, Double.parseDouble(discF.getText().trim()));
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, "Invoice created: " + inv.getId());
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        foot.add(create);

        dlg.add(top, BorderLayout.NORTH);
        dlg.add(center, BorderLayout.CENTER);
        dlg.add(foot, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }
}
