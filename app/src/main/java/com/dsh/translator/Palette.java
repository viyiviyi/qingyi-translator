package com.dsh.translator;

/** 根据深浅色与主题色生成整套界面颜色。 */
public final class Palette {
    public static final int[] ACCENTS = {
            0xFF2F6BFF, 0xFF0E9F6E, 0xFF7C5CFF, 0xFFF07818, 0xFFE0428A
    };
    public static final String[] ACCENT_NAMES = {"蓝", "绿", "紫", "橙", "玫红"};

    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int textSecondary;
    public final int border;
    public final int accent;
    public final int accentSoft;
    public final int success;
    public final int warn;
    public final int error;

    public static Palette of(Settings settings) {
        int index = Math.max(0, Math.min(ACCENTS.length - 1, settings.accent()));
        return new Palette(settings.dark(), ACCENTS[index]);
    }

    private Palette(boolean dark, int accent) {
        this.dark = dark;
        this.accent = accent;
        this.accentSoft = alpha(accent, dark ? 0x2E : 0x1C);
        if (dark) {
            bg = 0xFF0F1216;
            surface = 0xFF191D23;
            surfaceAlt = 0xFF222831;
            text = 0xFFF2F4F7;
            textSecondary = 0xFF98A2B3;
            border = 0xFF2B313A;
            success = 0xFF34D399;
            warn = 0xFFFBBF24;
            error = 0xFFF87171;
        } else {
            bg = 0xFFF4F6FA;
            surface = 0xFFFFFFFF;
            surfaceAlt = 0xFFF0F2F7;
            text = 0xFF15181D;
            textSecondary = 0xFF6B7280;
            border = 0xFFE2E6ED;
            success = 0xFF0E9F6E;
            warn = 0xFFD97706;
            error = 0xFFDC2626;
        }
    }

    public static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public int statusBackground(int status) {
        switch (status) {
            case 2: // running
                return alpha(warn, dark ? 0x2A : 0x1A);
            case 3: // success
                return alpha(success, dark ? 0x26 : 0x18);
            case 4: // error
                return alpha(error, dark ? 0x26 : 0x18);
            default:
                return surfaceAlt;
        }
    }

    public int statusForeground(int status) {
        switch (status) {
            case 2:
                return warn;
            case 3:
                return success;
            case 4:
                return error;
            default:
                return textSecondary;
        }
    }
}
