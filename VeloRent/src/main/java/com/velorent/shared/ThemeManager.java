package com.velorent.shared;

import com.velorent.auth.AuthenticatedUser;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Remembers each account's theme choice (Light / Dark / System default) on this computer. */
public final class ThemeManager {
    private static final Preferences PREFS = Preferences.userRoot().node("com/velorent/theme");
    private ThemeManager() {}

    public static String mode(AuthenticatedUser user) { return PREFS.get("user." + user.id(), "Light"); }

    public static void setMode(AuthenticatedUser user, String mode) {
        PREFS.put("user." + user.id(), mode);
        try { PREFS.flush(); } catch (BackingStoreException ignored) {}
    }

    public static boolean isDark(AuthenticatedUser user) {
        return switch (mode(user)) {
            case "Dark" -> true;
            case "System default" -> systemDark();
            default -> false;
        };
    }

    /** Uses JavaFX's OS color scheme when available (JavaFX 22+); otherwise falls back to light. */
    private static boolean systemDark() {
        try {
            Object prefs = Class.forName("javafx.application.Platform").getMethod("getPreferences").invoke(null);
            Object scheme = Class.forName("javafx.application.Platform$Preferences").getMethod("getColorScheme").invoke(prefs);
            return "DARK".equals(String.valueOf(scheme));
        } catch (Throwable t) { return false; }
    }

    public static String palette(boolean dark) {
        return dark
                ? "-bg:#0e1626; -card:#17233a; -text:#e8eefb; -muted:#9db0cf; -alt:#1d2c48; -line:#2a3b5c; -border:#34476b; -fx-background-color:-bg;"
                : "-bg:#eaf2fd; -card:#ffffff; -text:#0a1a33; -muted:#5a6f8f; -alt:#f3f7fd; -line:#e1eaf6; -border:#cdd9ec; -fx-background-color:-bg;";
    }
}
