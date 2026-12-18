package FrontEnd.panels;

import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.model.Appointment;
import backend.model.MedicalRecord;
import backend.model.Medication;
import backend.model.People.Patient;
import backend.model.People.Staff.Doctor;
import backend.model.Prescription;
import backend.model.QueueTicket;
import backend.model.TestRequest;
import backend.model.enums.AppointmentStatus;
import backend.model.enums.QueueStatus;
import backend.model.enums.Role;
import backend.patterns.builder.PrescriptionBuilder;
import backend.patterns.proxy.HospitalService;
import backend.util.AllergyChecker;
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
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Medical Consultation Workspace modeled after PDF p.6 mockup. */
public class ConsultationsPanel extends JPanel implements RefreshablePanel {
    private final HospitalService service;

    private final JComboBox<String> patientBox = new JComboBox<>();
    private final JComboBox<String> doctorBox = new JComboBox<>();
    private final JComboBox<String> appointmentBox = new JComboBox<>();
    private final JComboBox<String> recordBox = new JComboBox<>();

    private final JLabel patientHeader = new JLabel("Select a patient to begin consultation");
    private final JLabel allergyBadge = new JLabel("Allergies: —");
    private final DefaultTableModel historyModel;

    // Vitals & Clinical
    private final JTextField bpField = new JTextField("");
    private final JTextField hrField = new JTextField("");
    private final JTextField tempField = new JTextField("");
    private final JTextField o2Field = new JTextField("");
    private final JTextArea symptomsArea = new JTextArea(3, 30);
    private final JTextArea diagnosisArea = new JTextArea(3, 30);
    private final JTextArea notesArea = new JTextArea(4, 30);

    // Tests
    private final DefaultTableModel testsModel;
    private final JTable testsTable;
    private final JTextField testNameField = new JTextField(16);
    private final JTextField testInstField = new JTextField(18);

    // Prescriptions
    private final DefaultTableModel rxDraftModel;
    private final JComboBox<String> medBox = new JComboBox<>();
    private final JTextField dosageField = new JTextField("500mg", 8);
    private final JTextField freqField = new JTextField("Twice daily", 10);
    private final JTextField daysField = new JTextField("5", 4);
    private final JTextField qtyField = new JTextField("10", 4);
    private final JTextField rxInstField = new JTextField("After meals", 12);
    private final JTextField rxNotesField = new JTextField(20);
    private final DefaultTableModel patientRxModel;

    private List<Patient> patientsList;
    private List<Doctor> doctorsList;
    private List<Medication> medsList;

