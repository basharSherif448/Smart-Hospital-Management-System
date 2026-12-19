package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.DispenseRecord;
import backend.model.Medication;
import backend.model.People.Staff.Pharmacist;
import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import backend.util.AllergyChecker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Pharmacy Inventory, Pending Prescriptions, Dispensing & LowStockObserver Alerts (PDF p.7). */
public class PharmacyPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;

    private final DefaultTableModel invModel;
    private final JTable invTable;
    private final JTextField searchField = new JTextField(18);
    private final JLabel alertBanner = new JLabel();

    private final DefaultTableModel rxModel;
    private final JTable rxTable;
    private final DefaultTableModel rxItemsModel;
    private final JTable rxItemsTable;
    private final DefaultTableModel logModel;

    public PharmacyPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        Role role = service.getCurrentRole();
        boolean canManage = role == Role.ADMIN || role == Role.PHARMACIST;

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);

        // === Tab 1: Medication Inventory ===
        JPanel invCard = UiTheme.createCard();
        JPanel top = new JPanel(new BorderLayout(10, 6));
        top.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Pharmacy & Inventory"));
        left.add(new JLabel("  Search:"));
        searchField.setPreferredSize(new Dimension(180, 28));
        searchField.getDocument().addDocumentListener((DepartmentPanel.SimpleDocumentListener) e -> loadInventory());
        left.add(searchField);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        right.add(refreshBtn);
        if (canManage) {
            JButton restockBtn = UiTheme.tealButton("+ Add Stock");
            JButton editBtn = UiTheme.secondaryButton("Edit Med");
            JButton addMedBtn = UiTheme.primaryButton("+ New Medication");
            restockBtn.addActionListener(e -> restockSelected());
            editBtn.addActionListener(e -> editSelectedMed());
            addMedBtn.addActionListener(e -> openMedicationDialog(null));
            right.add(editBtn);
            right.add(restockBtn);
            right.add(addMedBtn);
        }
        top.add(left, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);

        alertBanner.setOpaque(true);
        alertBanner.setBackground(UiTheme.WARNING_BG);
        alertBanner.setForeground(new Color(146, 64, 14));
        alertBanner.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        top.add(alertBanner, BorderLayout.SOUTH);
        invCard.add(top, BorderLayout.NORTH);

        invModel = new DefaultTableModel(new String[]{"ID", "Medication", "Category", "Allergens", "Stock", "Reorder", "Unit Price (EGP)", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        invTable = new JTable(invModel);
        UiTheme.styleTable(invTable);
        invTable.getColumnModel().getColumn(7).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        invCard.add(new JScrollPane(invTable), BorderLayout.CENTER);
        tabs.addTab("Inventory & Stock", invCard);

        // === Tab 2: Prescriptions & Dispensing ===
        JPanel rxCard = UiTheme.createCard();
        rxModel = new DefaultTableModel(new String[]{"RX ID", "Patient", "Doctor", "Date", "Notes", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rxTable = new JTable(rxModel);
        UiTheme.styleTable(rxTable);
        rxTable.getColumnModel().getColumn(5).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        rxTable.getSelectionModel().addListSelectionListener(e -> loadSelectedRxItems());

        rxItemsModel = new DefaultTableModel(new String[]{"Item ID", "Med ID", "Dosage", "Frequency", "Days", "Prescribed", "Dispensed", "Remaining"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rxItemsTable = new JTable(rxItemsModel);
        UiTheme.styleTable(rxItemsTable);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled("Prescriptions", new JScrollPane(rxTable)),
                wrapTitled("Selected Prescription Items", new JScrollPane(rxItemsTable)));
        split.setResizeWeight(0.55);
        rxCard.add(split, BorderLayout.CENTER);

        JPanel rxBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        rxBtns.setOpaque(false);
        if (canManage) {
            JButton dispenseBtn = UiTheme.successButton("Dispense Selected Item");
            JButton rejectBtn = UiTheme.dangerButton("Reject Prescription");
            dispenseBtn.addActionListener(e -> dispenseSelectedItem());
            rejectBtn.addActionListener(e -> rejectSelectedRx());
            rxBtns.add(rejectBtn);
            rxBtns.add(dispenseBtn);
        }
        rxCard.add(rxBtns, BorderLayout.SOUTH);
        if (role != Role.DOCTOR) {
            tabs.addTab("Prescriptions & Dispensing", rxCard);
        }

        // === Tab 3: Dispensing Audit Log ===
        logModel = new DefaultTableModel(new String[]{"Record ID", "RX ID", "Item ID", "Med ID", "Pharmacist", "Quantity", "Timestamp"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        if (canManage) {
            JPanel logCard = UiTheme.createCard();
            JTable logTable = new JTable(logModel);
            UiTheme.styleTable(logTable);
            logCard.add(UiTheme.sectionTitle("Dispensing Audit Log"), BorderLayout.NORTH);
            logCard.add(new JScrollPane(logTable), BorderLayout.CENTER);
            tabs.addTab("Audit Log", logCard);
        }

        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel wrapTitled(String title, JScrollPane scroll) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        p.add(UiTheme.mutedLabel(title), BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refreshData() {
        loadInventory();
        Role role = service.getCurrentRole();
        if (role == Role.ADMIN || role == Role.PHARMACIST) {
            loadPrescriptions();
            loadAuditLog();
        }
    }

    private void loadInventory() {
        invModel.setRowCount(0);
        List<Medication> meds = service.searchMedications(searchField.getText().trim());
        for (Medication m : meds) {
            invModel.addRow(new Object[]{
                m.getId(), m.getName(), m.getCategory(), m.getAllergensDisplay(),
                m.getStock(), m.getReorderLevel(), String.format("%.2f", m.getUnitPrice()),
                m.getStockStatus().name()
            });
        }
        List<String> alerts = service.getLowStockAlerts();
        List<Medication> low = service.getLowStockMedications();
        if (!alerts.isEmpty()) {
            alertBanner.setText("Observer Alert: " + alerts.get(alerts.size() - 1));
            alertBanner.setVisible(true);
        } else if (!low.isEmpty()) {
            alertBanner.setText(low.size() + " medication(s) are currently LOW_STOCK or OUT_OF_STOCK.");
            alertBanner.setVisible(true);
        } else {
            alertBanner.setVisible(false);
        }
    }

    private void loadPrescriptions() {
        rxModel.setRowCount(0);
        for (Prescription rx : service.getAllPrescriptions()) {
            var p = service.findPatientById(rx.getPatientId());
            var d = service.findDoctorById(rx.getDoctorId());
            rxModel.addRow(new Object[]{
                rx.getId(),
                p != null ? p.getName() : rx.getPatientId(),
                d != null ? d.getName() : rx.getDoctorId(),
                rx.getIssueDate(), rx.getNotes(), rx.getStatus().name()
            });
        }
        loadSelectedRxItems();
    }

    private void loadSelectedRxItems() {
        rxItemsModel.setRowCount(0);
        int vr = rxTable.getSelectedRow();
        if (vr < 0) return;
        String rxId = rxModel.getValueAt(rxTable.convertRowIndexToModel(vr), 0).toString();
        Prescription rx = service.findPrescriptionById(rxId);
        if (rx == null) return;
        for (PrescriptionItem item : rx.getItems()) {
            rxItemsModel.addRow(new Object[]{
                item.getId(), item.getMedicationId(), item.getDosage(), item.getFrequency(),
                item.getDurationDays(), item.getQuantityPrescribed(),
                item.getQuantityDispensed(), item.getRemainingQuantity()
            });
        }
    }

    private void loadAuditLog() {
        logModel.setRowCount(0);
        for (DispenseRecord r : service.getAllDispenseRecords()) {
            logModel.addRow(new Object[]{
                r.getId(), r.getPrescriptionId(), r.getPrescriptionItemId(),
                r.getMedicationId(), r.getPharmacistId(), r.getQuantity(), r.getDispensedAt()
            });
        }
    }

    private Medication getSelectedMed() {
        int vr = invTable.getSelectedRow();
        if (vr < 0) return null;
        String id = invModel.getValueAt(invTable.convertRowIndexToModel(vr), 0).toString();
        return service.findMedicationById(id);
    }

    private void restockSelected() {
        Medication m = getSelectedMed();
        if (m == null) { ErrorBox.showWarning(this, "Selection Required", "Select a medication to restock."); return; }
        String qtyStr = JOptionPane.showInputDialog(this, "Quantity to add for " + m.getName() + ":", "10");
        if (qtyStr == null) return;
        try {
            service.addStock(m.getId(), Integer.parseInt(qtyStr.trim()));
            refreshData();
            ErrorBox.showSuccess(this, "Stock updated.");
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void editSelectedMed() {
        Medication m = getSelectedMed();
        if (m == null) { ErrorBox.showWarning(this, "Selection Required", "Select a medication to edit."); return; }
        openMedicationDialog(m);
    }

    private void openMedicationDialog(Medication existing) {
        boolean isEdit = existing != null;
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Medication" : "Add Medication", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(460, 380);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idF = new JTextField(isEdit ? existing.getId() : service.generateNextMedicationId());
        idF.setEditable(false);
        JTextField nameF = new JTextField(isEdit ? existing.getName() : "");
        nameF.setEditable(!isEdit);
        JTextField catF = new JTextField(isEdit ? existing.getCategory() : "");
        JTextField stockF = new JTextField(isEdit ? String.valueOf(existing.getStock()) : "50");
        stockF.setEditable(!isEdit);
        JTextField reorderF = new JTextField(isEdit ? String.valueOf(existing.getReorderLevel()) : "15");
        JTextField priceF = new JTextField(isEdit ? String.valueOf(existing.getUnitPrice()) : "20.0");
        JTextField allergensF = new JTextField(isEdit ? String.join("|", existing.getAllergens()) : "");
        allergensF.setToolTipText("e.g. Penicillin|Beta-lactam (leave blank if none)");

        String[] labels = {"ID:", "Name:", "Category:", "Stock:", "Reorder Level:", "Unit Price (EGP):", "Allergen Tags (use |):"};
        JTextField[] fields = {idF, nameF, catF, stockF, reorderF, priceF, allergensF};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0; form.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1; form.add(fields[i], gbc);
        }

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton save = UiTheme.primaryButton(isEdit ? "Save Changes" : "Add Medication");
        save.addActionListener(e -> {
            try {
                List<String> allergens = new java.util.ArrayList<>();
                String raw = allergensF.getText().trim();
                if (!raw.isEmpty() && !raw.equalsIgnoreCase("NONE")) {
                    for (String tag : raw.split("\\|")) {
                        if (!tag.trim().isEmpty()) allergens.add(tag.trim());
                    }
                }
                if (isEdit) {
                    service.updateMedication(idF.getText().trim(), catF.getText().trim(),
                            Integer.parseInt(reorderF.getText().trim()),
                            Double.parseDouble(priceF.getText().trim()),
                            allergens);
                } else {
                    service.addMedication(new Medication(idF.getText().trim(), nameF.getText().trim(),
                            catF.getText().trim(), Integer.parseInt(stockF.getText().trim()),
                            Integer.parseInt(reorderF.getText().trim()),
                            Double.parseDouble(priceF.getText().trim()),
                            allergens));
                }
                refreshData();
                dlg.dispose();
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        btns.add(save);
        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void dispenseSelectedItem() {
        int rRow = rxTable.getSelectedRow();
        int iRow = rxItemsTable.getSelectedRow();
        if (rRow < 0 || iRow < 0) {
            ErrorBox.showWarning(this, "Selection Required", "Select both a prescription and an item to dispense.");
            return;
        }
        String rxId = rxModel.getValueAt(rxTable.convertRowIndexToModel(rRow), 0).toString();
        String itemId = rxItemsModel.getValueAt(rxItemsTable.convertRowIndexToModel(iRow), 0).toString();
        String medId = rxItemsModel.getValueAt(rxItemsTable.convertRowIndexToModel(iRow), 1).toString();
        String rem = rxItemsModel.getValueAt(rxItemsTable.convertRowIndexToModel(iRow), 7).toString();

        // Allergy safety check before dispensing (hard block with exact matched reason)
        Prescription rx = service.findPrescriptionById(rxId);
        Medication med = service.findMedicationById(medId);
        if (rx != null && med != null) {
            var patient = service.findPatientById(rx.getPatientId());
            List<String> conflicts = AllergyChecker.findConflicts(patient, med);
            if (!conflicts.isEmpty()) {
                ErrorBox.showError(this, "Cannot dispense '" + med.getName() + "' to " + patient.getName()
                        + "!\nAllergy conflict detected:\n• " + String.join("\n• ", conflicts));
                return;
            }
        }

        String pharmacistId;
        if (service.getCurrentRole() == Role.PHARMACIST) {
            pharmacistId = service.getCurrentUser().getId();
        } else {
            List<Pharmacist> active = service.getActivePharmacists();
            if (active.isEmpty()) { ErrorBox.showError(this, "No active pharmacist available."); return; }
            String[] opts = active.stream().map(p -> p.getId() + " - " + p.getName()).toArray(String[]::new);
            String chosen = (String) JOptionPane.showInputDialog(this, "Dispensing Pharmacist:",
                    "Select Pharmacist", JOptionPane.QUESTION_MESSAGE, null, opts, opts[0]);
            if (chosen == null) return;
            pharmacistId = chosen.split(" - ")[0];
        }

        String qtyStr = JOptionPane.showInputDialog(this, "Quantity to dispense (remaining: " + rem + "):", rem);
        if (qtyStr == null) return;
        try {
            DispenseRecord rec = service.dispenseItem(rxId, itemId, pharmacistId, Integer.parseInt(qtyStr.trim()));
            backend.model.Invoices.Invoice autoInv = service.findInvoiceForDispense(rec.getId());
            refreshData();
            String msg = "Dispensed successfully!\nAudit record: " + rec.getId();
            if (autoInv != null) {
                msg += String.format("\nAutomatic Invoice created: %s\nAmount to be paid: EGP %.2f (%s)",
                        autoInv.getId(), autoInv.getTotal(), autoInv.getState());
            }
            ErrorBox.showSuccess(this, msg);
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void rejectSelectedRx() {
        int rRow = rxTable.getSelectedRow();
        if (rRow < 0) { ErrorBox.showWarning(this, "Selection Required", "Select a prescription first."); return; }
        String rxId = rxModel.getValueAt(rxTable.convertRowIndexToModel(rRow), 0).toString();
        if (!ErrorBox.confirm(this, "Reject Prescription", "Reject prescription " + rxId + "?")) return;
        try {
            service.rejectPrescription(rxId);
            refreshData();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }
}
