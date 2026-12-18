package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.People.Patient;
import backend.model.People.Staff.Doctor;
import backend.model.QueueTicket;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.Priority;
import backend.model.enums.QueueStatus;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import backend.patterns.strategy.FifoStrategy;
import backend.patterns.strategy.PriorityFirstStrategy;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Live Patient Queue Panel (PDF p.5) demonstrating Strategy pattern (Priority First vs FIFO). */
public class QueuePanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;
    private final JLabel waitingVal = new JLabel("0");
    private final JLabel calledVal = new JLabel("0");
    private final JLabel consultVal = new JLabel("0");
    private final JLabel skippedVal = new JLabel("0");

    private final JComboBox<String> doctorFilter = new JComboBox<>();
    private final JComboBox<String> strategyBox = new JComboBox<>(new String[]{"Priority First", "FIFO (Arrival Order)"});
    private final DefaultTableModel tableModel;
    private final JTable table;

    public QueuePanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // KPI Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(UiTheme.createKpiCard("Waiting", waitingVal, new JLabel("In queue"), UiTheme.WARNING));
        kpiRow.add(UiTheme.createKpiCard("Called", calledVal, new JLabel("Awaiting entry"), UiTheme.INFO));
        kpiRow.add(UiTheme.createKpiCard("In Consultation", consultVal, new JLabel("Active visits"), UiTheme.PURPLE));
        kpiRow.add(UiTheme.createKpiCard("Skipped / No-Resp", skippedVal, new JLabel("Needs follow-up"), UiTheme.DANGER));
        add(kpiRow, BorderLayout.NORTH);

        JPanel card = UiTheme.createCard();

        JPanel toolbar = new JPanel(new BorderLayout(8, 6));
        toolbar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        left.add(UiTheme.sectionTitle("Patient Queue"));
        left.add(new JLabel("  Doctor:"));
        doctorFilter.setPreferredSize(new java.awt.Dimension(175, 28));
        doctorFilter.addActionListener(e -> loadQueueTable());
        left.add(doctorFilter);
        left.add(new JLabel(" Strategy:"));
        strategyBox.setPreferredSize(new java.awt.Dimension(145, 28));
        strategyBox.addActionListener(e -> {
            if (strategyBox.getSelectedIndex() == 0) service.setQueueStrategy(new PriorityFirstStrategy());
            else service.setQueueStrategy(new FifoStrategy());
            loadQueueTable();
        });
        left.add(strategyBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        right.add(refreshBtn);

        Role r = service.getCurrentRole();
        if (r == Role.ADMIN || r == Role.RECEPTIONIST) {
            JButton addBtn = UiTheme.primaryButton("+ Enqueue");
            addBtn.addActionListener(e -> enqueueCheckedIn());
            right.add(addBtn);
        }
        if (r == Role.ADMIN || r == Role.DOCTOR) {
            JButton callBtn = UiTheme.tealButton("Call Next");
            callBtn.addActionListener(e -> callNext());
            right.add(callBtn);
        }

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"Token", "Appt ID", "Patient", "Doctor", "Priority", "Check-In", "Wait", "Attempts", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        if (r == Role.ADMIN || r == Role.DOCTOR) {
            JButton startBtn = UiTheme.primaryButton("Start Consultation");
            JButton doneBtn = UiTheme.successButton("Complete Ticket");
            startBtn.addActionListener(e -> runAction(service::startQueueConsultation, "Consultation started."));
            doneBtn.addActionListener(e -> runAction(service::completeQueueTicket, "Queue ticket marked DONE."));
            actions.add(startBtn);
            actions.add(doneBtn);
        }
        JButton skipBtn = UiTheme.warningButton("No Response / Skip");
        JButton returnBtn = UiTheme.secondaryButton("Return to Queue");
        skipBtn.addActionListener(e -> runAction(service::handleQueueNoResponse, "Marked as skipped (no response)."));
        returnBtn.addActionListener(e -> runAction(service::returnToWaitingQueue, "Returned to waiting queue."));
        actions.add(skipBtn);
        actions.add(returnBtn);
        card.add(actions, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        String prev = (String) doctorFilter.getSelectedItem();
        doctorFilter.removeAllItems();
        if (service.getCurrentRole() == Role.DOCTOR) {
            Doctor me = service.findDoctorById(service.getCurrentUser().getId());
            if (me != null) {
                doctorFilter.addItem(me.getId() + " - " + me.getName());
            } else {
                doctorFilter.addItem(service.getCurrentUser().getId() + " - " + service.getCurrentUser().getName());
            }
            doctorFilter.setEnabled(false);
        } else {
            doctorFilter.addItem("All Doctors");
            for (Doctor d : service.getActiveDoctors()) {
                doctorFilter.addItem(d.getId() + " - " + d.getName());
            }
            doctorFilter.setEnabled(true);
            if (prev != null) doctorFilter.setSelectedItem(prev);
        }
        loadQueueTable();
    }

    private void loadQueueTable() {
        tableModel.setRowCount(0);
        String sel = (String) doctorFilter.getSelectedItem();
        String docFilterId = (sel != null && sel.contains(" - ")) ? sel.split(" - ")[0] : null;

        int waiting = 0, called = 0, consult = 0, skipped = 0;
        List<QueueTicket> orderedWaiting = service.getWaitingQueue(docFilterId);
        List<QueueTicket> all = service.getAllQueueTickets();

        for (QueueTicket t : orderedWaiting) {
            addRow(t);
            waiting++;
        }
        for (QueueTicket t : all) {
            if (docFilterId != null && !t.getDoctorId().equalsIgnoreCase(docFilterId)) continue;
            if (t.getStatus() == QueueStatus.WAITING) continue;
            if (t.getStatus() == QueueStatus.CALLED) called++;
            else if (t.getStatus() == QueueStatus.IN_CONSULTATION) consult++;
            else if (t.getStatus() == QueueStatus.SKIPPED) skipped++;
            addRow(t);
        }

        waitingVal.setText(String.valueOf(waiting));
        calledVal.setText(String.valueOf(called));
        consultVal.setText(String.valueOf(consult));
        skippedVal.setText(String.valueOf(skipped));
    }

    private void addRow(QueueTicket t) {
        Patient p = service.findPatientById(t.getPatientId());
        Doctor d = service.findDoctorById(t.getDoctorId());
        String waitStr = (t.getStatus() == QueueStatus.DONE || t.getStatus() == QueueStatus.CANCELLED)
                ? "—"
                : Math.max(0, Duration.between(t.getCheckInTime(), LocalTime.now()).toMinutes()) + " min";
        tableModel.addRow(new Object[]{
            t.getTokenNumber(), t.getAppointmentId(),
            p != null ? p.getName() : t.getPatientId(),
            d != null ? d.getName() : t.getDoctorId(),
            t.getPriority().name(),
            t.getCheckInTime().toString(),
            waitStr,
            t.getNoShowAttempts(),
            t.getStatus().name()
        });
    }

    private String getSelectedToken() {
        int vr = table.getSelectedRow();
        if (vr < 0) return null;
        return tableModel.getValueAt(table.convertRowIndexToModel(vr), 0).toString();
    }

    private void runAction(java.util.function.Consumer<String> action, String ok) {
        String token = getSelectedToken();
        if (token == null) { ErrorBox.showWarning(this, "Selection Required", "Select a queue ticket first."); return; }
        try {
            action.accept(token);
            refreshData();
            ErrorBox.showSuccess(this, ok);
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void callNext() {
        String sel = (String) doctorFilter.getSelectedItem();
        String docId = (sel != null && sel.contains(" - ")) ? sel.split(" - ")[0] : null;
        if (docId == null) {
            ErrorBox.showWarning(this, "Select Doctor Room",
                    "Please select a specific doctor room from the filter before calling the next patient.");
            return;
        }
        try {
            QueueTicket next = service.callNextPatient(docId);
            if (next == null) {
                ErrorBox.showWarning(this, "Queue Empty", "No patients currently waiting.");
                return;
            }
            refreshData();
            Patient p = service.findPatientById(next.getPatientId());
            ErrorBox.showSuccess(this, "Now calling: " + next.getTokenNumber()
                    + " — " + (p != null ? p.getName() : next.getPatientId())
                    + " (" + next.getPriority() + ")");
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void enqueueCheckedIn() {
        List<Appointment> candidates = service.getAllAppointments().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CHECKED_IN
                        && service.findQueueTicketByAppointment(a.getId()) == null)
                .toList();
        if (candidates.isEmpty()) {
            ErrorBox.showWarning(this, "No Candidates", "No checked-in appointments are awaiting queue tokens.");
            return;
        }
        String[] options = candidates.stream()
                .map(a -> a.getId() + " — " + a.getPatientId() + " (" + a.getDoctorId() + ")")
                .toArray(String[]::new);
        String chosen = (String) JOptionPane.showInputDialog(this, "Select checked-in appointment:",
                "Add to Queue", JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (chosen == null) return;
        String apptId = chosen.split(" — ")[0];
        Priority pri = (Priority) JOptionPane.showInputDialog(this, "Select priority:",
                "Priority", JOptionPane.QUESTION_MESSAGE, null, Priority.values(), Priority.NORMAL);
        if (pri == null) return;
        try {
            QueueTicket t = service.addToQueue(apptId, pri);
            refreshData();
            ErrorBox.showSuccess(this, "Issued queue token: " + t.getTokenNumber());
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }
}
