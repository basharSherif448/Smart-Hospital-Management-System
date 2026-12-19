package backend.handlers;

import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.enums.PrescriptionStatus;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PrescriptionHandler {
    private final FileOperator<Prescription> prescriptionFile;
    private final FileOperator<PrescriptionItem> itemFile;

    public PrescriptionHandler(String prescriptionPath, String itemPath) {
        if (!ValidationHelper.isValidString(prescriptionPath) || !ValidationHelper.isValidString(itemPath)) {
            throw new IllegalArgumentException("Prescription CSV paths cannot be empty.");
        }
        prescriptionFile = new FileOperator<>(prescriptionPath.trim());
        itemFile = new FileOperator<>(itemPath.trim());
    }

    public List<Prescription> loadPrescriptions() {
        String file = prescriptionFile.getFileName();
        List<PrescriptionItem> allItems = loadItems();
        List<Prescription> result = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        List<String> lines;
        try {
            lines = prescriptionFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return result;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 7) {
                CsvLoadReporter.report(file, lineNo, "Expected 7 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate prescription ID '" + id + "'.", line);
                    continue;
                }
                List<PrescriptionItem> matched = new ArrayList<>();
                for (PrescriptionItem item : allItems) {
                    if (item.getPrescriptionId().equalsIgnoreCase(id)) matched.add(item);
                }
                result.add(new Prescription(
                        id, p[1].trim(), p[2].trim(), p[3].trim(),
                        LocalDate.parse(p[4].trim()), p[5],
                        PrescriptionStatus.valueOf(p[6].trim().toUpperCase()), matched
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return result;
    }

    public List<PrescriptionItem> loadItems() {
        String file = itemFile.getFileName();
        List<PrescriptionItem> result = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        List<String> lines;
        try {
            lines = itemFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return result;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 9) {
                CsvLoadReporter.report(file, lineNo, "Expected 9 columns, found " + p.length + ".", line);
                continue;
            }
            try {
                String id = p[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate prescription item ID '" + id + "'.", line);
                    continue;
                }
                result.add(new PrescriptionItem(
                        id, p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim(),
                        Integer.parseInt(p[5].trim()), p[6],
                        Integer.parseInt(p[7].trim()), Integer.parseInt(p[8].trim())
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return result;
    }

    public void saveAllPrescriptions(List<Prescription> prescriptions) {
        if (prescriptions == null) throw new IllegalArgumentException("Prescriptions cannot be null.");
        List<PrescriptionItem> items = new ArrayList<>();
        for (Prescription prescription : prescriptions) {
            if (prescription == null) throw new IllegalArgumentException("Prescription cannot be null.");
            items.addAll(prescription.getItems());
        }
        prescriptionFile.saveAll(prescriptions);
        itemFile.saveAll(items);
    }
}
