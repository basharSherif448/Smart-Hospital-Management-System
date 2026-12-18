package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Department;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import backend.util.ValidationHelper;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Department Management Panel routed through HospitalServiceProxy (RBAC protected). */
public class DepartmentPanel extends JPanel implements RefreshablePanel {
    private static final String DEPT_ID_REGEX = "^DEPT-\\d{3,}$";
    private static final String DEPT_DESC_REGEX = "^[A-Za-z0-9 .'\\-/()&:]{3,200}$";

    private final HospitalService service;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField = new JTextField(20);
    private final JLabel countLabel = UiTheme.mutedLabel("");

    public DepartmentPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel card = UiTheme.createCard();

        // Top toolbar
        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftTools.setOpaque(false);
        leftTools.add(UiTheme.sectionTitle("Hospital Departments"));
        leftTools.add(new JLabel("   Search:"));
        searchField.setPreferredSize(new java.awt.Dimension(190, 30));
        searchField.getDocument().addDocumentListener((SimpleDocumentListener) e -> refreshData());
        leftTools.add(searchField);

        JPanel rightTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTools.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        rightTools.add(refreshBtn);

        boolean isAdmin = service.getCurrentRole() == Role.ADMIN;
        if (isAdmin) {
            JButton addBtn = UiTheme.primaryButton("+ Add Department");
            JButton editBtn = UiTheme.secondaryButton("Edit");
            JButton deleteBtn = UiTheme.dangerButton("Delete");
            addBtn.addActionListener(e -> openDepartmentDialog(null));
            editBtn.addActionListener(e -> editSelected());
            deleteBtn.addActionListener(e -> deleteSelected());
            rightTools.add(editBtn);
            rightTools.add(deleteBtn);
            rightTools.add(addBtn);
        }

        toolbar.add(leftTools, BorderLayout.WEST);
        toolbar.add(rightTools, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"Department ID", "Department Name", "Description", "Active Doctors"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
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
        List<Department> departments = service.getAllDepartments();
        int shown = 0;
        for (Department d : departments) {
            if (!q.isEmpty()
                    && !d.getId().toLowerCase().contains(q)
                    && !d.getName().toLowerCase().contains(q)
                    && !d.getDescription().toLowerCase().contains(q)) {
                continue;
            }
            tableModel.addRow(new Object[]{d.getId(), d.getName(), d.getDescription(), d.getDoctorCount()});
            shown++;
        }
        countLabel.setText("Showing " + shown + " of " + departments.size() + " departments");
    }

    private Department getSelectedDepartment() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        String id = tableModel.getValueAt(modelRow, 0).toString();
        return service.findDepartmentById(id);
    }

    private void editSelected() {
        Department d = getSelectedDepartment();
        if (d == null) {
            ErrorBox.showWarning(this, "Selection Required", "Please select a department to edit.");
            return;
        }
        openDepartmentDialog(d);
    }

    private void deleteSelected() {
        Department d = getSelectedDepartment();
        if (d == null) {
            ErrorBox.showWarning(this, "Selection Required", "Please select a department to delete.");
            return;
        }
        if (!ErrorBox.confirm(this, "Delete Department",
                "Delete department '" + d.getName() + "' (" + d.getId() + ")?")) {
            return;
        }
        try {
            service.deleteDepartment(d.getId());
            refreshData();
            ErrorBox.showSuccess(this, "Department deleted.");
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void openDepartmentDialog(Department existing) {
        boolean isEdit = existing != null;
        JDialog dlg = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Department" : "Add Department",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(450, 250);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        form.setBackground(java.awt.Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idField = new JTextField(isEdit ? existing.getId() : service.generateNextDepartmentId(), 20);
        idField.setEditable(!isEdit);
        JTextField nameField = new JTextField(isEdit ? existing.getName() : "", 20);
        JTextField descField = new JTextField(isEdit ? existing.getDescription() : "", 20);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0; form.add(new JLabel("Department ID:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; form.add(idField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; form.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; form.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; form.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; form.add(descField, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(UiTheme.BG_SUBTLE);
        JButton cancelBtn = UiTheme.secondaryButton("Cancel");
        JButton saveBtn = UiTheme.primaryButton(isEdit ? "Save Changes" : "Create Department");
        cancelBtn.addActionListener(e -> dlg.dispose());
        saveBtn.addActionListener(e -> {
            String id = idField.getText().trim().toUpperCase();
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            if (!ValidationHelper.isValidString(id) || !id.matches(DEPT_ID_REGEX)) {
                ErrorBox.showWarning(dlg, "Invalid ID", "Use DEPT- followed by at least 3 digits (e.g. DEPT-108).");
                return;
            }
            if (!ValidationHelper.isValidName(name)) {
                ErrorBox.showWarning(dlg, "Invalid Name", "Enter a valid department name.");
                return;
            }
            if (!desc.matches(DEPT_DESC_REGEX)) {
                ErrorBox.showWarning(dlg, "Invalid Description", "Description must be 3-200 safe characters.");
                return;
            }
            try {
                if (isEdit) {
                    service.updateDepartment(id, name, desc);
                } else {
                    service.addDepartment(new Department(id, name, desc));
                }
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, isEdit ? "Department updated." : "Department added.");
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(buttons, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    @FunctionalInterface
    interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent e);
        @Override default void insertUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void removeUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void changedUpdate(javax.swing.event.DocumentEvent e) { update(e); }
    }
}
