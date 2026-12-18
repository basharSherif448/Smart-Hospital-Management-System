package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.People.Staff.Accountant;
import backend.model.People.Staff.Administrator;
import backend.model.People.Staff.Doctor;
import backend.model.People.Staff.Pharmacist;
import backend.model.People.Staff.Receptionist;
import backend.model.People.Staff.User;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Administration Panel (ADMIN role only).
 * Manages staff accounts across ALL 5 role managers (Administrator, Receptionist,
 * Pharmacist, Accountant, and Doctor overview) plus displays the Proxy RBAC Permissions Matrix.
 */
public class AdminStaffPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;
    private final JComboBox<Role> roleFilter = new JComboBox<>(new Role[]{
        Role.ADMIN, Role.RECEPTIONIST, Role.PHARMACIST, Role.ACCOUNTANT, Role.DOCTOR
    });
    private final DefaultTableModel staffModel;
    private final JTable staffTable;
    private final JLabel infoLabel = UiTheme.mutedLabel("");

    public AdminStaffPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);

        // === Tab 1: Staff Accounts across all role managers ===
        JPanel staffCard = UiTheme.createCard();
        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Staff Accounts"));
        left.add(new JLabel("   Role Manager:"));
        roleFilter.addActionListener(e -> refreshData());
        left.add(roleFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        JButton editBtn = UiTheme.secondaryButton("Edit");
        JButton toggleBtn = UiTheme.warningButton("Activate/Deactivate");
        JButton addBtn = UiTheme.primaryButton("+ Add Staff Account");
        refreshBtn.addActionListener(e -> refreshData());
        editBtn.addActionListener(e -> editSelected());
        toggleBtn.addActionListener(e -> toggleActive());
        addBtn.addActionListener(e -> openStaffDialog((Role) roleFilter.getSelectedItem(), null));
        right.add(refreshBtn);
        right.add(editBtn);
        right.add(toggleBtn);
        right.add(addBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        staffCard.add(toolbar, BorderLayout.NORTH);

        staffModel = new DefaultTableModel(new String[]{"ID", "Name", "Username", "Phone", "Email", "Role Detail", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        staffTable = new JTable(staffModel);
        UiTheme.styleTable(staffTable);
        staffTable.getColumnModel().getColumn(6).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        staffCard.add(new JScrollPane(staffTable), BorderLayout.CENTER);
        staffCard.add(infoLabel, BorderLayout.SOUTH);

        tabs.addTab("Staff & User Management", staffCard);

        // === Tab 2: RBAC Permissions Matrix (HospitalServiceProxy) ===
        JPanel permCard = UiTheme.createCard();
        permCard.add(UiTheme.sectionTitle("HospitalServiceProxy — Role-Based Access Control Matrix"), BorderLayout.NORTH);
        String[] pCols = {"Module / Operation", "ADMIN", "RECEPTIONIST", "DOCTOR", "PHARMACIST", "ACCOUNTANT"};
        Object[][] pRows = {
            {"Dashboard & Overview", "Full", "View", "View", "View", "View"},
            {"Patients (View / Search)", "Full", "Full", "View", "View", "View"},
            {"Patients (Register / Edit / Toggle)", "Full", "Full", "—", "—", "—"},
            {"Departments (Add / Edit / Delete)", "Full", "—", "—", "—", "—"},
            {"Doctors (Add / Edit / Deactivate)", "Full", "—", "—", "—", "—"},
            {"Appointments (Book / Reschedule / Cancel)", "Full", "Full", "—", "—", "—"},
            {"Appointments (Start / Complete)", "Full", "—", "Full", "—", "—"},
            {"Patient Queue (Enqueue / Skip / Return)", "Full", "Full", "Full", "—", "—"},
            {"Patient Queue (Call Next / Complete)", "Full", "—", "Full", "—", "—"},
            {"Consultations, Records & Tests", "Full", "—", "Full", "View", "—"},
            {"Prescriptions (Create / Cancel)", "Full", "—", "Full", "—", "—"},
            {"Pharmacy Dispense & Inventory Write", "Full", "—", "—", "Full", "—"},
            {"Billing (Create Invoice / Pay / Cancel)", "Full", "—", "—", "—", "Full"},
            {"Reports & Analytics", "Full", "—", "—", "—", "Full"},
            {"Administration & Staff Accounts", "Full", "—", "—", "—", "—"}
        };
        JTable permTable = new JTable(new DefaultTableModel(pRows, pCols) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        UiTheme.styleTable(permTable);
        permCard.add(new JScrollPane(permTable), BorderLayout.CENTER);
        permCard.add(UiTheme.mutedLabel(
                "Note: AuthProxy (Proxy #1) authenticates directly against each role's manager. "
                        + "HospitalServiceProxy (Proxy #2) enforces this matrix on every backend call."), BorderLayout.SOUTH);
        tabs.addTab("Permissions Matrix", permCard);

        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        staffModel.setRowCount(0);
        Role selected = (Role) roleFilter.getSelectedItem();
        if (selected == null) return;
        switch (selected) {
            case ADMIN:
                for (Administrator a : service.getAllAdministrators()) {
                    staffModel.addRow(new Object[]{a.getId(), a.getName(), a.getUsername(), a.getPhone(),
                        a.getEmail(), a.getTitle(), a.isActive() ? "ACTIVE" : "INACTIVE"});
                }
                break;
            case RECEPTIONIST:
                for (Receptionist r : service.getAllReceptionists()) {
                    staffModel.addRow(new Object[]{r.getId(), r.getName(), r.getUsername(), r.getPhone(),
                        r.getEmail(), "Shift: " + r.getShift(), r.isActive() ? "ACTIVE" : "INACTIVE"});
                }
                break;
            case PHARMACIST:
                for (Pharmacist p : service.getAllPharmacists()) {
                    staffModel.addRow(new Object[]{p.getId(), p.getName(), p.getUsername(), p.getPhone(),
                        p.getEmail(), p.getLicenseNumber(), p.isActive() ? "ACTIVE" : "INACTIVE"});
                }
                break;
            case ACCOUNTANT:
                for (Accountant ac : service.getAllAccountants()) {
                    staffModel.addRow(new Object[]{ac.getId(), ac.getName(), ac.getUsername(), ac.getPhone(),
                        ac.getEmail(), ac.getDesk(), ac.isActive() ? "ACTIVE" : "INACTIVE"});
                }
                break;
            case DOCTOR:
                for (Doctor d : service.getAllDoctors()) {
                    staffModel.addRow(new Object[]{d.getId(), d.getName(), d.getUsername(), d.getPhone(),
                        d.getEmail(), d.getDepartment().getName() + " • " + d.getSpecialty(),
                        d.isActive() ? "ACTIVE" : "INACTIVE"});
                }
                break;
        }
        infoLabel.setText(selected == Role.DOCTOR
                ? "Showing " + staffModel.getRowCount() + " doctor accounts (use Doctors panel to add/edit schedules)."
                : "Showing " + staffModel.getRowCount() + " " + selected.name() + " accounts managed in dedicated CSV storage.");
    }

    private String getSelectedId() {
        int vr = staffTable.getSelectedRow();
        if (vr < 0) return null;
        return staffModel.getValueAt(staffTable.convertRowIndexToModel(vr), 0).toString();
    }

    private User findSelectedUser(Role role, String id) {
        switch (role) {
            case ADMIN: return service.getAllAdministrators().stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
            case RECEPTIONIST: return service.getAllReceptionists().stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
            case PHARMACIST: return service.getAllPharmacists().stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
            case ACCOUNTANT: return service.getAllAccountants().stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
            case DOCTOR: return service.findDoctorById(id);
            default: return null;
        }
    }

    private void editSelected() {
        Role role = (Role) roleFilter.getSelectedItem();
        if (role == Role.DOCTOR) {
            ErrorBox.showWarning(this, "Use Doctors Panel", "Please edit Doctor profiles and schedules in the Doctors panel.");
            return;
        }
        String id = getSelectedId();
        if (id == null) { ErrorBox.showWarning(this, "Selection Required", "Select an account first."); return; }
        openStaffDialog(role, findSelectedUser(role, id));
    }

    private void toggleActive() {
        Role role = (Role) roleFilter.getSelectedItem();
        String id = getSelectedId();
        if (id == null) { ErrorBox.showWarning(this, "Selection Required", "Select an account first."); return; }
        User u = findSelectedUser(role, id);
        if (u == null) return;
        boolean target = !u.isActive();
        if (!ErrorBox.confirm(this, target ? "Reactivate Account" : "Deactivate Account",
                (target ? "Reactivate " : "Deactivate ") + u.getName() + " (" + u.getUsername() + ")?")) return;
        try {
            switch (role) {
                case ADMIN: service.setAdministratorActive(id, target); break;
                case RECEPTIONIST: service.setReceptionistActive(id, target); break;
                case PHARMACIST: service.setPharmacistActive(id, target); break;
                case ACCOUNTANT: service.setAccountantActive(id, target); break;
                case DOCTOR: service.setDoctorActive(id, target); break;
            }
            refreshData();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void openStaffDialog(Role role, User existing) {
        if (role == Role.DOCTOR) {
            ErrorBox.showWarning(this, "Use Doctors Panel", "Please add new doctors from the Doctors panel.");
            return;
        }
        boolean isEdit = existing != null;
        String detailLabel = role == Role.ADMIN ? "Title:"
                : role == Role.RECEPTIONIST ? "Shift (Morning/Evening):"
                : role == Role.PHARMACIST ? "License Number:"
                : "Desk / Station:";
        String defaultId = isEdit ? existing.getId()
                : role == Role.ADMIN ? service.generateNextAdministratorId()
                : role == Role.RECEPTIONIST ? service.generateNextReceptionistId()
                : role == Role.PHARMACIST ? service.generateNextPharmacistId()
                : service.generateNextAccountantId();
        String existingDetail = "";
        if (existing instanceof Administrator) existingDetail = ((Administrator) existing).getTitle();
        else if (existing instanceof Receptionist) existingDetail = ((Receptionist) existing).getShift();
        else if (existing instanceof Pharmacist) existingDetail = ((Pharmacist) existing).getLicenseNumber();
        else if (existing instanceof Accountant) existingDetail = ((Accountant) existing).getDesk();

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                (isEdit ? "Edit " : "Add ") + role.name() + " Account",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(460, 380);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(14, 20, 10, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idF = new JTextField(defaultId); idF.setEditable(false);
        JTextField nameF = new JTextField(isEdit ? existing.getName() : "");
        JTextField phoneF = new JTextField(isEdit ? existing.getPhone() : "");
        JTextField emailF = new JTextField(isEdit ? existing.getEmail() : "");
        JTextField userF = new JTextField(isEdit ? existing.getUsername() : "");
        JPasswordField passF = new JPasswordField(isEdit ? existing.getPassword() : "pass1234");
        JTextField detailF = new JTextField(existingDetail);

        String[] labels = {"Staff ID:", "Full Name:", "Phone:", "Email:", "Username:", "Password:", detailLabel};
        java.awt.Component[] fields = {idF, nameF, phoneF, emailF, userF, passF, detailF};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0; form.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1; form.add(fields[i], gbc);
        }

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btns.setBackground(UiTheme.BG_SUBTLE);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        JButton save = UiTheme.primaryButton(isEdit ? "Save Changes" : "Create Account");
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                String id = idF.getText().trim();
                String name = nameF.getText().trim();
                String phone = phoneF.getText().trim();
                String email = emailF.getText().trim();
                String user = userF.getText().trim();
                String pass = new String(passF.getPassword()).trim();
                String detail = detailF.getText().trim();
                boolean active = !isEdit || existing.isActive();

                switch (role) {
                    case ADMIN:
                        Administrator adm = new Administrator(id, name, phone, email, user, pass, detail);
                        adm.setActive(active);
                        if (isEdit) service.updateAdministrator(adm); else service.addAdministrator(adm);
                        break;
                    case RECEPTIONIST:
                        Receptionist rec = new Receptionist(id, name, phone, email, user, pass, detail);
                        rec.setActive(active);
                        if (isEdit) service.updateReceptionist(rec); else service.addReceptionist(rec);
                        break;
                    case PHARMACIST:
                        Pharmacist ph = new Pharmacist(id, name, phone, email, user, pass, detail);
                        ph.setActive(active);
                        if (isEdit) service.updatePharmacist(ph); else service.addPharmacist(ph);
                        break;
                    case ACCOUNTANT:
                        Accountant acc = new Accountant(id, name, phone, email, user, pass, detail);
                        acc.setActive(active);
                        if (isEdit) service.updateAccountant(acc); else service.addAccountant(acc);
                        break;
                    default:
                        break;
                }
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, isEdit ? "Account updated." : "Account created: " + id);
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }
}
