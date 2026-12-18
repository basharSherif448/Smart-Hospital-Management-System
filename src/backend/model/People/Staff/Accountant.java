package backend.model.People.Staff;

import backend.model.enums.Role;
import backend.util.ValidationHelper;

/** Represents a hospital accountant responsible for invoices, payments and financial reports. */
public class Accountant extends User {
    private String desk;

    public Accountant(String id, String name, String phone, String email,
                      String username, String password) {
        this(id, name, phone, email, username, password, "Main Billing Desk");
    }

    public Accountant(String id, String name, String phone, String email,
                      String username, String password, String desk) {
        super(id, name, phone, email, username, password, Role.ACCOUNTANT);
        setDesk(desk);
    }

    public String getDesk() {
        return desk;
    }

    public void setDesk(String desk) {
        this.desk = ValidationHelper.isValidString(desk)
                ? desk.trim().replace(",", ";")
                : "Main Billing Desk";
    }

    @Override
    public String toString() {
        return super.toString() + "," + desk;
    }
}
