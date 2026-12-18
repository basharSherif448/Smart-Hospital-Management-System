package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.Department;
import backend.model.People.Staff.Doctor;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Doctor Management & Schedule Viewer Panel. */
public class DoctorsPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> deptFilter = new JComboBox<>();
    private final JLabel countLabel = UiTheme.mutedLabel("");

    public DoctorsPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel card = UiTheme.createCard();

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Doctors Directory"));
        searchField.setPreferredSize(new Dimension(170, 30));
        searchField.getDocument().addDocumentListener((DepartmentPanel.SimpleDocumentListener) e -> loadTable());
        left.add(new JLabel("  Search:"));
        left.add(searchField);
        deptFilter.addActionListener(e -> loadTable());
        left.add(deptFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        JButton schedBtn = UiTheme.secondaryButton("View Schedule");
        schedBtn.addActionListener(e -> viewSchedule());
        right.add(refreshBtn);
        right.add(schedBtn);

        if (service.getCurrentRole() == Role.ADMIN) {
            JButton editBtn = UiTheme.secondaryButton("Edit");
            JButton toggleBtn = UiTheme.warningButton("Activate/Deactivate");
            JButton addBtn = UiTheme.primaryButton("+ Add Doctor");
            editBtn.addActionListener(e -> editSelected());
            toggleBtn.addActionListener(e -> toggleActive());
            addBtn.addActionListener(e -> openDoctorDialog(null));
            right.add(editBtn);
            right.add(toggleBtn);
            right.add(addBtn);
        }

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"Doctor ID", "Name", "Department", "Specialty", "Working Days", "Hours", "Slot", "Fee (EGP)", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(8).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        card.add(scroll, BorderLayout.CENTER);
        card.add(countLabel, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        String prev = (String) deptFilter.getSelectedItem();
        deptFilter.removeAllItems();
        deptFilter.addItem("All Departments");
        for (Department d : service.getAllDepartments()) {
            deptFilter.addItem(d.getId() + " - " + d.getName());
        }
        if (prev != null) deptFilter.setSelectedItem(prev);
        loadTable();
    }

    private void loadTable() {
        tableModel.setRowCount(0);
        String q = searchField.getText().trim().toLowerCase();
        String deptSel = (String) deptFilter.getSelectedItem();
        String filterDeptId = (deptSel != null && deptSel.contains(" - ")) ? deptSel.split(" - ")[0] : null;
        List<Doctor> all = service.getAllDoctors();
        int shown = 0;
        for (Doctor d : all) {
            if (filterDeptId != null && !d.getDepartment().getId().equalsIgnoreCase(filterDeptId)) continue;
            if (!q.isEmpty()
                    && !d.getId().toLowerCase().contains(q)
                    && !d.getName().toLowerCase().contains(q)
                    && !d.getSpecialty().toLowerCase().contains(q)) {
                continue;
            }
            String days = d.getWorkingDays().stream()
                    .map(day -> day.name().substring(0, 3))
                    .collect(Collectors.joining(", "));
            tableModel.addRow(new Object[]{
                d.getId(), d.getName(), d.getDepartment().getName(), d.getSpecialty(),
                days, d.getStartTime() + "-" + d.getEndTime(),
                d.getSlotDurationMinutes() + " min",
                String.format("%.2f", d.getConsultationFee()),
                d.isActive() ? "ACTIVE" : "INACTIVE"
            });
            shown++;
        }
        countLabel.setText("Showing " + shown + " of " + all.size() + " doctors");
    }

    private Doctor getSelectedDoctor() {
        int vr = table.getSelectedRow();
        if (vr < 0) return null;
        String id = tableModel.getValueAt(table.convertRowIndexToModel(vr), 0).toString();
        return service.findDoctorById(id);
    }

    private void editSelected() {
        Doctor d = getSelectedDoctor();
        if (d == null) { ErrorBox.showWarning(this, "Selection Required", "Select a doctor first."); return; }
        openDoctorDialog(d);
    }

    private void toggleActive() {
        Doctor d = getSelectedDoctor();
        if (d == null) { ErrorBox.showWarning(this, "Selection Required", "Select a doctor first."); return; }
        boolean target = !d.isActive();
        if (!ErrorBox.confirm(this, target ? "Reactivate Doctor" : "Deactivate Doctor",
                (target ? "Reactivate " : "Deactivate ") + d.getName() + "?")) return;
        try {
            service.setDoctorActive(d.getId(), target);
            refreshData();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void viewSchedule() {
        Doctor d = getSelectedDoctor();
        if (d == null) { ErrorBox.showWarning(this, "Selection Required", "Select a doctor first."); return; }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Schedule — " + d.getName() + " (" + d.getDepartment().getName() + ")",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(680, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));

        JPanel top = UiTheme.createCard();
        top.add(UiTheme.sectionTitle(d.getName() + "  •  " + d.getSpecialty()), BorderLayout.NORTH);
        top.add(UiTheme.mutedLabel("Working Days: " + d.getWorkingDays() + "  |  Hours: "
                + d.getStartTime() + " - " + d.getEndTime() + "  |  Slot: "
                + d.getSlotDurationMinutes() + " min  |  Fee: EGP " + d.getConsultationFee()), BorderLayout.CENTER);
        dlg.add(top, BorderLayout.NORTH);

        if (service.getCurrentRole() == Role.PHARMACIST) {
            dlg.add(new JLabel("Appointment details are restricted for Pharmacist role.", JLabel.CENTER), BorderLayout.CENTER);
        } else {
            DefaultTableModel m = new DefaultTableModel(new String[]{"Appt ID", "Date", "Time", "Patient", "Status", "Notes"}, 0);
            for (Appointment a : service.getDoctorAppointments(d.getId())) {
                var pat = service.findPatientById(a.getPatientId());
                m.addRow(new Object[]{a.getId(), a.getDate(), a.getStartTime() + "-" + a.getEndTime(),
                    pat != null ? pat.getName() : a.getPatientId(), a.getStatus(), a.getNotes()});
            }
            JTable t = new JTable(m);
            UiTheme.styleTable(t);
            t.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
            dlg.add(new JScrollPane(t), BorderLayout.CENTER);
        }

        JButton close = UiTheme.secondaryButton("Close");
        close.addActionListener(e -> dlg.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.add(close);
        dlg.add(foot, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void openDoctorDialog(Doctor existing) {
        boolean isEdit = existing != null;
        List<Department> depts = service.getAllDepartments();
        if (depts.isEmpty()) {
            ErrorBox.showWarning(this, "No Departments", "Please add a department first.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Doctor — " + existing.getId() : "Add New Doctor",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(540, 560);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(14, 20, 12, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idF = new JTextField(isEdit ? existing.getId() : service.generateNextDoctorId());
        idF.setEditable(false);
        JTextField nameF = new JTextField(isEdit ? existing.getName() : "Dr. ");
        JTextField phoneF = new JTextField(isEdit ? existing.getPhone() : "");
        JTextField emailF = new JTextField(isEdit ? existing.getEmail() : "");
        JTextField userF = new JTextField(isEdit ? existing.getUsername() : "");
        JPasswordField passF = new JPasswordField(isEdit ? existing.getPassword() : "pass1234");
        JComboBox<String> deptBox = new JComboBox<>();
        int selIdx = 0;
        for (int i = 0; i < depts.size(); i++) {
            Department d = depts.get(i);
            deptBox.addItem(d.getId() + " - " + d.getName());
            if (isEdit && existing.getDepartment().getId().equalsIgnoreCase(d.getId())) selIdx = i;
        }
        deptBox.setSelectedIndex(selIdx);
        JTextField specF = new JTextField(isEdit ? existing.getSpecialty() : "");
        JTextField startF = new JTextField(isEdit ? existing.getStartTime().toString() : "09:00");
        JTextField endF = new JTextField(isEdit ? existing.getEndTime().toString() : "17:00");
        JTextField slotF = new JTextField(isEdit ? String.valueOf(existing.getSlotDurationMinutes()) : "30");
        JTextField feeF = new JTextField(isEdit ? String.valueOf(existing.getConsultationFee()) : "400");

        int row = 0;
        addFormRow(form, gbc, row++, "Doctor ID:", idF);
        addFormRow(form, gbc, row++, "Full Name:", nameF);
        addFormRow(form, gbc, row++, "Phone:", phoneF);
        addFormRow(form, gbc, row++, "Email:", emailF);
        addFormRow(form, gbc, row++, "Username:", userF);
        addFormRow(form, gbc, row++, "Password:", passF);
        addFormRow(form, gbc, row++, "Department:", deptBox);
        addFormRow(form, gbc, row++, "Specialty:", specF);
        addFormRow(form, gbc, row++, "Start Time (HH:MM):", startF);
        addFormRow(form, gbc, row++, "End Time (HH:MM):", endF);
        addFormRow(form, gbc, row++, "Slot Duration (min):", slotF);
        addFormRow(form, gbc, row++, "Consultation Fee (EGP):", feeF);

        JPanel daysPanel = new JPanel(new GridLayout(2, 4, 4, 2));
        daysPanel.setOpaque(false);
        JCheckBox[] dayBoxes = new JCheckBox[7];
        DayOfWeek[] allDays = DayOfWeek.values();
        for (int i = 0; i < 7; i++) {
            boolean checked = isEdit ? existing.getWorkingDays().contains(allDays[i]) : i < 5;
            dayBoxes[i] = new JCheckBox(allDays[i].name().substring(0, 3), checked);
            dayBoxes[i].setOpaque(false);
            daysPanel.add(dayBoxes[i]);
        }
        addFormRow(form, gbc, row++, "Working Days:", daysPanel);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(UiTheme.BG_SUBTLE);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        JButton save = UiTheme.primaryButton(isEdit ? "Save Changes" : "Add Doctor");
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                Department dept = depts.get(deptBox.getSelectedIndex());
                List<DayOfWeek> days = new ArrayList<>();
                for (int i = 0; i < 7; i++) if (dayBoxes[i].isSelected()) days.add(allDays[i]);
                Doctor doc = new Doctor(
                        idF.getText().trim(), nameF.getText().trim(), phoneF.getText().trim(),
                        emailF.getText().trim(), userF.getText().trim(),
                        new String(passF.getPassword()).trim(),
                        dept, specF.getText().trim(), days,
                        LocalTime.parse(startF.getText().trim()),
                        LocalTime.parse(endF.getText().trim()),
                        Integer.parseInt(slotF.getText().trim()),
                        Double.parseDouble(feeF.getText().trim())
                );
                doc.setActive(isEdit ? existing.isActive() : true);
                if (isEdit) service.updateDoctor(doc);
                else service.addDoctor(doc);
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, isEdit ? "Doctor updated." : "Doctor added.");
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        buttons.add(cancel);
        buttons.add(save);

        dlg.add(new JScrollPane(form), BorderLayout.CENTER);
        dlg.add(buttons, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(comp, gbc);
    }
}
