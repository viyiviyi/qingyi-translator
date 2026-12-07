package com.dsh.translator;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** 全部本地设置都保存在这里，界面只负责读写。 */
public final class Settings {
    public static final String BING = "bing";
    public static final String LLM = "llm";

    private static final String FILE = "translator";
    private final SharedPreferences sp;

    public Settings(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean isKnown(String id) {
        return BING.equals(id) || LLM.equals(id);
    }

    /** 引擎展示顺序，一定包含两个引擎。 */
    public List<String> order() {
        String raw = sp.getString("order", "");
        List<String> list = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",")) {
                String id = part.trim();
                if (isKnown(id) && !list.contains(id)) list.add(id);
            }
        }
        for (String id : new String[]{BING, LLM}) {
            if (!list.contains(id)) list.add(id);
        }
        return list;
    }

    public void setOrder(List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (!isKnown(id) || sb.indexOf(id) >= 0) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        sp.edit().putString("order", sb.toString()).apply();
    }

    public boolean isEnabled(String id) {
        return sp.getBoolean("enabled_" + id, BING.equals(id));
    }

    public void setEnabled(String id, boolean enabled) {
        sp.edit().putBoolean("enabled_" + id, enabled).apply();
    }

    /** 当前展示结果的引擎。 */
    public String selected() {
        String value = sp.getString("selected", "");
        return isKnown(value) ? value : BING;
    }

    public void setSelected(String id) {
        if (isKnown(id)) sp.edit().putString("selected", id).apply();
    }

    /** 当前独占的引擎，空字符串表示没有独占。 */
    public String exclusive() {
        String value = sp.getString("exclusive", "");
        return isKnown(value) ? value : "";
    }

    public void setExclusive(String id) {
        if (id == null || !isKnown(id)) {
            sp.edit().remove("exclusive").apply();
        } else {
            sp.edit().putString("exclusive", id).apply();
        }
    }

    public int concurrency() {
        return Math.max(1, Math.min(5, sp.getInt("concurrency", 2)));
    }

    public void setConcurrency(int value) {
        sp.edit().putInt("concurrency", Math.max(1, Math.min(5, value))).apply();
    }

    /** 目标语言：zh 或 en。 */
    public String target() {
        return "en".equals(sp.getString("target", "zh")) ? "en" : "zh";
    }

    public void setTarget(String target) {
        sp.edit().putString("target", "en".equals(target) ? "en" : "zh").apply();
    }

    public boolean dark() {
        return sp.getBoolean("dark", false);
    }

    public void setDark(boolean value) {
        sp.edit().putBoolean("dark", value).apply();
    }

    public int accent() {
        return Math.max(0, Math.min(Palette.ACCENTS.length - 1, sp.getInt("accent", 0)));
    }

    public void setAccent(int value) {
        sp.edit().putInt("accent", value).apply();
    }

    public float fontScale() {
        return Math.max(0.8f, Math.min(1.5f, sp.getFloat("font_scale", 1f)));
    }

    public void setFontScale(float value) {
        sp.edit().putFloat("font_scale", Math.max(0.8f, Math.min(1.5f, value))).apply();
    }

    public boolean floatEnabled() {
        return sp.getBoolean("float_enabled", true);
    }

    public void setFloatEnabled(boolean value) {
        sp.edit().putBoolean("float_enabled", value).apply();
    }

    public int floatWidth() {
        return clamp(sp.getInt("float_width", 88), 55, 100);
    }

    public void setFloatWidth(int value) {
        sp.edit().putInt("float_width", clamp(value, 55, 100)).apply();
    }

    public int floatHeight() {
        return clamp(sp.getInt("float_height", 58), 35, 90);
    }

    public void setFloatHeight(int value) {
        sp.edit().putInt("float_height", clamp(value, 35, 90)).apply();
    }

    public String llmBaseUrl() {
        String value = sp.getString("llm_base_url", "https://api.openai.com/v1");
        return value == null ? "" : value.trim();
    }

    public void setLlmBaseUrl(String value) {
        sp.edit().putString("llm_base_url", value == null ? "" : value.trim()).apply();
    }

    public String llmModel() {
        String value = sp.getString("llm_model", "gpt-4o-mini");
        return value == null ? "" : value.trim();
    }

    public void setLlmModel(String value) {
        sp.edit().putString("llm_model", value == null ? "" : value.trim()).apply();
    }

    public String llmKey() {
        String value = sp.getString("llm_key", "");
        return value == null ? "" : value.trim();
    }

    public void setLlmKey(String value) {
        sp.edit().putString("llm_key", value == null ? "" : value.trim()).apply();
    }

    public String llmPrompt() {
        String value = sp.getString("llm_prompt", "");
        return value == null ? "" : value;
    }

    public void setLlmPrompt(String value) {
        sp.edit().putString("llm_prompt", value == null ? "" : value).apply();
    }

    public String draft() {
        return sp.getString("draft", "");
    }

    public void setDraft(String value) {
        sp.edit().putString("draft", value == null ? "" : value).apply();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
