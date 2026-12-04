package com.libreriamariale.ui;

import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

public final class ThemeManager {

    public enum FontScale {
        NORMAL(14, "A"),
        LARGE(17, "A+"),
        XLARGE(20, "A++");

        private final int baseSize;
        private final String label;

        FontScale(int baseSize, String label) {
            this.baseSize = baseSize;
            this.label = label;
        }

        public int getBaseSize() {
            return baseSize;
        }

        public String getLabel() {
            return label;
        }
    }

    private static final Preferences PREFS = loadPrefsSafely();
    private static boolean highContrast = loadHighContrast();
    private static FontScale fontScale = loadFontScale();
    private static final List<Runnable> LISTENERS = new ArrayList<>();

    private ThemeManager() {
    }

    private static Preferences loadPrefsSafely() {
        try {
            return Preferences.userNodeForPackage(ThemeManager.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean loadHighContrast() {
        if (PREFS == null) return false;
        try {
            return PREFS.getBoolean("highContrast", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static FontScale loadFontScale() {
        if (PREFS == null) return FontScale.NORMAL;
        try {
            String name = PREFS.get("fontScale", FontScale.NORMAL.name());
            return FontScale.valueOf(name);
        } catch (Throwable ignored) {
            return FontScale.NORMAL;
        }
    }

    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static void notifyListeners() {
        for (Runnable r : new ArrayList<>(LISTENERS)) {
            r.run();
        }
    }

    public static boolean isHighContrast() {
        return highContrast;
    }

    public static void setHighContrast(boolean enabled) {
        highContrast = enabled;
        if (PREFS != null) {
            try { PREFS.putBoolean("highContrast", enabled); } catch (Throwable ignored) {}
        }
        notifyListeners();
    }

    public static FontScale getFontScale() {
        return fontScale;
    }

    public static void setFontScale(FontScale scale) {
        fontScale = scale;
        if (PREFS != null) {
            try { PREFS.put("fontScale", scale.name()); } catch (Throwable ignored) {}
        }
        notifyListeners();
    }

    // ---------- Paleta cromática WCAG AA / AAA ----------
    public static Color bgCanvas() {
        return highContrast ? Color.WHITE : new Color(0xF3, 0xF6, 0xF8);
    }

    public static Color bgSurface() {
        return Color.WHITE;
    }

    public static Color bgSubtle() {
        return highContrast ? new Color(0xEC, 0xEC, 0xEC) : new Color(0xED, 0xF2, 0xF5);
    }

    public static Color bgHeader() {
        return highContrast ? Color.BLACK : new Color(0x0C, 0x3B, 0x3A);
    }

    public static Color bgHeaderActive() {
        return highContrast ? new Color(0x33, 0x33, 0x33) : new Color(0x1A, 0x68, 0x65);
    }

    public static Color bgA11yBar() {
        return highContrast ? Color.BLACK : new Color(0x07, 0x26, 0x25);
    }

    public static Color accentTeal() {
        return highContrast ? new Color(0xFF, 0xEB, 0x3B) : new Color(0x7E, 0xD3, 0xC8);
    }

    public static Color textPrimary() {
        return highContrast ? Color.BLACK : new Color(0x10, 0x20, 0x27);
    }

    public static Color textSecondary() {
        return highContrast ? Color.BLACK : new Color(0x3E, 0x50, 0x5B);
    }

    public static Color border() {
        return highContrast ? Color.BLACK : new Color(0xCB, 0xD5, 0xDC);
    }

    public static Color borderStrong() {
        return highContrast ? Color.BLACK : new Color(0x8F, 0xA3, 0xB0);
    }

    public static Color primary() {
        return highContrast ? new Color(0x00, 0x39, 0xA6) : new Color(0x1B, 0x5F, 0xD6);
    }

    public static Color primarySoft() {
        return highContrast ? new Color(0xE0, 0xEC, 0xFF) : new Color(0xE8, 0xF0, 0xFE);
    }

    public static Color successText() {
        return highContrast ? new Color(0x00, 0x4D, 0x1A) : new Color(0x14, 0x53, 0x2D);
    }

    public static Color successBg() {
        return highContrast ? new Color(0xD1, 0xFA, 0xD7) : new Color(0xDC, 0xFC, 0xE7);
    }

    public static Color warningText() {
        return highContrast ? new Color(0x5C, 0x2D, 0x00) : new Color(0x92, 0x40, 0x0E);
    }

    public static Color warningBg() {
        return highContrast ? new Color(0xFF, 0xF0, 0xB3) : new Color(0xFE, 0xF3, 0xC7);
    }

    public static Color dangerText() {
        return highContrast ? new Color(0x7A, 0x00, 0x00) : new Color(0x99, 0x1B, 0x1B);
    }

    public static Color dangerBg() {
        return highContrast ? new Color(0xFF, 0xD6, 0xD6) : new Color(0xFE, 0xE2, 0xE2);
    }

    public static Color yapeText() {
        return highContrast ? new Color(0x3B, 0x00, 0x7A) : new Color(0x5B, 0x21, 0xB6);
    }

    public static Color yapeBg() {
        return highContrast ? new Color(0xEC, 0xD9, 0xFF) : new Color(0xED, 0xE9, 0xFE);
    }

    // ---------- Tipografías escalables ----------
    private static final String FONT_FAMILY = "Segoe UI";

    public static Font body() {
        return new Font(FONT_FAMILY, Font.PLAIN, fontScale.getBaseSize());
    }

    public static Font bodyBold() {
        return new Font(FONT_FAMILY, Font.BOLD, fontScale.getBaseSize());
    }

    public static Font small() {
        return new Font(FONT_FAMILY, Font.PLAIN, Math.max(12, fontScale.getBaseSize() - 2));
    }

    public static Font smallBold() {
        return new Font(FONT_FAMILY, Font.BOLD, Math.max(12, fontScale.getBaseSize() - 2));
    }

    public static Font title() {
        return new Font(FONT_FAMILY, Font.BOLD, fontScale.getBaseSize() + 10);
    }

    public static Font subtitle() {
        return new Font(FONT_FAMILY, Font.BOLD, fontScale.getBaseSize() + 4);
    }

    public static Font kpiValue() {
        return new Font(FONT_FAMILY, Font.BOLD, fontScale.getBaseSize() + 12);
    }
}
