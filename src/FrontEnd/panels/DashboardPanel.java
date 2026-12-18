package FrontEnd.panels;

import FrontEnd.util.UiTheme;
import backend.model.ActivityLogEntry;
import backend.model.Appointment;
import backend.model.Medication;
import backend.model.People.Staff.Doctor;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.QueueStatus;
import backend.model.enums.Role;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Live Operations Dashboard modeled after the CareFlow Overview mockup. */
public class DashboardPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;

    private final JLabel patientsVal = new JLabel("0");
    private final JLabel patientsSub = new JLabel("Registered active patients");
    private final JLabel apptVal = new JLabel("0");
    private final JLabel apptSub = new JLabel("Scheduled for today");
    private final JLabel queueVal = new JLabel("0");
    private final JLabel queueSub = new JLabel("Currently waiting");
    private final JLabel revVal = new JLabel("EGP 0");
    private final JLabel revSub = new JLabel("Total collected");

    private final WeeklyChartPanel chartPanel = new WeeklyChartPanel();
    private final JPanel activityListPanel = new JPanel();
    private final DefaultTableModel scheduleModel;
    private final JLabel lowStockBanner = new JLabel();

    public DashboardPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(14, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Top KPI Row + Low Stock Banner
        JPanel topWrapper = new JPanel(new BorderLayout(0, 10));
        topWrapper.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(UiTheme.createKpiCard("Active Patients", patientsVal, patientsSub, UiTheme.TEAL));
        kpiGrid.add(UiTheme.createKpiCard("Appointments Today", apptVal, apptSub, UiTheme.INFO));
        kpiGrid.add(UiTheme.createKpiCard("Waiting Queue", queueVal, queueSub, UiTheme.WARNING));
        kpiGrid.add(UiTheme.createKpiCard("Collected Revenue", revVal, revSub, UiTheme.PURPLE));

        lowStockBanner.setFont(new Font("SansSerif", Font.BOLD, 12));
        lowStockBanner.setForeground(new Color(146, 64, 14));
        lowStockBanner.setOpaque(true);
        lowStockBanner.setBackground(UiTheme.WARNING_BG);
        lowStockBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(252, 211, 77), 1),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));

        topWrapper.add(kpiGrid, BorderLayout.CENTER);
        topWrapper.add(lowStockBanner, BorderLayout.SOUTH);
        add(topWrapper, BorderLayout.NORTH);

        // Middle Row: Weekly Chart (left) + Recent Activity (right)
        JPanel middle = new JPanel(new BorderLayout(14, 0));
        middle.setOpaque(false);

        JPanel chartCard = UiTheme.createCard();
        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setOpaque(false);
        JPanel chartTitleStack = new JPanel();
        chartTitleStack.setLayout(new BoxLayout(chartTitleStack, BoxLayout.Y_AXIS));
        chartTitleStack.setOpaque(false);
        chartTitleStack.add(UiTheme.sectionTitle("Appointments Overview"));
        chartTitleStack.add(UiTheme.mutedLabel("Weekly visits vs. completed consultations (real system data)"));
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        chartHeader.add(chartTitleStack, BorderLayout.WEST);
        chartHeader.add(refreshBtn, BorderLayout.EAST);
        chartCard.add(chartHeader, BorderLayout.NORTH);
        chartCard.add(chartPanel, BorderLayout.CENTER);

        JPanel activityCard = UiTheme.createCard();
        activityCard.setPreferredSize(new Dimension(320, 0));
        activityCard.add(UiTheme.sectionTitle("Recent Activity"), BorderLayout.NORTH);
        activityListPanel.setLayout(new BoxLayout(activityListPanel, BoxLayout.Y_AXIS));
        activityListPanel.setBackground(Color.WHITE);
        JScrollPane actScroll = new JScrollPane(activityListPanel);
        actScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        actScroll.setBorder(null);
        actScroll.getViewport().setBackground(Color.WHITE);
        activityCard.add(actScroll, BorderLayout.CENTER);

        middle.add(chartCard, BorderLayout.CENTER);
        middle.add(activityCard, BorderLayout.EAST);

        // Bottom Row: Today's Schedule Table
        JPanel scheduleCard = UiTheme.createCard();
        scheduleCard.setPreferredSize(new Dimension(0, 210));
        scheduleCard.add(UiTheme.sectionTitle("Today's Schedule"), BorderLayout.NORTH);

        String[] cols = {"Time", "Doctor", "Patient", "Department", "Status"};
        scheduleModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable scheduleTable = new JTable(scheduleModel);
        UiTheme.styleTable(scheduleTable);
        scheduleTable.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        JScrollPane schedScroll = new JScrollPane(scheduleTable);
        schedScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scheduleCard.add(schedScroll, BorderLayout.CENTER);

        JPanel centerStack = new JPanel(new BorderLayout(0, 14));
        centerStack.setOpaque(false);
        centerStack.add(middle, BorderLayout.CENTER);
        centerStack.add(scheduleCard, BorderLayout.SOUTH);
        add(centerStack, BorderLayout.CENTER);

        refreshData();
    }

    @Override
    public void refreshData() {
        // Patients KPI
        int activePatients = service.getActivePatients().size();
        int totalPatients = service.getAllPatients().size();
        patientsVal.setText(String.valueOf(activePatients));
        patientsSub.setText(totalPatients + " total registered");

        // Appointments KPI (respect role permissions)
        LocalDate today = LocalDate.now();
        Role role = service.getCurrentRole();
        int[] totalByDay = new int[7];
        int[] completedByDay = new int[7];
        scheduleModel.setRowCount(0);

        if (role != Role.PHARMACIST) {
            List<Appointment> allAppts = service.getAllAppointments();
            int todayCount = 0;
            int todayCancelled = 0;
            int awaitingCheckIn = 0;
            int completedAll = 0;
            String myDocId = (role == Role.DOCTOR) ? service.getCurrentUser().getId() : null;
            for (Appointment a : allAppts) {
                if (myDocId != null && !a.getDoctorId().equalsIgnoreCase(myDocId)) {
                    continue;
                }
                int idx = a.getDate().getDayOfWeek().getValue() - 1; // Mon=0..Sun=6
                totalByDay[idx]++;
                if (a.getStatus() == AppointmentStatus.COMPLETED) {
                    completedByDay[idx]++;
                    completedAll++;
                }
                if (a.getDate().equals(today)) {
                    if (a.getStatus() == AppointmentStatus.CANCELLED
                            || a.getStatus() == AppointmentStatus.NO_SHOW) {
                        todayCancelled++;
                    } else {
                        todayCount++;
                        if (a.getStatus() == AppointmentStatus.BOOKED) awaitingCheckIn++;
                    }
                    Doctor doc = service.findDoctorById(a.getDoctorId());
                    var pat = service.findPatientById(a.getPatientId());
                    var dept = service.findDepartmentById(a.getDepartmentId());
                    scheduleModel.addRow(new Object[]{
                        a.getStartTime().toString() + " - " + a.getEndTime().toString(),
                        doc != null ? doc.getName() : a.getDoctorId(),
                        pat != null ? pat.getName() : a.getPatientId(),
                        dept != null ? dept.getName() : a.getDepartmentId(),
                        a.getStatus().name()
                    });
                }
            }
            apptVal.setText(String.valueOf(todayCount));
            apptSub.setText(awaitingCheckIn + " awaiting check-in • " + todayCancelled + " cancelled/no-show");
        } else {
            apptVal.setText("—");
            apptSub.setText("Restricted for Pharmacist");
        }
        chartPanel.setData(totalByDay, completedByDay);

        // Queue KPI
        if (role == Role.ADMIN || role == Role.RECEPTIONIST || role == Role.DOCTOR) {
            String myDocId = (role == Role.DOCTOR) ? service.getCurrentUser().getId() : null;
            long waiting = service.getAllQueueTickets().stream()
                    .filter(t -> (myDocId == null || t.getDoctorId().equalsIgnoreCase(myDocId))
                            && t.getStatus() == QueueStatus.WAITING).count();
            long inConsult = service.getAllQueueTickets().stream()
                    .filter(t -> (myDocId == null || t.getDoctorId().equalsIgnoreCase(myDocId))
                            && t.getStatus() == QueueStatus.IN_CONSULTATION).count();
            queueVal.setText(String.valueOf(waiting));
            queueSub.setText(inConsult + " in consultation right now");
        } else {
            queueVal.setText("—");
            queueSub.setText("See authorized module");
        }

        // Revenue KPI
        double rev = service.getTotalCollectedRevenue();
        double pending = service.getTotalPendingBalance();
        revVal.setText(String.format("EGP %,.0f", rev));
        revSub.setText(String.format("EGP %,.0f unpaid balance", pending));

        // Low stock banner
        List<Medication> lowStock = service.getLowStockMedications();
        if (lowStock.isEmpty()) {
            lowStockBanner.setVisible(false);
        } else {
            StringBuilder sb = new StringBuilder("  Low/Out of Stock Alert (")
                    .append(lowStock.size()).append("): ");
            for (int i = 0; i < Math.min(4, lowStock.size()); i++) {
                if (i > 0) sb.append(", ");
                Medication m = lowStock.get(i);
                sb.append(m.getName()).append(" (").append(m.getStock()).append(")");
            }
            if (lowStock.size() > 4) sb.append(" ...");
            lowStockBanner.setText(sb.toString());
            lowStockBanner.setVisible(true);
        }

        // Recent Activity feed
        activityListPanel.removeAll();
        List<ActivityLogEntry> logs = service.getRecentActivities();
        if (logs.isEmpty()) {
            activityListPanel.add(UiTheme.mutedLabel("No activity recorded yet."));
        } else {
            int limit = Math.min(10, logs.size());
            for (int i = 0; i < limit; i++) {
                ActivityLogEntry entry = logs.get(i);
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                        BorderFactory.createEmptyBorder(7, 2, 7, 2)
                ));
                JLabel dot = new JLabel("●");
                dot.setFont(new Font("SansSerif", Font.BOLD, 12));
                dot.setForeground(colorForCategory(entry.getCategory()));
                JPanel text = new JPanel();
                text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
                text.setOpaque(false);
                JLabel msg = new JLabel("<html><body style='width:225px'>" + entry.getMessage() + "</body></html>");
                msg.setFont(new Font("SansSerif", Font.PLAIN, 12));
                msg.setForeground(UiTheme.TEXT_PRIMARY);
                JLabel time = new JLabel(entry.getFormattedTime() + "  •  " + entry.getActor());
                time.setFont(new Font("SansSerif", Font.PLAIN, 10));
                time.setForeground(UiTheme.TEXT_MUTED);
                text.add(msg);
                text.add(time);

                row.add(dot, BorderLayout.WEST);
                row.add(text, BorderLayout.CENTER);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
                activityListPanel.add(row);
            }
            activityListPanel.add(Box.createVerticalGlue());
        }
        activityListPanel.revalidate();
        activityListPanel.repaint();
    }

    private Color colorForCategory(String cat) {
        if (cat == null) return UiTheme.INFO;
        switch (cat.toUpperCase()) {
            case "PATIENT": return UiTheme.TEAL;
            case "APPOINTMENT": return UiTheme.PRIMARY;
            case "QUEUE": return UiTheme.WARNING;
            case "PHARMACY": return UiTheme.SUCCESS;
            case "BILLING": return UiTheme.PURPLE;
            case "CONSULTATION": return UiTheme.INFO;
            default: return UiTheme.TEXT_SECONDARY;
        }
    }

    /** Simple Java 2D stacked/grouped bar chart for Mon-Sun appointments. */
    private static class WeeklyChartPanel extends JPanel {
        private int[] totals = new int[7];
        private int[] completed = new int[7];
        private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

        WeeklyChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(480, 220));
        }

        void setData(int[] totals, int[] completed) {
            this.totals = totals;
            this.completed = completed;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int padL = 36, padR = 20, padT = 26, padB = 34;
            int chartW = Math.max(100, w - padL - padR);
            int chartH = Math.max(60, h - padT - padB);

            int maxVal = 2;
            for (int v : totals) maxVal = Math.max(maxVal, v);

            // Grid lines
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            for (int i = 0; i <= 4; i++) {
                int y = padT + chartH - (chartH * i / 4);
                g2.setColor(new Color(235, 240, 246));
                g2.drawLine(padL, y, w - padR, y);
                g2.setColor(UiTheme.TEXT_MUTED);
                int label = (int) Math.round(maxVal * i / 4.0);
                g2.drawString(String.valueOf(label), 8, y + 4);
            }

            // Legend
            g2.setColor(new Color(37, 99, 235));
            g2.fillRoundRect(w - 210, 4, 10, 10, 3, 3);
            g2.setColor(UiTheme.TEXT_SECONDARY);
            g2.drawString("Total Visits", w - 196, 13);
            g2.setColor(new Color(56, 189, 248));
            g2.fillRoundRect(w - 110, 4, 10, 10, 3, 3);
            g2.setColor(UiTheme.TEXT_SECONDARY);
            g2.drawString("Completed", w - 96, 13);

            // Bars
            int slotW = chartW / 7;
            int barW = Math.max(10, Math.min(24, slotW / 3));
            for (int i = 0; i < 7; i++) {
                int cx = padL + slotW * i + slotW / 2;
                int totalH = (int) Math.round((totals[i] / (double) maxVal) * chartH);
                int compH = (int) Math.round((completed[i] / (double) maxVal) * chartH);

                g2.setColor(new Color(37, 99, 235));
                g2.fillRoundRect(cx - barW - 2, padT + chartH - totalH, barW, Math.max(totalH, 2), 6, 6);

                g2.setColor(new Color(56, 189, 248));
                g2.fillRoundRect(cx + 2, padT + chartH - compH, barW, Math.max(compH, 2), 6, 6);

                g2.setColor(i == LocalDate.now().getDayOfWeek().getValue() - 1
                        ? UiTheme.PRIMARY : UiTheme.TEXT_SECONDARY);
                g2.setFont(new Font("SansSerif", i == LocalDate.now().getDayOfWeek().getValue() - 1
                        ? Font.BOLD : Font.PLAIN, 11));
                g2.drawString(DAYS[i], cx - 12, h - 12);
            }
            g2.dispose();
        }
    }
}
