package backend.model.People.Staff;

import backend.model.enums.Role;
import backend.util.ValidationHelper;

/**
 * Represents a hospital system administrator.
 * Pure domain model — operational actions are coordinated through managers and HospitalServiceProxy.
 */
public class Administrator extends User {
    private String title;

    public Administrator(String id, String name, String phone, String email,
                         String username, String password) {
        this(id, name, phone, email, username, password, "System Administrator");
    }

    public Administrator(String id, String name, String phone, String email,
                         String username, String password, String title) {
        super(id, name, phone, email, username, password, Role.ADMIN);
        setTitle(title);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (!ValidationHelper.isValidString(title)) {
            this.title = "System Administrator";
        } else {
            this.title = title.trim().replace(",", ";");
        }
    }

    @Override
    public String toString() {
        return super.toString() + "," + title;
    }
}
