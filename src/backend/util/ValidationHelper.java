package backend.util;

import java.math.BigDecimal;

public class ValidationHelper {
    public static boolean isValidString(String data) {
        return data != null && !data.trim().isEmpty()
                && !data.contains(",")
                && !data.contains("\n")
                && !data.contains("\r");
    }

    public static boolean isValidName(String data) {
        return isValidString(data) && data.trim().matches("[A-Za-z][A-Za-z .'-]{1,49}");
    }

    public static boolean isValidInt(String data) {
        if (!isValidString(data)) {
            return false;
        }
        try {
            Integer.parseInt(data.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isValidStringPositiveInt(String data) {
        return isValidInt(data) && Integer.parseInt(data.trim()) > 0;
    }

    public static boolean isValidStringNonNegativeInt(String data) {
        return isValidInt(data) && Integer.parseInt(data.trim()) >= 0;
    }

    public static boolean isValidDouble(String data) {
        if (!isValidString(data)) {
            return false;
        }
        try {
            new BigDecimal(data.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isValidStringPositiveDouble(String data) {
        return isValidDouble(data) && new BigDecimal(data.trim()).signum() > 0;
    }

    public static boolean isValidStringNonNegativeDouble(String data) {
        return isValidDouble(data) && new BigDecimal(data.trim()).signum() >= 0;
    }

    public static boolean isValidUsername(String username) {
        return isValidString(username) && username.trim().matches("[a-zA-Z0-9_]{3,20}");
    }

    public static boolean isValidPassword(String password) {
        return isValidString(password) && password.trim().length() >= 4
                && password.trim().length() <= 64
                && !password.trim().contains(" ");
    }

    public static boolean isValidPhone(String phone) {
        if (!isValidString(phone)) {
            return false;
        }
        String trimmed = phone.trim();
        if (!trimmed.matches("^\\+?[0-9\\-\\s]{7,18}$")) {
            return false;
        }
        long digitCount = trimmed.chars().filter(Character::isDigit).count();
        return digitCount >= 7 && digitCount <= 15;
    }

    public static boolean isValidBloodPressure(String bp) {
        if (!isValidString(bp)) {
            return false;
        }
        String trimmed = bp.trim();
        if (!trimmed.matches("^\\d{2,3}/\\d{2,3}$")) {
            return false;
        }
        String[] parts = trimmed.split("/");
        int systolic = Integer.parseInt(parts[0]);
        int diastolic = Integer.parseInt(parts[1]);
        return systolic >= 50 && systolic <= 260
                && diastolic >= 30 && diastolic <= 160
                && systolic > diastolic;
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