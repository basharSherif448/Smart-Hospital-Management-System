package backend.handlers;

import backend.model.Prescription;
import backend.model.PrescriptionItem;
import backend.model.enums.PrescriptionStatus;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
        List<PrescriptionItem> allItems = loadItems();
        List<Prescription> result = new ArrayList<>();
        for (String line : prescriptionFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 7) continue;
            try {
                String id = p[0].trim();
                boolean duplicate = false;
                for (Prescription existing : result) if (existing.getId().equalsIgnoreCase(id)) duplicate = true;
                if (duplicate) continue;
                List<PrescriptionItem> matched = new ArrayList<>();
                for (PrescriptionItem item : allItems) if (item.getPrescriptionId().equalsIgnoreCase(id)) matched.add(item);
                result.add(new Prescription(id, p[1].trim(), p[2].trim(), p[3].trim(),
                        LocalDate.parse(p[4].trim()), p[5], PrescriptionStatus.valueOf(p[6].trim().toUpperCase()), matched));
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    public List<PrescriptionItem> loadItems() {
        List<PrescriptionItem> result = new ArrayList<>();
        for (String line : itemFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] p = line.split(",", -1);
            if (p.length != 9) continue;
            try {
                String id = p[0].trim();
                boolean duplicate = false;
                for (PrescriptionItem existing : result) if (existing.getId().equalsIgnoreCase(id)) duplicate = true;
                if (duplicate) continue;
                result.add(new PrescriptionItem(id, p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim(),
                        Integer.parseInt(p[5].trim()), p[6], Integer.parseInt(p[7].trim()), Integer.parseInt(p[8].trim())));
            } catch (RuntimeException ignored) { }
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