    public ConsultationsPanel(HospitalService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Top selection banner
        JPanel topCard = UiTheme.createCard();
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        patientHeader.setFont(UiTheme.FONT_SECTION);
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topRight.setOpaque(false);
        JButton saveRecordBtn = UiTheme.primaryButton("Save Consultation");
        saveRecordBtn.addActionListener(e -> saveConsultation());
        JButton completeVisitBtn = UiTheme.successButton("Complete Visit");
        completeVisitBtn.addActionListener(e -> completeVisit());
        topRight.add(saveRecordBtn);
        topRight.add(completeVisitBtn);
        headerRow.add(patientHeader, BorderLayout.WEST);
        headerRow.add(topRight, BorderLayout.EAST);

        JPanel selectors = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        selectors.setOpaque(false);
        selectors.add(new JLabel("Patient:"));
        patientBox.setPreferredSize(new Dimension(210, 28));
        patientBox.addActionListener(e -> onPatientSelected());
        selectors.add(patientBox);

        selectors.add(new JLabel("  Doctor:"));
        doctorBox.setPreferredSize(new Dimension(210, 28));
        doctorBox.addActionListener(e -> onPatientSelected());
        selectors.add(doctorBox);

        selectors.add(new JLabel("  Appointment:"));
        appointmentBox.setPreferredSize(new Dimension(240, 28));
        selectors.add(appointmentBox);

        topCard.add(headerRow, BorderLayout.NORTH);
        topCard.add(selectors, BorderLayout.CENTER);
        add(topCard, BorderLayout.NORTH);

        // Left: Patient Summary + History
        JPanel summaryCard = UiTheme.createCard();
        summaryCard.setPreferredSize(new Dimension(280, 0));
        JPanel sumTop = new JPanel();
        sumTop.setLayout(new BoxLayout(sumTop, BoxLayout.Y_AXIS));
        sumTop.setOpaque(false);
        JLabel sumTitle = UiTheme.sectionTitle("Patient Summary");
        sumTitle.setAlignmentX(LEFT_ALIGNMENT);
        sumTop.add(sumTitle);
        sumTop.add(Box.createVerticalStrut(8));
        allergyBadge.setOpaque(true);
        allergyBadge.setBackground(UiTheme.DANGER_BG);
        allergyBadge.setForeground(new Color(185, 28, 28));
        allergyBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        allergyBadge.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        allergyBadge.setAlignmentX(LEFT_ALIGNMENT);
        sumTop.add(allergyBadge);
        sumTop.add(Box.createVerticalStrut(10));
        JLabel loadLbl = new JLabel("Load Existing Record:");
        loadLbl.setAlignmentX(LEFT_ALIGNMENT);
        sumTop.add(loadLbl);
        recordBox.setAlignmentX(LEFT_ALIGNMENT);
        recordBox.addActionListener(e -> loadSelectedRecord());
        sumTop.add(recordBox);
        summaryCard.add(sumTop, BorderLayout.NORTH);

        historyModel = new DefaultTableModel(new String[]{"Record", "Date", "Diagnosis"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable histTable = new JTable(historyModel);
        UiTheme.styleTable(histTable);
        summaryCard.add(new JScrollPane(histTable), BorderLayout.CENTER);

        // Center: Tabs (Vitals/Diagnosis, Tests, Prescriptions)
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);

        // Tab 1: Vitals + Diagnosis + Notes
        JPanel vitalsCard = UiTheme.createCard();
        JPanel vGrid = new JPanel(new GridLayout(2, 2, 12, 10));
        vGrid.setOpaque(false);
        bpField.setToolTipText("Format SYS/DIA, e.g. 120/80 (systolic 50-260, diastolic 30-160, sys > dia)");
        hrField.setToolTipText("Valid range: 30 - 250 bpm");
        tempField.setToolTipText("Valid range: 30.0 - 45.0 °C");
        o2Field.setToolTipText("Valid range: 50 - 100 %");
        vGrid.add(vitalBox("Blood Pressure (mmHg, SYS/DIA)", bpField));
        vGrid.add(vitalBox("Heart Rate (30-250 bpm)", hrField));
        vGrid.add(vitalBox("Temperature (30.0-45.0 °C)", tempField));
        vGrid.add(vitalBox("Oxygen Saturation (50-100%)", o2Field));

        JPanel clinicalForm = new JPanel(new GridBagLayout());
        clinicalForm.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        gbc.gridx = 0; gbc.gridy = 0; clinicalForm.add(new JLabel("Symptoms:"), gbc);
        gbc.gridy = 1; gbc.weighty = 0.3; clinicalForm.add(new JScrollPane(symptomsArea), gbc);
        gbc.gridy = 2; gbc.weighty = 0; clinicalForm.add(new JLabel("Diagnosis:"), gbc);
        gbc.gridy = 3; gbc.weighty = 0.3; clinicalForm.add(new JScrollPane(diagnosisArea), gbc);
        gbc.gridy = 4; gbc.weighty = 0; clinicalForm.add(new JLabel("Clinical Notes:"), gbc);
        gbc.gridy = 5; gbc.weighty = 0.4; clinicalForm.add(new JScrollPane(notesArea), gbc);

        vitalsCard.add(vGrid, BorderLayout.NORTH);
        vitalsCard.add(clinicalForm, BorderLayout.CENTER);
        tabs.addTab("Vitals & Diagnosis", vitalsCard);

        // Tab 2: Diagnostic Test Requests
        JPanel testCard = UiTheme.createCard();
        JPanel reqRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        reqRow.setOpaque(false);
        reqRow.add(new JLabel("Test:")); reqRow.add(testNameField);
        reqRow.add(new JLabel("Instructions:")); reqRow.add(testInstField);
        JButton reqBtn = UiTheme.primaryButton("+ Request Test");
        reqBtn.addActionListener(e -> requestTest());
        reqRow.add(reqBtn);
        testCard.add(reqRow, BorderLayout.NORTH);

        testsModel = new DefaultTableModel(new String[]{"Test ID", "Record", "Test Name", "Instructions", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        testsTable = new JTable(testsModel);
        UiTheme.styleTable(testsTable);
        testsTable.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        testCard.add(new JScrollPane(testsTable), BorderLayout.CENTER);

        JPanel testBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        testBtns.setOpaque(false);
        JButton compTest = UiTheme.successButton("Mark Completed");
        JButton cancTest = UiTheme.dangerButton("Cancel Test");
        compTest.addActionListener(e -> updateTest(true));
        cancTest.addActionListener(e -> updateTest(false));
        testBtns.add(compTest); testBtns.add(cancTest);
        testCard.add(testBtns, BorderLayout.SOUTH);
        tabs.addTab("Test Requests", testCard);

        // Tab 3: Create Prescription (PrescriptionBuilder)
        JPanel rxCard = UiTheme.createCard();
        JPanel rxAddRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        rxAddRow.setOpaque(false);
        rxAddRow.add(new JLabel("Med:")); rxAddRow.add(medBox);
        rxAddRow.add(new JLabel("Dosage:")); rxAddRow.add(dosageField);
        rxAddRow.add(new JLabel("Freq:")); rxAddRow.add(freqField);
        rxAddRow.add(new JLabel("Days:")); rxAddRow.add(daysField);
        rxAddRow.add(new JLabel("Qty:")); rxAddRow.add(qtyField);
        rxAddRow.add(new JLabel("Instr:")); rxAddRow.add(rxInstField);
        JButton addLineBtn = UiTheme.secondaryButton("+ Add Line");
        rxCard.add(rxAddRow, BorderLayout.NORTH);

        rxDraftModel = new DefaultTableModel(
                new String[]{"Med ID", "Medication", "Dosage", "Frequency", "Days", "Qty", "Instructions"}, 0);
        JTable rxDraftTable = new JTable(rxDraftModel);
        UiTheme.styleTable(rxDraftTable);
        rxAddRow.add(addLineBtn);
        addLineBtn.addActionListener(e -> addDraftLine());

        JPanel rxCenter = new JPanel(new GridLayout(2, 1, 0, 10));
        rxCenter.setOpaque(false);
        rxCenter.add(new JScrollPane(rxDraftTable));

        patientRxModel = new DefaultTableModel(new String[]{"RX ID", "Date", "Items", "Notes", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable patientRxTable = new JTable(patientRxModel);
        UiTheme.styleTable(patientRxTable);
        patientRxTable.getColumnModel().getColumn(4).setCellRenderer(UiTheme.createStatusBadgeRenderer());
        JPanel rxHistWrap = new JPanel(new BorderLayout(4, 4));
        rxHistWrap.setOpaque(false);
        rxHistWrap.add(UiTheme.mutedLabel("Patient's Existing Prescriptions"), BorderLayout.NORTH);
        rxHistWrap.add(new JScrollPane(patientRxTable), BorderLayout.CENTER);
        rxCenter.add(rxHistWrap);
        rxCard.add(rxCenter, BorderLayout.CENTER);

        JPanel rxFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        rxFoot.setOpaque(false);
        rxFoot.add(new JLabel("Rx Notes:")); rxFoot.add(rxNotesField);
        JButton clearDraftBtn = UiTheme.secondaryButton("Clear Draft");
        clearDraftBtn.addActionListener(e -> rxDraftModel.setRowCount(0));
        JButton issueRxBtn = UiTheme.tealButton("Issue Prescription");
        issueRxBtn.addActionListener(e -> issuePrescription());
        rxFoot.add(clearDraftBtn);
        rxFoot.add(issueRxBtn);
        rxCard.add(rxFoot, BorderLayout.SOUTH);
        tabs.addTab("Prescription Builder", rxCard);

        add(summaryCard, BorderLayout.WEST);
        add(tabs, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel vitalBox(String title, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(UiTheme.BG_SUBTLE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel l = UiTheme.mutedLabel(title);
        field.setFont(new Font("SansSerif", Font.BOLD, 16));
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refreshData() {
        patientsList = service.getAllPatients();
        doctorsList = service.getActiveDoctors();
        medsList = service.getAllMedications();

        int prevPat = patientBox.getSelectedIndex();
        patientBox.removeAllItems();
        for (Patient p : patientsList) patientBox.addItem(p.getId() + " - " + p.getName());
        if (prevPat >= 0 && prevPat < patientsList.size()) patientBox.setSelectedIndex(prevPat);

        doctorBox.removeAllItems();
        if (service.getCurrentRole() == Role.DOCTOR) {
            Doctor me = service.findDoctorById(service.getCurrentUser().getId());
            doctorsList = (me != null) ? List.of(me) : List.of();
            for (Doctor d : doctorsList) {
                doctorBox.addItem(d.getId() + " - " + d.getName());
            }
            doctorBox.setEnabled(false);
        } else {
            for (Doctor d : doctorsList) {
                doctorBox.addItem(d.getId() + " - " + d.getName());
            }
            doctorBox.setEnabled(true);
        }

        medBox.removeAllItems();
        for (Medication m : medsList) {
            medBox.addItem(m.getId() + " - " + m.getName() + " (" + m.getStock() + ")");
        }
        onPatientSelected();
    }

    private Patient getCurrentPatient() {
        int i = patientBox.getSelectedIndex();
        return (patientsList != null && i >= 0 && i < patientsList.size()) ? patientsList.get(i) : null;
    }

    private Doctor getCurrentDoctor() {
        int i = doctorBox.getSelectedIndex();
        return (doctorsList != null && i >= 0 && i < doctorsList.size()) ? doctorsList.get(i) : null;
    }

    private void onPatientSelected() {
        Patient p = getCurrentPatient();
        historyModel.setRowCount(0);
        appointmentBox.removeAllItems();
        appointmentBox.addItem("(Walk-in / None)");
        recordBox.removeAllItems();
        recordBox.addItem("(New Consultation Record)");
        testsModel.setRowCount(0);
        patientRxModel.setRowCount(0);
        if (p == null) return;

        patientHeader.setText("Patient: " + p.getName() + "   •   " + p.getId() + "   •   " + p.getAge() + " yrs");
        String allergies = p.getAllergies().isEmpty() ? "None known" : String.join(", ", p.getAllergies());
        allergyBadge.setText("Allergies: " + allergies);
        allergyBadge.setBackground(p.getAllergies().isEmpty() ? UiTheme.SUCCESS_BG : UiTheme.DANGER_BG);
        allergyBadge.setForeground(p.getAllergies().isEmpty() ? new Color(21, 128, 61) : new Color(185, 28, 28));

        Doctor curDoc = getCurrentDoctor();
        for (Appointment a : service.getPatientAppointments(p.getId())) {
            boolean matchesDoctor = (curDoc == null) || a.getDoctorId().equalsIgnoreCase(curDoc.getId());
            boolean eligibleStatus = a.getStatus() == AppointmentStatus.CHECKED_IN
                    || a.getStatus() == AppointmentStatus.IN_PROGRESS
                    || a.getStatus() == AppointmentStatus.COMPLETED;
            if (matchesDoctor && eligibleStatus) {
                appointmentBox.addItem(a.getId() + " (" + a.getDate() + " • " + a.getStatus() + ")");
            }
        }
        for (MedicalRecord mr : service.getMedicalHistory(p.getId())) {
            historyModel.addRow(new Object[]{mr.getId(), mr.getVisitDateTime().toLocalDate(), mr.getDiagnosis()});
            recordBox.addItem(mr.getId());
            for (TestRequest tr : service.getTestsForMedicalRecord(mr.getId())) {
                testsModel.addRow(new Object[]{tr.getId(), tr.getMedicalRecordId(), tr.getTestName(), tr.getInstructions(), tr.getStatus()});
            }
        }
        for (Prescription rx : service.getPrescriptionsByPatient(p.getId())) {
            patientRxModel.addRow(new Object[]{rx.getId(), rx.getIssueDate(), rx.getItems().size(), rx.getNotes(), rx.getStatus()});
        }
    }

    private void loadSelectedRecord() {
        String sel = (String) recordBox.getSelectedItem();
        if (sel == null || sel.startsWith("(")) {
            bpField.setText(""); hrField.setText(""); tempField.setText(""); o2Field.setText("");
            symptomsArea.setText(""); diagnosisArea.setText(""); notesArea.setText("");
            return;
        }
        MedicalRecord mr = service.findMedicalRecordById(sel);
        if (mr == null) return;
        bpField.setText(mr.getBloodPressure());
        hrField.setText(String.valueOf(mr.getHeartRate()));
        tempField.setText(String.valueOf(mr.getTemperatureC()));
        o2Field.setText(String.valueOf(mr.getOxygenSaturation()));
        symptomsArea.setText(mr.getSymptoms());
        diagnosisArea.setText(mr.getDiagnosis());
        notesArea.setText(mr.getNotes());
    }

    private void saveConsultation() {
        Patient p = getCurrentPatient();
        Doctor d = getCurrentDoctor();
        if (p == null || d == null) { ErrorBox.showWarning(this, "Missing Selection", "Select both patient and doctor."); return; }
        try {
            if (hrField.getText().trim().isEmpty()
                    || tempField.getText().trim().isEmpty()
                    || o2Field.getText().trim().isEmpty()
                    || bpField.getText().trim().isEmpty()) {
                throw new IllegalArgumentException("All vital signs (BP, Heart Rate, Temperature, SpO2) are required.");
            }
            int hr = Integer.parseInt(hrField.getText().trim());
            double temp = Double.parseDouble(tempField.getText().trim());
            int o2 = Integer.parseInt(o2Field.getText().trim());
            String recSel = (String) recordBox.getSelectedItem();
            if (recSel != null && !recSel.startsWith("(")) {
                service.updateClinicalDetails(recSel, bpField.getText().trim(), hr, temp, o2,
                        symptomsArea.getText().trim(), diagnosisArea.getText().trim(), notesArea.getText().trim());
                ErrorBox.showSuccess(this, "Updated consultation record " + recSel);
            } else {
                String apptSel = (String) appointmentBox.getSelectedItem();
                String apptId = (apptSel != null && !apptSel.startsWith("(")) ? apptSel.split(" ")[0] : "";
                String newId = service.generateNextMedicalRecordId();
                service.createMedicalRecord(newId, p.getId(), d.getId(), apptId, LocalDateTime.now(),
                        bpField.getText().trim(), hr, temp, o2,
                        symptomsArea.getText().trim(), diagnosisArea.getText().trim(), notesArea.getText().trim());
                ErrorBox.showSuccess(this, "Created medical record " + newId);
            }
            onPatientSelected();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void completeVisit() {
        String apptSel = (String) appointmentBox.getSelectedItem();
        if (apptSel == null || apptSel.startsWith("(")) {
            ErrorBox.showWarning(this, "Select Appointment", "Choose an appointment to complete the visit.");
            return;
        }
        String apptId = apptSel.split(" ")[0];
        try {
            Appointment a = service.getAppointmentById(apptId);
            if (a.getStatus() == AppointmentStatus.CHECKED_IN) {
                service.startAppointment(apptId);
            }
            service.completeAppointment(apptId);
            onPatientSelected();
            ErrorBox.showSuccess(this, "Visit completed (appointment & queue synced) for " + apptId + "!");
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void requestTest() {
        String recSel = (String) recordBox.getSelectedItem();
        if (recSel == null || recSel.startsWith("(")) {
            ErrorBox.showWarning(this, "Select Record", "Save or select a medical record first.");
            return;
        }
        try {
            String trId = service.generateNextTestRequestId();
            service.requestTest(trId, recSel, testNameField.getText().trim(), testInstField.getText().trim());
            testNameField.setText(""); testInstField.setText("");
            onPatientSelected();
            ErrorBox.showSuccess(this, "Test request created: " + trId);
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void updateTest(boolean complete) {
        int vr = testsTable.getSelectedRow();
        if (vr < 0) { ErrorBox.showWarning(this, "Selection Required", "Select a test request."); return; }
        String id = testsModel.getValueAt(testsTable.convertRowIndexToModel(vr), 0).toString();
        try {
            if (complete) service.completeTestRequest(id);
            else service.cancelTestRequest(id);
            onPatientSelected();
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void addDraftLine() {
        int mi = medBox.getSelectedIndex();
        if (mi < 0 || medsList == null || medsList.isEmpty()) return;
        Medication m = medsList.get(mi);
        Patient p = getCurrentPatient();
        List<String> conflicts = AllergyChecker.findConflicts(p, m);
        if (!conflicts.isEmpty()) {
            boolean proceed = ErrorBox.confirm(this, "ALLERGY SAFETY WARNING",
                    "Patient " + p.getName() + " has a recorded allergy to: "
                            + String.join(", ", conflicts)
                            + ".\nMedication '" + m.getName() + "' may cause an allergic reaction!\n\n"
                            + "Do you still want to add this medication?");
            if (!proceed) return;
        }
        try {
            int days = Integer.parseInt(daysField.getText().trim());
            int qty = Integer.parseInt(qtyField.getText().trim());
            if (days <= 0 || days > 365) throw new IllegalArgumentException("Days must be between 1 and 365.");
            if (qty <= 0 || qty > 1000) throw new IllegalArgumentException("Quantity must be between 1 and 1000.");
            for (int i = 0; i < rxDraftModel.getRowCount(); i++) {
                if (rxDraftModel.getValueAt(i, 0).toString().equalsIgnoreCase(m.getId())) {
                    throw new IllegalArgumentException(m.getName() + " is already in this prescription draft.");
                }
            }
            rxDraftModel.addRow(new Object[]{
                m.getId(), m.getName(), dosageField.getText().trim(),
                freqField.getText().trim(), days, qty, rxInstField.getText().trim()
            });
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }

    private void issuePrescription() {
        Patient p = getCurrentPatient();
        Doctor d = getCurrentDoctor();
        if (p == null || d == null) { ErrorBox.showWarning(this, "Missing Selection", "Select patient and doctor."); return; }
        if (rxDraftModel.getRowCount() == 0) {
            ErrorBox.showWarning(this, "Empty Prescription", "Add at least one medication line.");
            return;
        }
        try {
            String rxId = service.generateNextPrescriptionId();
            String apptSel = (String) appointmentBox.getSelectedItem();
            String apptId = (apptSel != null && !apptSel.startsWith("(")) ? apptSel.split(" ")[0] : "";
            PrescriptionBuilder builder = new PrescriptionBuilder()
                    .setId(rxId).setPatientId(p.getId()).setDoctorId(d.getId())
                    .setAppointmentId(apptId).setIssueDate(LocalDate.now())
                    .setNotes(rxNotesField.getText().trim());
            for (int i = 0; i < rxDraftModel.getRowCount(); i++) {
                builder.addItem(
                        rxId + "-I" + (i + 1),
                        rxDraftModel.getValueAt(i, 0).toString(),
                        rxDraftModel.getValueAt(i, 2).toString(),
                        rxDraftModel.getValueAt(i, 3).toString(),
                        Integer.parseInt(rxDraftModel.getValueAt(i, 4).toString()),
                        rxDraftModel.getValueAt(i, 6).toString(),
                        Integer.parseInt(rxDraftModel.getValueAt(i, 5).toString())
                );
            }
            service.createPrescription(builder);
            rxDraftModel.setRowCount(0);
            rxNotesField.setText("");
            onPatientSelected();
            ErrorBox.showSuccess(this, "Prescription issued: " + rxId);
        } catch (RuntimeException ex) {
            ErrorBox.showError(this, ex.getMessage());
        }
    }
}
