package backend.patterns.proxy;

import backend.model.People.Staff.User;
import backend.model.enums.Role;

/** Subject interface for authenticating staff accounts between Login and MainFrame. */
public interface AuthService {
    User authenticate(String username, String password, Role role);
    HospitalService openSession(String username, String password, Role role);
    User getCurrentUser();
    void logout();
    boolean isUsernameTaken(String username, String ignoreId);
}
