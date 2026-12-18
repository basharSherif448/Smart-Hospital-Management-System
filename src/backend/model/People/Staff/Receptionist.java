package backend.model.People.Staff;

import backend.model.enums.Role;
import backend.util.ValidationHelper;

/** Represents a hospital receptionist handling patient registration, bookings, check-in and queues. */
public class Receptionist extends User {
    private String shift;

    public Receptionist(String id, String name, String phone, String email,
                        String username, String password) {
        this(id, name, phone, email, username, password, "Morning");
    }

    public Receptionist(String id, String name, String phone, String email,
                        String username, String password, String shift) {
        super(id, name, phone, email, username, password, Role.RECEPTIONIST);
        setShift(shift);
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = ValidationHelper.isValidString(shift)
                ? shift.trim().replace(",", ";")
                : "Morning";
    }

    @Override
    public String toString() {
        return super.toString() + "," + shift;
    }
}
