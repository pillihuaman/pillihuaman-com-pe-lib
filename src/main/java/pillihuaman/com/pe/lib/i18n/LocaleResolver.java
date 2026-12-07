package pillihuaman.com.pe.lib.i18n;

/**
 * Regla única de precedencia de locale del ecosistema:
 * user > tenant > countryCode > "es".
 */
public final class LocaleResolver {

    public static final String DEFAULT_LOCALE = "es";

    private LocaleResolver() {
    }

    /**
     * Resuelve el locale efectivo aplicando la precedencia definida.
     *
     * @param userLocale   preferencia del usuario (puede ser null)
     * @param tenantLocale preferencia del tenant (puede ser null)
     * @param countryCode  código ISO de país del tenant (puede ser null)
     * @return locale normalizado, nunca null
     */
    public static String resolve(String userLocale, String tenantLocale, String countryCode) {
        if (isValid(userLocale)) {
            return normalize(userLocale);
        }
        if (isValid(tenantLocale)) {
            return normalize(tenantLocale);
        }
        String derived = fromCountryCode(countryCode);
        return derived != null ? derived : DEFAULT_LOCALE;
    }

    public static boolean isValid(String locale) {
        return locale != null && locale.trim().matches("^[a-zA-Z]{2}(-[a-zA-Z0-9]{2,8})?$");
    }

    public static String normalize(String locale) {
        if (locale == null) {
            return null;
        }
        String[] parts = locale.trim().split("-");
        return parts.length == 1
                ? parts[0].toLowerCase()
                : parts[0].toLowerCase() + "-" + parts[1].toUpperCase();
    }

    /**
     * Idioma de 2 letras para lookup en catálogos: "es-PE" -> "es".
     */
    public static String language(String locale) {
        if (locale == null || locale.length() < 2) {
            return DEFAULT_LOCALE;
        }
        return locale.substring(0, 2).toLowerCase();
    }

    public static String fromCountryCode(String countryCode) {
        if (countryCode == null) {
            return null;
        }
        switch (countryCode.trim().toUpperCase()) {
            case "PE":
            case "ES":
            case "MX":
            case "AR":
            case "CO":
            case "CL":
            case "EC":
            case "BO":
                return "es";
            case "US":
            case "GB":
            case "CA":
            case "AU":
            case "NZ":
                return "en";
            case "BR":
            case "PT":
                return "pt";
            default:
                return null;
        }
    }
}
