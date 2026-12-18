package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.People.Patient;
import backend.model.People.Staff.Doctor;
import backend.model.QueueTicket;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.Priority;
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
import java.time.LocalDate;
import java.time.LocalTime;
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

/** Appointment Booking, Lifecycle Management & Daily/Weekly Schedule Grid Panel (PDF p.4). */
public class AppointmentsPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
        "All", "BOOKED", "CHECKED_IN", "IN_PROGRESS", "COMPLETED", "CANCELLED", "NO_SHOW"
    });
    private final JTextField dateFilterField = new JTextField(10);
    private final JPanel scheduleGrid = new JPanel();
    private final JTextField gridDateField = new JTextField(LocalDate.now().toString(), 10);

    public AppointmentsPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);

        // === Tab 1: Appointments List & Actions ===
        JPanel listCard = UiTheme.createCard();
        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Appointments"));
        left.add(new JLabel("  Status:"));
        statusFilter.addActionListener(e -> loadAppointments());
        left.add(statusFilter);
        left.add(new JLabel("Date:"));
        dateFilterField.setToolTipText("YYYY-MM-DD (blank = all)");
        left.add(dateFilterField);
        JButton applyFilter = UiTheme.secondaryButton("Filter");
        applyFilter.addActionListener(e -> loadAppointments());
        JButton clearFilter = UiTheme.secondaryButton("All");
        clearFilter.addActionListener(e -> { dateFilterField.setText(""); statusFilter.setSelectedIndex(0); loadAppointments(); });
        left.add(applyFilter);
        left.add(clearFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        Role role = service.getCurrentRole();
        if (role == Role.ADMIN || role == Role.RECEPTIONIST) {
            JButton bookBtn = UiTheme.primaryButton("+ Book Appointment");
            bookBtn.addActionListener(e -> openBookDialog());
            right.add(bookBtn);
        }
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        listCard.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"ID", "Date", "Time", "Patient", "Doctor", "Department", "Status", "Notes"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        listCard.add(new JScrollPane(table), BorderLayout.CENTER);

        // Action bar
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        if (role == Role.ADMIN || role == Role.RECEPTIONIST) {
            JButton checkInBtn = UiTheme.tealButton("Check In + Queue");
            JButton reschedBtn = UiTheme.secondaryButton("Reschedule");
            JButton noShowBtn = UiTheme.warningButton("Mark No-Show");
            JButton cancelBtn = UiTheme.dangerButton("Cancel");
            checkInBtn.addActionListener(e -> checkInSelected());
            reschedBtn.addActionListener(e -> rescheduleSelected());
            noShowBtn.addActionListener(e -> runTransition(service::markNoShow, "Marked as NO_SHOW."));
            cancelBtn.addActionListener(e -> {
                Appointment a = getSelected();
                if (a == null) { ErrorBox.showWarning(this, "Selection Required", "Select an appointment."); return; }
                if (!ErrorBox.confirm(this, "Cancel Appointment", "Cancel appointment " + a.getId() + "?")) return;
                runTransition(service::cancelAppointment, "Appointment cancelled.");
            });
            actions.add(checkInBtn);
            actions.add(reschedBtn);
            actions.add(noShowBtn);
            actions.add(cancelBtn);
        }
        if (role == Role.ADMIN || role == Role.DOCTOR) {
            JButton startBtn = UiTheme.primaryButton("Start Visit");
            JButton completeBtn = UiTheme.successButton("Complete Visit");
            startBtn.addActionListener(e -> runTransition(service::startAppointment, "Appointment started (IN_PROGRESS)."));
            completeBtn.addActionListener(e -> runTransition(service::completeAppointment, "Appointment completed."));
            actions.add(startBtn);
            actions.add(completeBtn);
        }
        listCard.add(actions, BorderLayout.SOUTH);

        // === Tab 2: Visual Doctor Schedule Grid (inspired by PDF p.4) ===
        JPanel schedCard = UiTheme.createCard();
        JPanel schedTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        schedTop.setOpaque(false);
        schedTop.add(UiTheme.sectionTitle("Doctor Daily Schedule"));
        schedTop.add(new JLabel("Date (YYYY-MM-DD):"));
        schedTop.add(gridDateField);
        JButton loadGridBtn = UiTheme.primaryButton("Load Schedule");
        loadGridBtn.addActionListener(e -> buildScheduleGrid());
        schedTop.add(loadGridBtn);
        schedCard.add(schedTop, BorderLayout.NORTH);

        scheduleGrid.setBackground(Color.WHITE);
        JScrollPane gridScroll = new JScrollPane(scheduleGrid);
        gridScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        schedCard.add(gridScroll, BorderLayout.CENTER);

        tabs.addTab("All Appointments", listCard);
        tabs.addTab("Doctor Schedule Grid", schedCard);
        add(tabs, BorderLayout.CENTER);

        refreshData();
    }

    @Override
    public void refreshData() {
        loadAppointments();
        buildScheduleGrid();
    }

    private void loadAppointments() {
        tableModel.setRowCount(0);
        String st = (String) statusFilter.getSelectedItem();
        String df = dateFilterField.getText().trim();
        String doctorScopeId = (service.getCurrentRole() == Role.DOCTOR)
                ? service.getCurrentUser().getId() : null;
        for (Appointment a : service.getAllAppointments()) {
            if (doctorScopeId != null && !a.getDoctorId().equalsIgnoreCase(doctorScopeId)) continue;
            if (st != null && !"All".equals(st) && !a.getStatus().name().equals(st)) continue;
            if (!df.isEmpty() && !a.getDate().toString().equals(df)) continue;
            Patient p = service.findPatientById(a.getPatientId());
            Doctor d = service.findDoctorById(a.getDoctorId());
            var dept = service.findDepartmentById(a.getDepartmentId());
            tableModel.addRow(new Object[]{
                a.getId(), a.getDate(), a.getStartTime() + "-" + a.getEndTime(),
                p != null ? p.getName() : a.getPatientId(),
                d != null ? d.getName() : a.getDoctorId(),
                dept != null ? dept.getName() : a.getDepartmentId(),
                a.getStatus().name(), a.getNotes()
            });
        }
    }

    private void buildScheduleGrid() {
        scheduleGrid.removeAll();
        LocalDate date;
        try {
            date = LocalDate.parse(gridDateField.getText().trim());
        } catch (RuntimeException ex) {
            date = LocalDate.now();
            gridDateField.setText(date.toString());
        }
        List<Doctor> doctors = service.getActiveDoctors();
        int cols = Math.max(1, doctors.size() + 1);
        int rows = 10; // 08:00 to 17:00
        scheduleGrid.setLayout(new GridLayout(rows, cols, 6, 6));
        scheduleGrid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header Row
        scheduleGrid.add(headerCell("Time"));
        for (Doctor doc : doctors) {
            scheduleGrid.add(headerCell(doc.getName() + " (" + doc.getDepartment().getName() + ")"));
        }

        List<Appointment> dayAppts = service.getAllAppointments();
        LocalDate targetDate = date;
        for (int hour = 8; hour <= 16; hour++) {
            LocalTime hStart = LocalTime.of(hour, 0);
            LocalTime hEnd = LocalTime.of(hour + 1, 0);
            JLabel timeLbl = new JLabel(hStart.toString(), JLabel.CENTER);
            timeLbl.setFont(UiTheme.FONT_BOLD);
            timeLbl.setForeground(UiTheme.TEXT_SECONDARY);
            timeLbl.setOpaque(true);
            timeLbl.setBackground(UiTheme.BG_SUBTLE);
            timeLbl.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
            timeLbl.setPreferredSize(new Dimension(70, 52));
            scheduleGrid.add(timeLbl);

            for (Doctor doc : doctors) {
                Appointment match = null;
                for (Appointment a : dayAppts) {
                    if (a.getDoctorId().equalsIgnoreCase(doc.getId())
                            && a.getDate().equals(targetDate)
                            && a.getStatus() != AppointmentStatus.CANCELLED
                            && !a.getStartTime().isBefore(hStart)
                            && a.getStartTime().isBefore(hEnd)) {
                        match = a;
                        break;
                    }
                }
                JLabel cell = new JLabel("", JLabel.CENTER);
                cell.setOpaque(true);
                cell.setPreferredSize(new Dimension(170, 52));
                if (match != null) {
                    Patient p = service.findPatientById(match.getPatientId());
                    String pName = p != null ? p.getName() : match.getPatientId();
                    cell.setText("<html><div style='text-align:center'><b>" + pName + "</b><br/>"
                            + match.getStartTime() + " • " + match.getStatus() + "</div></html>");
                    cell.setFont(UiTheme.FONT_SMALL);
                    Color bg = match.getStatus() == AppointmentStatus.COMPLETED ? UiTheme.SUCCESS_BG
                            : match.getStatus() == AppointmentStatus.IN_PROGRESS ? UiTheme.PURPLE_BG
                            : match.getStatus() == AppointmentStatus.CHECKED_IN ? UiTheme.WARNING_BG
                            : UiTheme.INFO_BG;
                    cell.setBackground(bg);
                    cell.setBorder(BorderFactory.createLineBorder(UiTheme.PRIMARY, 1));
                } else {
                    boolean works = doc.getWorkingDays().contains(targetDate.getDayOfWeek())
                            && !hStart.isBefore(doc.getStartTime()) && hStart.isBefore(doc.getEndTime());
                    cell.setBackground(works ? Color.WHITE : new Color(241, 245, 249));
                    cell.setForeground(UiTheme.TEXT_MUTED);
                    cell.setFont(UiTheme.FONT_SMALL);
                    cell.setText(works ? "Available" : "Off Duty");
                    cell.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
                }
                scheduleGrid.add(cell);
            }
        }
        scheduleGrid.revalidate();
        scheduleGrid.repaint();
    }

    private JLabel headerCell(String text) {
        JLabel l = new JLabel(text, JLabel.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(Color.WHITE);
        l.setOpaque(true);
        l.setBackground(UiTheme.SIDEBAR_BG);
        l.setPreferredSize(new Dimension(170, 36));
        return l;
    }

    private Appointment getSelected() {
        int vr = table.getSelectedRow();
        if (vr < 0) return null;
        String id = tableModel.getValueAt(table.convertRowIndexToModel(vr), 0).toString();
        return service.getAppointmentById(id);
    }

    private void runTransition(java.util.function.Consumer<String> action, String okMsg) {
        Appointment a = getSelected();
        if (a == null) { ErrorBox.showWarning(this, "Selection Required", "Select an appointment first."); return; }
        try {
            action.accept(a.getId());
            refreshData();
            ErrorBox.showSuccess(this, okMsg);
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void checkInSelected() {
        Appointment a = getSelected();
        if (a == null) { ErrorBox.showWarning(this, "Selection Required", "Select an appointment first."); return; }
        Priority pri = (Priority) javax.swing.JOptionPane.showInputDialog(
                this, "Select queue priority for " + a.getId() + ":",
                "Patient Check-In", javax.swing.JOptionPane.QUESTION_MESSAGE,
                null, Priority.values(), Priority.NORMAL);
        if (pri == null) return;
        try {
            service.checkInAppointment(a.getId());
            QueueTicket ticket = service.addToQueue(a.getId(), pri);
            refreshData();
            ErrorBox.showSuccess(this, "Checked in! Queue Token issued: " + ticket.getTokenNumber() + " (" + pri + ")");
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void rescheduleSelected() {
        Appointment a = getSelected();
        if (a == null) { ErrorBox.showWarning(this, "Selection Required", "Select an appointment first."); return; }
        Doctor doc = service.findDoctorById(a.getDoctorId());
        if (doc == null) { ErrorBox.showError(this, "Doctor not found."); return; }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Reschedule " + a.getId(), JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(420, 230);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField dateF = new JTextField(a.getDate().toString());
        JComboBox<LocalTime> slotBox = new JComboBox<>();
        Runnable loadSlots = () -> {
            slotBox.removeAllItems();
            try {
                LocalDate d = LocalDate.parse(dateF.getText().trim());
                for (LocalTime t : service.getAvailableSlots(doc.getId(), d)) slotBox.addItem(t);
            } catch (RuntimeException ignored) { }
        };
        loadSlots.run();
        JButton refreshSlots = UiTheme.secondaryButton("Load Slots");
        refreshSlots.addActionListener(e -> loadSlots.run());
        dateF.getDocument().addDocumentListener((DepartmentPanel.SimpleDocumentListener) e -> {
            if (dateF.getText().trim().matches("\\d{4}-\\d{2}-\\d{2}")) {
                loadSlots.run();
            }
        });

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("New Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1; form.add(dateF, gbc);
        gbc.gridx = 2; form.add(refreshSlots, gbc);
        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("Available Slot:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; form.add(slotBox, gbc);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton save = UiTheme.primaryButton("Reschedule");
        save.addActionListener(e -> {
            try {
                LocalDate d = LocalDate.parse(dateF.getText().trim());
                LocalTime s = (LocalTime) slotBox.getSelectedItem();
                if (s == null) { ErrorBox.showWarning(dlg, "No Slot", "No available slot selected."); return; }
                service.rescheduleAppointment(a.getId(), d, s, s.plusMinutes(doc.getSlotDurationMinutes()));
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, "Appointment rescheduled.");
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        btns.add(save);
        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void openBookDialog() {
        List<Patient> patients = service.getActivePatients();
        List<Doctor> doctors = service.getActiveDoctors();
        if (patients.isEmpty() || doctors.isEmpty()) {
            ErrorBox.showWarning(this, "Missing Data", "Ensure at least one active patient and doctor exist.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Book New Appointment", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(490, 340);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 5, 6, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> patBox = new JComboBox<>();
        for (Patient p : patients) patBox.addItem(p.getId() + " - " + p.getName());
        JComboBox<String> docBox = new JComboBox<>();
        for (Doctor d : doctors) docBox.addItem(d.getId() + " - " + d.getName() + " (" + d.getDepartment().getName() + ")");
        JTextField dateF = new JTextField(LocalDate.now().toString());
        JComboBox<LocalTime> slotBox = new JComboBox<>();
        JTextField notesF = new JTextField();

        Runnable reloadSlots = () -> {
            slotBox.removeAllItems();
            int di = docBox.getSelectedIndex();
            if (di < 0) return;
            try {
                LocalDate dt = LocalDate.parse(dateF.getText().trim());
                Doctor d = doctors.get(di);
                for (LocalTime s : service.getAvailableSlots(d.getId(), dt)) slotBox.addItem(s);
            } catch (RuntimeException ignored) { }
        };
        docBox.addActionListener(e -> reloadSlots.run());
        dateF.getDocument().addDocumentListener((DepartmentPanel.SimpleDocumentListener) e -> {
            if (dateF.getText().trim().matches("\\d{4}-\\d{2}-\\d{2}")) {
                reloadSlots.run();
            }
        });
        JButton findSlotsBtn = UiTheme.secondaryButton("Find Slots");
        findSlotsBtn.addActionListener(e -> reloadSlots.run());
        reloadSlots.run();

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Patient:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1; form.add(patBox, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 0; form.add(new JLabel("Doctor:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1; form.add(docBox, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1; gbc.weightx = 0; form.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; form.add(dateF, gbc);
        gbc.gridx = 2; gbc.weightx = 0; form.add(findSlotsBtn, gbc);
        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("Available Time Slot:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1; form.add(slotBox, gbc);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 1; gbc.weightx = 0; form.add(new JLabel("Notes:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1; form.add(notesF, gbc);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btns.setBackground(UiTheme.BG_SUBTLE);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        JButton book = UiTheme.primaryButton("Confirm Booking");
        cancel.addActionListener(e -> dlg.dispose());
        book.addActionListener(e -> {
            try {
                Patient p = patients.get(patBox.getSelectedIndex());
                Doctor d = doctors.get(docBox.getSelectedIndex());
                LocalDate dt = LocalDate.parse(dateF.getText().trim());
                LocalTime s = (LocalTime) slotBox.getSelectedItem();
                if (s == null) {
                    ErrorBox.showWarning(dlg, "No Available Slot", "No free slot on that date (check doctor working days/hours).");
                    return;
                }
                Appointment a = service.bookAppointment(
                        p.getId(), d.getId(), d.getDepartment().getId(),
                        dt, s, s.plusMinutes(d.getSlotDurationMinutes()), notesF.getText().trim());
                refreshData();
                dlg.dispose();
                ErrorBox.showSuccess(this, "Appointment booked: " + a.getId());
            } catch (RuntimeException ex) {
                ErrorBox.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(book);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }
}
