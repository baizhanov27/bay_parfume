package kz.bay.parfume.shared.validation;
public final class RegistrationFields {
    private RegistrationFields() {}
    public static boolean validName(String value) { return value != null && value.trim().length() >= 3 && value.trim().length() <= 120; }
    public static boolean validEmail(String value) {
        return value != null && value.trim().length() <= 160 && value.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }
}
