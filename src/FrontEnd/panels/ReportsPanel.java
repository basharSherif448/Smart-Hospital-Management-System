package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.Department;
import backend.model.Invoices.Invoice;
import backend.model.Medication;
import backend.model.Payment;
import backend.model.People.Staff.Doctor;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.InvoiceState;
import backend.model.enums.StockStatus;
import backend.patterns.proxy.HospitalService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Hospital & Financial Analytics Reports Panel with CSV export. */
public class ReportsPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;

    private final JLabel revVal = new JLabel("EGP 0");
    private final JLabel unpaidVal = new JLabel("EGP 0");
    private final JLabel completedVal = new JLabel("0");
    private final JLabel lowStockVal = new JLabel("0");

    private final DefaultTableModel billingModel;
    private final DefaultTableModel deptModel;
    private final DefaultTableModel doctorModel;
    private final DefaultTableModel stockModel;

    public ReportsPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Header KPI cards
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(UiTheme.createKpiCard("Collected Revenue", revVal, new JLabel("All non-cancelled invoices"), UiTheme.SUCCESS));
        kpis.add(UiTheme.createKpiCard("Outstanding Balance", unpaidVal, new JLabel("Unpaid & partial"), UiTheme.DANGER));
        kpis.add(UiTheme.createKpiCard("Completed Visits", completedVal, new JLabel("Finished consultations"), UiTheme.PRIMARY));
        kpis.add(UiTheme.createKpiCard("Low / Out Stock", lowStockVal, new JLabel("Needs pharmacy reorder"), UiTheme.WARNING));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bar.setOpaque(false);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh Reports");
        refreshBtn.addActionListener(e -> refreshData());
        JButton exportBtn = UiTheme.tealButton("Export Summary CSV");
        exportBtn.addActionListener(e -> exportReportCsv());
        bar.add(refreshBtn);
        bar.add(exportBtn);

        top.add(kpis, BorderLayout.CENTER);
        top.add(bar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);

        billingModel = new DefaultTableModel(new String[]{"Metric / Category", "Count", "Amount (EGP)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable bt = new JTable(billingModel);
        UiTheme.styleTable(bt);
        tabs.addTab("Billing & Revenue", wrapCard("Revenue & Payment Method Breakdown", bt));

        deptModel = new DefaultTableModel(new String[]{"Department", "Doctors", "Total Appointments", "Completed", "Cancelled"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable dt = new JTable(deptModel);
        UiTheme.styleTable(dt);
        tabs.addTab("Department Activity", wrapCard("Appointments by Department", dt));

        doctorModel = new DefaultTableModel(new String[]{"Doctor", "Department", "Fee (EGP)", "Total Appts", "Completed", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable doct = new JTable(doctorModel);
        UiTheme.styleTable(doct);
        doct.getColumnModel().getColumn(5).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        tabs.addTab("Doctor Workload", wrapCard("Doctor Consultation Summary", doct));

        stockModel = new DefaultTableModel(new String[]{"Medication ID", "Name", "Category", "Stock", "Reorder Level", "Unit Price", "Inventory Value", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable st = new JTable(stockModel);
        UiTheme.styleTable(st);
        st.getColumnModel().getColumn(7).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        tabs.addTab("Pharmacy Inventory", wrapCard("Medication Stock & Valuation", st));

        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel wrapCard(String title, JTable tbl) {
        JPanel c = UiTheme.createCard();
        c.add(UiTheme.sectionTitle(title), BorderLayout.NORTH);
        c.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return c;
    }

    @Override
    public void refreshData() {
        List<Invoice> invoices = service.getAllInvoices();
        List<Payment> payments = service.getAllPayments();
        List<Appointment> appts = service.getAllAppointments();
        List<Medication> meds = service.getAllMedications();

        double collected = service.getTotalCollectedRevenue();
        double pending = service.getTotalPendingBalance();
        long completedAppts = appts.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
        long lowMeds = meds.stream().filter(m -> m.getStockStatus() != StockStatus.IN_STOCK).count();

        revVal.setText(String.format("EGP %,.0f", collected));
        unpaidVal.setText(String.format("EGP %,.0f", pending));
        completedVal.setText(String.valueOf(completedAppts));
        lowStockVal.setText(String.valueOf(lowMeds));

        // Billing breakdown
        billingModel.setRowCount(0);
        for (InvoiceState state : InvoiceState.values()) {
            long cnt = invoices.stream().filter(i -> i.getState() == state).count();
            double sum = invoices.stream().filter(i -> i.getState() == state).mapToDouble(Invoice::getTotal).sum();
            billingModel.addRow(new Object[]{"Invoices — " + state.name(), cnt, String.format("%.2f", sum)});
        }
        Map<String, double[]> byMethod = new LinkedHashMap<>();
        for (Payment p : payments) {
            byMethod.computeIfAbsent(p.getMethod(), k -> new double[2]);
            byMethod.get(p.getMethod())[0]++;
            byMethod.get(p.getMethod())[1] += p.getAmount();
        }
        for (var e : byMethod.entrySet()) {
            billingModel.addRow(new Object[]{"Payments — " + e.getKey(), (int) e.getValue()[0], String.format("%.2f", e.getValue()[1])});
        }

        // Department activity
        deptModel.setRowCount(0);
        for (Department d : service.getAllDepartments()) {
            long tot = appts.stream().filter(a -> a.getDepartmentId().equalsIgnoreCase(d.getId())).count();
            long comp = appts.stream().filter(a -> a.getDepartmentId().equalsIgnoreCase(d.getId()) && a.getStatus() == AppointmentStatus.COMPLETED).count();
            long canc = appts.stream().filter(a -> a.getDepartmentId().equalsIgnoreCase(d.getId()) && a.getStatus() == AppointmentStatus.CANCELLED).count();
            deptModel.addRow(new Object[]{d.getName(), d.getDoctorCount(), tot, comp, canc});
        }

        // Doctor workload
        doctorModel.setRowCount(0);
        for (Doctor doc : service.getAllDoctors()) {
            long tot = appts.stream().filter(a -> a.getDoctorId().equalsIgnoreCase(doc.getId())).count();
            long comp = appts.stream().filter(a -> a.getDoctorId().equalsIgnoreCase(doc.getId()) && a.getStatus() == AppointmentStatus.COMPLETED).count();
            doctorModel.addRow(new Object[]{doc.getName(), doc.getDepartment().getName(),
                String.format("%.2f", doc.getConsultationFee()), tot, comp, doc.isActive() ? "ACTIVE" : "INACTIVE"});
        }

        // Stock report
        stockModel.setRowCount(0);
        for (Medication m : meds) {
            stockModel.addRow(new Object[]{m.getId(), m.getName(), m.getCategory(), m.getStock(),
                m.getReorderLevel(), String.format("%.2f", m.getUnitPrice()),
                String.format("%.2f", m.getStock() * m.getUnitPrice()), m.getStockStatus().name()});
        }
    }

    private void exportReportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("careflow_report_" + LocalDate.now() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File out = chooser.getSelectedFile();
        StringBuilder sb = new StringBuilder();
        sb.append("CareFlow Hospital Summary Report,").append(LocalDate.now()).append("\n");
        sb.append("Collected Revenue,").append(service.getTotalCollectedRevenue()).append("\n");
        sb.append("Outstanding Balance,").append(service.getTotalPendingBalance()).append("\n");
        sb.append("Active Patients,").append(service.getActivePatients().size()).append("\n");
        sb.append("Active Doctors,").append(service.getActiveDoctors().size()).append("\n");
        sb.append("Total Appointments,").append(service.getAllAppointments().size()).append("\n");
        sb.append("Low/Out-of-Stock Medications,").append(service.getLowStockMedications().size()).append("\n\n");
        sb.append("Department,Doctors,Total Appointments,Completed,Cancelled\n");
        for (int r = 0; r < deptModel.getRowCount(); r++) {
            for (int c = 0; c < deptModel.getColumnCount(); c++) {
                if (c > 0) sb.append(',');
                sb.append(deptModel.getValueAt(r, c));
            }
            sb.append('\n');
        }
        try {
            Files.writeString(out.toPath(), sb.toString(), StandardCharsets.UTF_8);
            ErrorBox.showSuccess(this, "Report exported to:\n" + out.getAbsolutePath());
        } catch (IOException ex) {
            ErrorBox.showError(this, "Export failed: " + ex.getMessage());
        }
    }
}
