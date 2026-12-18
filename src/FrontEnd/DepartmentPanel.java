package FrontEnd;

import backend.managers.DepartmentManager;
import backend.model.Department;
import backend.util.ValidationHelper;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class DepartmentPanel extends JPanel {
    private static final String DEPT_ID_REGEX = "^DEPT-\\d{3,}$";
    private static final String DEPT_DESC_REGEX = "^[A-Za-z0-9 .'\\-/()&:]{3,200}$";

    private final DepartmentManager deptMgr;
    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField idField;
    private final JTextField nameField;
    private final JTextField descField;

    public DepartmentPanel(DepartmentManager deptMgr) {
        this.deptMgr = deptMgr;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        String[] columns = {"Department ID", "Name", "Description"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 8, 8));
        formPanel.setBorder(BorderFactory.createTitledBorder("Add Department"));

        idField = new JTextField();
        nameField = new JTextField();
        descField = new JTextField();

        formPanel.add(new JLabel("Department ID (e.g. DEPT-105):"));
        formPanel.add(idField);
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Description:"));
        formPanel.add(descField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshBtn = new JButton("Refresh");
        JButton addBtn = new JButton("Add Department");
        buttonPanel.add(refreshBtn);
        buttonPanel.add(addBtn);

        JPanel southPanel = new JPanel(new BorderLayout(5, 5));
        southPanel.add(formPanel, BorderLayout.CENTER);
        southPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> addDepartment());
        refreshBtn.addActionListener(e -> loadDepartments());

        loadDepartments();
    }

    private void loadDepartments() {
        tableModel.setRowCount(0);
        List<Department> departments = deptMgr.getAllDepartments();
        for (Department dept : departments) {
            tableModel.addRow(new Object[]{
                dept.getId(),
                dept.getName(),
                dept.getDescription()
            });
        }
    }

    private void addDepartment() {
        String id = idField.getText().trim().toUpperCase();
        String name = nameField.getText().trim();
        String desc = descField.getText().trim();

        if (!ValidationHelper.isValidString(id)
                || !ValidationHelper.isValidString(name)
                || !ValidationHelper.isValidString(desc)) {
            showError("Department ID, Name, and Description are required and cannot contain commas or line breaks.", "Validation Error");
            return;
        }

        if (!id.matches(DEPT_ID_REGEX)) {
            showError("Invalid ID format.\nUse DEPT- followed by at least 3 digits (example: DEPT-105).", "Invalid ID");
            return;
        }

        if (!ValidationHelper.isValidName(name)) {
            showError("Department name must be 3 to 40 characters and contain only letters and spaces.", "Invalid Name");
            return;
        }

        if (!desc.matches(DEPT_DESC_REGEX)) {
            showError("Description must be 3 to 200 characters and contain only letters, numbers, spaces, and basic punctuation (. ' - / ( ) & :).", "Invalid Description");
            return;
        }

        if (deptMgr.findById(id) != null) {
            showError("A department with ID '" + id + "' already exists.", "Duplicate ID");
            return;
        }

        if (deptMgr.findByName(name) != null) {
            showError("A department named '" + name + "' already exists.", "Duplicate Name");
            return;
        }

        try {
            Department newDept = new Department(id, name, desc);
            deptMgr.addDepartment(newDept);
            loadDepartments();

            idField.setText("");
            nameField.setText("");
            descField.setText("");
            JOptionPane.showMessageDialog(this, "Department added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage(), "Validation Error");
        } catch (Exception ex) {
            showError("Failed to save department: " + ex.getMessage(), "Save Error");
        }
    }

    private void showError(String message, String title) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.WARNING_MESSAGE);
    }
}