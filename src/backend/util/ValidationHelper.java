package backend.util;

public class ValidationHelper {

    public static boolean isValidString(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidPhone(String phone) {
        if (!isValidString(phone)) {
            return false;
        }
        return phone.trim().matches("^\\+?[0-9\\-\\s]{7,15}$");
    }

    public static boolean isValidEmail(String email) {
        if (!isValidString(email)) {
            return false;
        }
        return email.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    public static boolean isPositive(double value) {
        return value > 0;
    }

    public static boolean isNonNegative(double value) {
        return value >= 0;
    }
}