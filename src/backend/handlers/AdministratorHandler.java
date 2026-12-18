package backend.handlers;

import backend.model.People.Staff.Administrator;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** CSV persistence handler for Administrator accounts (data/administrators.csv). */
public class AdministratorHandler {
    private final FileOperator<Administrator> fileOperator;
    private static AdministratorHandler instance;

    public AdministratorHandler(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("Administrator file path cannot be empty.");
        }
        this.fileOperator = new FileOperator<>(filePath.trim());
    }

    public static AdministratorHandler getInstance() {
        if (instance == null) {
            instance = new AdministratorHandler("data/administrators.csv");
        }
        return instance;
    }

    public List<Administrator> loadAdministrators() {
        List<Administrator> admins = new ArrayList<>();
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
                String name = p[1].trim();
                String phone = p[2].trim();
                String email = p[3].trim();
                String username = p[4].trim();
                String password = p[5].trim();
                String activeStr = p[7].trim().toLowerCase();
                String title = p[8].trim();

                if (!activeStr.equals("true") && !activeStr.equals("false")) continue;
                if (!seenIds.add(id.toLowerCase())) continue;
                if (!seenUsernames.add(username.toLowerCase())) continue;

                Administrator admin = new Administrator(id, name, phone, email, username, password, title);
                admin.setActive(Boolean.parseBoolean(activeStr));
                admins.add(admin);
            } catch (RuntimeException ignored) {
                // Skip malformed CSV rows safely
            }
        }
        return admins;
    }

    public void saveAdministrator(Administrator admin) {
        if (admin == null) {
            throw new IllegalArgumentException("Administrator cannot be null.");
        }
        fileOperator.save(admin);
    }

    public void saveAllAdministrators(List<Administrator> admins) {
        if (admins == null) {
            throw new IllegalArgumentException("Administrators list cannot be null.");
        }
        fileOperator.saveAll(admins);
    }
}
