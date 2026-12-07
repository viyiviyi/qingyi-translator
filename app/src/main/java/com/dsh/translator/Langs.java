package com.dsh.translator;

/** 中英文方向识别：只关心中文与英文，其余字符忽略。 */
public final class Langs {
    public static final String ZH = "zh";
    public static final String EN = "en";

    private Langs() {
    }

    /** 识别主语言；只有标点或数字时返回 null。 */
    public static String detect(String text) {
        if (text == null) return null;
        int han = 0;
        int latin = 0;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            if (isHan(codePoint)) {
                han++;
            } else if ((codePoint >= 'a' && codePoint <= 'z') || (codePoint >= 'A' && codePoint <= 'Z')) {
                latin++;
            }
        }
        if (han == 0 && latin == 0) return null;
        if (han == 0) return EN;
        if (latin == 0) return ZH;
        return han >= latin ? ZH : EN;
    }

    public static String opposite(String language) {
        return ZH.equals(language) ? EN : ZH;
    }

    /** 目标语言：识别出的语言取反；识别不了时用 fallback。 */
    public static String targetFor(String text, String fallback) {
        String source = detect(text);
        return source == null ? fallback : opposite(source);
    }

    public static String name(String language) {
        return ZH.equals(language) ? "中文" : "English";
    }

    private static boolean isHan(int codePoint) {
        return (codePoint >= 0x4E00 && codePoint <= 0x9FFF)
                || (codePoint >= 0x3400 && codePoint <= 0x4DBF)
                || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                || (codePoint >= 0x20000 && codePoint <= 0x2FA1F);
    }
}
