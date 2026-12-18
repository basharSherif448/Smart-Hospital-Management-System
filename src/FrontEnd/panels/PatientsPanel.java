package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.Invoices.Invoice;
import backend.model.MedicalRecord;
import backend.model.People.Patient;
import backend.model.Prescription;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Patient Directory & Registration Panel modeled after PDF p.10 mockup. */
public class PatientsPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All", "Active", "Inactive"});
    private final JLabel countLabel = UiTheme.mutedLabel("");

    public PatientsPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel card = UiTheme.createCard();

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Patient Directory"));
        searchField.setPreferredSize(new Dimension(200, 30));
        searchField.setToolTipText("Search by name, ID, or phone");
        searchField.getDocument().addDocumentListener((DepartmentPanel.SimpleDocumentListener) e -> refreshData());
        left.add(new JLabel("   Search:"));
        left.add(searchField);
        statusFilter.addActionListener(e -> refreshData());
        left.add(statusFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton profileBtn = UiTheme.secondaryButton("View Profile");
        profileBtn.addActionListener(e -> viewSelectedProfile());
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        right.add(refreshBtn);
        right.add(profileBtn);

        Role r = service.getCurrentRole();
        if (r == Role.ADMIN || r == Role.RECEPTIONIST) {
            JButton editBtn = UiTheme.secondaryButton("Edit");
            JButton toggleBtn = UiTheme.warningButton("Activate/Deactivate");
            JButton addBtn = UiTheme.primaryButton("+ Add Patient");
            editBtn.addActionListener(e -> editSelected());
            toggleBtn.addActionListener(e -> toggleSelectedStatus());
            addBtn.addActionListener(e -> openPatientDialog(null));
            right.add(editBtn);
            right.add(toggleBtn);
            right.add(addBtn);
        }

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"Patient ID", "Patient Name", "Phone", "Age", "Allergies", "Emergency Contact", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        card.add(scroll, BorderLayout.CENTER);
        card.add(countLabel, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        tableModel.setRowCount(0);
        String q = searchField.getText().trim().toLowerCase();
        String filter = (String) statusFilter.getSelectedItem();
        List<Patient> all = service.getAllPatients();
        int shown = 0;
        for (Patient p : all) {
            if ("Active".equals(filter) && !p.isActive()) continue;
            if ("Inactive".equals(filter) && p.isActive()) continue;
            if (!q.isEmpty()
                    && !p.getId().toLowerCase().contains(q)
                    && !p.getName().toLowerCase().contains(q)
                    && !p.getPhone().contains(q)) {
                continue;
            }
            String allergyStr = p.getAllergies().isEmpty() ? "None" : String.join(", ", p.getAllergies());
            tableModel.addRow(new Object[]{
                p.getId(), p.getName(), p.getPhone(), p.getAge(),
                allergyStr, p.getEmergencyContactName() + " (" + p.getEmergencyContactPhone() + ")",
                p.isActive() ? "ACTIVE" : "INACTIVE"
            });
            shown++;
        }
        countLabel.setText("Showing " + shown + " of " + all.size() + " patients");
    }

    private Patient getSelectedPatient() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        String id = tableModel.getValueAt(modelRow, 0).toString();
        return service.findPatientById(id);
    }

    private void editSelected() {
        Patient p = getSelectedPatient();
        if (p == null) { ErrorBox.showWarning(this, "Selection Required", "Select a patient first."); return; }
        openPatientDialog(p);
    }

    private void toggleSelectedStatus() {
        Patient p = getSelectedPatient();
        if (p == null) { ErrorBox.showWarning(this, "Selection Required", "Select a patient first."); return; }
        boolean target = !p.isActive();
        if (!ErrorBox.confirm(this, target ? "Reactivate Patient" : "Deactivate Patient",
                (target ? "Reactivate " : "Deactivate ") + p.getName() + " (" + p.getId() + ")?")) return;
        try {
            service.setPatientActive(p.getId(), target);
            refreshData();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void openPatientDialog(Patient existing) {
        boolean isEdit = existing != null;
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Patient — " + existing.getId() : "Register New Patient",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(490, 460);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idF = new JTextField(isEdit ? existing.getId() : service.generateNextPatientId());
        idF.setEditable(false);
        JTextField nameF = new JTextField(isEdit ? existing.getName() : "");
        JTextField phoneF = new JTextField(isEdit ? existing.getPhone() : "");
        JTextField emailF = new JTextField(isEdit ? existing.getEmail() : "");
        JTextField addrF = new JTextField(isEdit ? existing.getAddress() : "");
        JTextField dobF = new JTextField(isEdit ? existing.getDateOfBirth().toString() : "1995-01-15");
        JTextField ecNameF = new JTextField(isEdit ? existing.getEmergencyContactName() : "");
        JTextField ecPhoneF = new JTextField(isEdit ? existing.getEmergencyContactPhone() : "");
        JTextField allergyF = new JTextField(isEdit ? String.join("|", existing.getAllergies()) : "");

        String[] labels = {"Patient ID:", "Full Name:", "Phone:", "Email:", "Address:",
            "Date of Birth (YYYY-MM-DD):", "Emergency Contact Name:", "Emergency Contact Phone:",
            "Allergies (use | to separate):"};
        JTextField[] fields = {idF, nameF, phoneF, emailF, addrF, dobF, ecNameF, ecPhoneF, allergyF};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0; form.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1; form.add(fields[i], gbc);
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(UiTheme.BG_SUBTLE);
        JButton cancelBtn = UiTheme.secondaryButton("Cancel");
        JButton saveBtn = UiTheme.primaryButton(isEdit ? "Save Changes" : "Register Patient");
        cancelBtn.addActionListener(e -> dlg.dispose());
        saveBtn.addActionListener(e -> {
            try {
                LocalDate dob = LocalDate.parse(dobF.getText().trim());
                List<String> allergies = new ArrayList<>();
                String raw = allergyF.getText().trim();
                if (!raw.isEmpty() && !raw.equalsIgnoreCase("NONE")) {
                    Arrays.stream(raw.split("\\|"))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .forEach(allergies::add);
                }
                Patient pat = new Patient(
                        idF.getText().trim(), nameF.getText().trim(), phoneF.getText().trim(),
                        emailF.getText().trim(), addrF.getText().trim(), dob,
                        ecNameF.getText().trim(), ecPhoneF.getText().trim(),
                        allergies, isEdit ? existing.isActive() : true
                );
                if (isEdit) service.updatePatient(pat);
                else service.registerPatient(pat);
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, isEdit ? "Patient updated." : "Patient registered with ID " + pat.getId());
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        dlg.add(new JScrollPane(form), BorderLayout.CENTER);
        dlg.add(buttons, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void viewSelectedProfile() {
        Patient p = getSelectedPatient();
        if (p == null) { ErrorBox.showWarning(this, "Selection Required", "Select a patient to view profile."); return; }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Patient Profile — " + p.getName() + " (" + p.getId() + ")",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(760, 480);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));

        JPanel header = UiTheme.createCard();
        JLabel title = new JLabel(p.getName() + "  •  " + p.getId() + "  •  " + p.getAge() + " yrs");
        title.setFont(UiTheme.FONT_SECTION);
        JLabel meta = UiTheme.mutedLabel("Phone: " + p.getPhone() + "  |  Email: " + p.getEmail()
                + "  |  Address: " + p.getAddress() + "  |  Allergies: "
                + (p.getAllergies().isEmpty() ? "None" : String.join(", ", p.getAllergies())));
        header.add(title, BorderLayout.NORTH);
        header.add(meta, BorderLayout.CENTER);
        dlg.add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        Role role = service.getCurrentRole();

        // Appointments tab
        if (role != Role.PHARMACIST) {
            DefaultTableModel am = new DefaultTableModel(new String[]{"ID", "Date", "Time", "Doctor", "Status", "Notes"}, 0);
            for (Appointment a : service.getPatientAppointments(p.getId())) {
                am.addRow(new Object[]{a.getId(), a.getDate(), a.getStartTime() + "-" + a.getEndTime(),
                    a.getDoctorId(), a.getStatus(), a.getNotes()});
            }
            JTable at = new JTable(am);
            UiTheme.styleTable(at);
            tabs.addTab("Appointments", new JScrollPane(at));
        }

        // Medical History tab
        if (role == Role.ADMIN || role == Role.DOCTOR || role == Role.PHARMACIST) {
            DefaultTableModel mm = new DefaultTableModel(new String[]{"Record ID", "Date", "Doctor", "BP", "Diagnosis", "Notes"}, 0);
            for (MedicalRecord mr : service.getMedicalHistory(p.getId())) {
                mm.addRow(new Object[]{mr.getId(), mr.getVisitDateTime().toLocalDate(),
                    mr.getDoctorId(), mr.getBloodPressure(), mr.getDiagnosis(), mr.getNotes()});
            }
            JTable mt = new JTable(mm);
            UiTheme.styleTable(mt);
            tabs.addTab("Medical History", new JScrollPane(mt));
        }

        // Prescriptions tab
        if (role == Role.ADMIN || role == Role.DOCTOR || role == Role.PHARMACIST || role == Role.ACCOUNTANT) {
            DefaultTableModel rm = new DefaultTableModel(new String[]{"RX ID", "Date", "Doctor", "Items", "Status"}, 0);
            for (Prescription rx : service.getPrescriptionsByPatient(p.getId())) {
                rm.addRow(new Object[]{rx.getId(), rx.getIssueDate(), rx.getDoctorId(), rx.getItems().size(), rx.getStatus()});
            }
            JTable rt = new JTable(rm);
            UiTheme.styleTable(rt);
            tabs.addTab("Prescriptions", new JScrollPane(rt));
        }

        // Invoices tab
        if (role == Role.ADMIN || role == Role.ACCOUNTANT || role == Role.RECEPTIONIST) {
            DefaultTableModel im = new DefaultTableModel(new String[]{"Invoice ID", "Date", "Total", "Paid", "Due", "State"}, 0);
            for (Invoice inv : service.getInvoicesByPatient(p.getId())) {
                im.addRow(new Object[]{inv.getId(), inv.getIssueDate(),
                    String.format("EGP %.2f", inv.getTotal()),
                    String.format("EGP %.2f", inv.getAmountPaid()),
                    String.format("EGP %.2f", inv.getBalanceDue()),
                    inv.getState()});
            }
            JTable it = new JTable(im);
            UiTheme.styleTable(it);
            tabs.addTab("Invoices", new JScrollPane(it));
        }

        dlg.add(tabs, BorderLayout.CENTER);
        JButton closeBtn = UiTheme.secondaryButton("Close");
        closeBtn.addActionListener(e -> dlg.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.add(closeBtn);
        dlg.add(foot, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }
}
