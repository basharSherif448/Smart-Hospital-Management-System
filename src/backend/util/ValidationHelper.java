package backend.util;

import java.math.BigDecimal;

public class ValidationHelper {
    public static boolean isValidString(String data) {
        return data != null && !data.trim().isEmpty()
                && !data.contains(",")
                && !data.contains("\n")
                && !data.contains("\r");
<<<<<<< HEAD
=======
    }

    public static boolean isValidName(String data) {
        return isValidString(data) && data.trim().matches("[a-zA-Z ]{3,40}");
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
        return isValidString(password) && password.length() >= 5 && password.length() <= 64;
>>>>>>> feature/patients-billing
    }
    public static boolean isValidName(String data) {
        return isValidString(data)&&data.matches("[a-zA-Z ]{3,40}");
    }
    public static boolean isValidInt(String data) {
        if (!isValidString(data))
            return false;
        try {
            Integer.parseInt(data.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    public static boolean isValidStringPositiveInt(String data) {
        return isValidInt(data)&& Integer.parseInt(data.trim()) > 0;
    }
    public static boolean isValidStringNonNegativeInt(String data) {
        return isValidInt(data)&& Integer.parseInt(data.trim()) >= 0;
    }
    public static boolean isValidDouble(String data) {
        if (!isValidString(data))
            return false;

        try {
            new BigDecimal(data.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    public static boolean isValidStringPositiveDouble(String data) {
        return isValidDouble(data)
                && new BigDecimal(data.trim()).signum() > 0;
    }

    public static boolean isValidStringNonNegativeDouble(String data) {
        return isValidDouble(data)
                && new BigDecimal(data.trim()).signum() >= 0;
    }
    public static boolean isValidUsername(String username) {
        return isValidString(username)&&username.matches("[a-zA-Z0-9_]{3,20}");
        //3 to 20 characters allowed a to z, A TO Z, 0 to 9 and _ are allowed
    }
    public static boolean isValidPassword(String password) {
        return isValidString(password)&& password.length() >= 5
                && password.length() <= 64;
    }
 //   public static boolean isValidString(String value) {
   //     return value != null && !value.trim().isEmpty();
    //}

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