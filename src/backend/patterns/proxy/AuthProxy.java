package backend.patterns.proxy;

import backend.managers.AccountantManager;
import backend.managers.AdministratorManager;
import backend.managers.DoctorManager;
import backend.managers.PharmacistManager;
import backend.managers.ReceptionistManager;
import backend.model.People.Staff.User;
import backend.model.enums.Role;
import backend.util.ValidationHelper;

/**
 * Proxy #1 (Login -> MainFrame):
 * Holds ALL role-specific staff managers (Administrator, Doctor, Receptionist,
 * Pharmacist, Accountant) and authenticates a user directly against the manager
 * matching the selected role. Replaces the former monolithic UserManager/UserHandler.
 *
 * Also acts as the gatekeeper that only creates an authenticated HospitalServiceProxy
 * session for MainFrame after successful verification.
 */
public class AuthProxy implements AuthService {
    private final AdministratorManager administratorManager;
    private final DoctorManager doctorManager;
    private final ReceptionistManager receptionistManager;
    private final PharmacistManager pharmacistManager;
    private final AccountantManager accountantManager;
    private final HospitalServiceImpl realHospitalService;

    private User currentUser;

    public AuthProxy() {
        this(
                AdministratorManager.getInstance(),
                DoctorManager.getInstance(),
                ReceptionistManager.getInstance(),
                PharmacistManager.getInstance(),
                AccountantManager.getInstance()
        );
    }

    public AuthProxy(AdministratorManager administratorManager,
                     DoctorManager doctorManager,
                     ReceptionistManager receptionistManager,
                     PharmacistManager pharmacistManager,
                     AccountantManager accountantManager) {
        if (administratorManager == null || doctorManager == null
                || receptionistManager == null || pharmacistManager == null
                || accountantManager == null) {
            throw new IllegalArgumentException("All staff managers must be provided to AuthProxy.");
        }
        this.administratorManager = administratorManager;
        this.doctorManager = doctorManager;
        this.receptionistManager = receptionistManager;
        this.pharmacistManager = pharmacistManager;
        this.accountantManager = accountantManager;
        this.realHospitalService = new HospitalServiceImpl(
                administratorManager,
                doctorManager,
                receptionistManager,
                pharmacistManager,
                accountantManager
        );
    }

    public AuthProxy(AdministratorManager administratorManager,
                     DoctorManager doctorManager,
                     ReceptionistManager receptionistManager,
                     PharmacistManager pharmacistManager,
                     AccountantManager accountantManager,
                     HospitalServiceImpl realHospitalService) {
        if (administratorManager == null || doctorManager == null
                || receptionistManager == null || pharmacistManager == null
                || accountantManager == null || realHospitalService == null) {
            throw new IllegalArgumentException("All dependencies must be provided to AuthProxy.");
        }
        this.administratorManager = administratorManager;
        this.doctorManager = doctorManager;
        this.receptionistManager = receptionistManager;
        this.pharmacistManager = pharmacistManager;
        this.accountantManager = accountantManager;
        this.realHospitalService = realHospitalService;
    }

    @Override
    public User authenticate(String username, String password, Role role) {
        if (!ValidationHelper.isValidString(username)
                || !ValidationHelper.isValidString(password)
                || role == null) {
            return null;
        }
        String u = username.trim();
        String p = password.trim();

        User matched;
        switch (role) {
            case ADMIN:
                matched = administratorManager.authenticate(u, p);
                break;
            case DOCTOR:
                matched = doctorManager.authenticate(u, p);
                break;
            case RECEPTIONIST:
                matched = receptionistManager.authenticate(u, p);
                break;
            case PHARMACIST:
                matched = pharmacistManager.authenticate(u, p);
                break;
            case ACCOUNTANT:
                matched = accountantManager.authenticate(u, p);
                break;
            default:
                matched = null;
        }
        return matched;
    }

    /**
     * Checks whether the credentials match a different role's manager, so the Login screen
     * can display a helpful role-mismatch message without exposing passwords.
     */
    public Role findRoleForCredentials(String username, String password) {
        for (Role role : Role.values()) {
            if (authenticate(username, password, role) != null) {
                return role;
            }
        }
        return null;
    }

    /**
     * Authenticates the user against the matching manager and returns a role-scoped
     * HospitalServiceProxy (Proxy #2) for MainFrame. Throws SecurityException on failure.
     */
    @Override
    public HospitalService openSession(String username, String password, Role role) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            throw new IllegalArgumentException("Please enter both username and password.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Please select an account role.");
        }
        User authenticated = authenticate(username, password, role);
        if (authenticated == null) {
            Role actualRole = findRoleForCredentials(username, password);
            if (actualRole != null && actualRole != role) {
                throw new SecurityException("Role mismatch: this account belongs to " + actualRole + ".");
            }
            throw new SecurityException("Invalid username, password, or inactive account.");
        }
        this.currentUser = authenticated;
        realHospitalService.logActivity("AUTH", authenticated.getName() + " signed in (" + role + ")", authenticated.getName());
        return new HospitalServiceProxy(authenticated, realHospitalService, this);
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    @Override
    public void logout() {
        if (currentUser != null) {
            realHospitalService.logActivity("AUTH", currentUser.getName() + " signed out", currentUser.getName());
            currentUser = null;
        }
    }

    /** Checks uniqueness across ALL 5 staff managers so usernames never collide across roles. */
    @Override
    public boolean isUsernameTaken(String username, String ignoreId) {
        if (!ValidationHelper.isValidString(username)) return false;
        String u = username.trim();
        User a = administratorManager.findByUsername(u);
        if (a != null && (ignoreId == null || !a.getId().equalsIgnoreCase(ignoreId))) return true;
        User d = doctorManager.findByUsername(u);
        if (d != null && (ignoreId == null || !d.getId().equalsIgnoreCase(ignoreId))) return true;
        User r = receptionistManager.findByUsername(u);
        if (r != null && (ignoreId == null || !r.getId().equalsIgnoreCase(ignoreId))) return true;
        User ph = pharmacistManager.findByUsername(u);
        if (ph != null && (ignoreId == null || !ph.getId().equalsIgnoreCase(ignoreId))) return true;
        User ac = accountantManager.findByUsername(u);
        if (ac != null && (ignoreId == null || !ac.getId().equalsIgnoreCase(ignoreId))) return true;
        return false;
    }

    public AdministratorManager getAdministratorManager() { return administratorManager; }
    public DoctorManager getDoctorManager() { return doctorManager; }
    public ReceptionistManager getReceptionistManager() { return receptionistManager; }
    public PharmacistManager getPharmacistManager() { return pharmacistManager; }
    public AccountantManager getAccountantManager() { return accountantManager; }
}
