package backend.handlers;

import backend.model.People.Staff.Receptionist;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence handler for Receptionist accounts (data/receptionists.csv). */
public class ReceptionistHandler {
    private final FileOperator<Receptionist> fileOperator;
    private static ReceptionistHandler instance;

    public ReceptionistHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Receptionist file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static ReceptionistHandler getInstance() {
        if (instance == null) {
            instance = new ReceptionistHandler("data/receptionists.csv");
        }
        return instance;
    }

    public List<Receptionist> loadReceptionists() {
        List<Receptionist> list = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();

        for (String line : fileOperator.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length != 9) {
                continue;
            }
            try {
                String id = p[0].trim();
                String activeStr = p[7].trim().toLowerCase();
                if (!activeStr.equals("true") && !activeStr.equals("false")) continue;
                if (!seenIds.add(id.toLowerCase())) continue;
                if (!seenUsernames.add(p[4].trim().toLowerCase())) continue;

                Receptionist r = new Receptionist(id, p[1].trim(), p[2].trim(), p[3].trim(),
                        p[4].trim(), p[5].trim(), p[8].trim());
                r.setActive(Boolean.parseBoolean(activeStr));
                list.add(r);
            } catch (RuntimeException ignored) {
                // Skip malformed CSV rows safely
            }
        }
        return list;
    }

    public void saveReceptionist(Receptionist receptionist) {
        if (receptionist == null) {
            throw new IllegalArgumentException("Receptionist cannot be null.");
        }
        fileOperator.save(receptionist);
    }

    public void saveAllReceptionists(List<Receptionist> list) {
        if (list == null) {
            throw new IllegalArgumentException("Receptionists list cannot be null.");
        }
        fileOperator.saveAll(list);
    }
}
