package com.dsh.translator;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 翻译历史，最多保留 50 条，相同原文与目标语言去重后置顶。 */
public final class HistoryStore {
    public static final int MAX_ITEMS = 50;
    private static final String PREF = "translator_history";
    private static final String KEY = "items";

    public static class Item {
        public long id;
        public long time;
        public String source = "";
        public String target = Langs.ZH;
        public final Map<String, String> results = new LinkedHashMap<>();
        public final Map<String, String> errors = new LinkedHashMap<>();
    }

    private final SharedPreferences sp;

    public HistoryStore(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public List<Item> recent() {
        List<Item> list = new ArrayList<>();
        String raw = sp.getString(KEY, "");
        if (raw == null || raw.isEmpty()) return list;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                Item item = new Item();
                item.id = object.optLong("id", System.currentTimeMillis());
                item.time = object.optLong("time", System.currentTimeMillis());
                item.source = object.optString("source", "");
                String target = object.optString("target", Langs.ZH);
                item.target = Langs.EN.equals(target) ? Langs.EN : Langs.ZH;
                readMap(object.optJSONObject("results"), item.results);
                readMap(object.optJSONObject("errors"), item.errors);
                if (!item.source.trim().isEmpty()) list.add(item);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public void add(String source, String target, Map<String, String> results, Map<String, String> errors) {
        if (source == null || source.trim().isEmpty()) return;
        String cleanSource = source.trim();
        String cleanTarget = Langs.EN.equals(target) ? Langs.EN : Langs.ZH;
        List<Item> list = recent();
        Iterator<Item> iterator = list.iterator();
        while (iterator.hasNext()) {
            Item existing = iterator.next();
            if (existing.source.equals(cleanSource) && cleanTarget.equals(existing.target)) {
                iterator.remove();
            }
        }
        Item item = new Item();
        item.id = System.currentTimeMillis();
        item.time = item.id;
        item.source = cleanSource;
        item.target = cleanTarget;
        if (results != null) item.results.putAll(results);
        if (errors != null) item.errors.putAll(errors);
        list.add(0, item);
        while (list.size() > MAX_ITEMS) list.remove(list.size() - 1);
        save(list);
    }

    public void clear() {
        sp.edit().remove(KEY).apply();
    }

    private void save(List<Item> list) {
        JSONArray array = new JSONArray();
        for (Item item : list) {
            try {
                JSONObject object = new JSONObject();
                object.put("id", item.id);
                object.put("time", item.time);
                object.put("source", item.source);
                object.put("target", item.target);
                object.put("results", new JSONObject(item.results));
                object.put("errors", new JSONObject(item.errors));
                array.put(object);
            } catch (Exception ignored) {
            }
        }
        sp.edit().putString(KEY, array.toString()).apply();
    }

    private static void readMap(JSONObject object, Map<String, String> target) {
        if (object == null) return;
        Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            String value = object.optString(key, null);
            if (value != null) target.put(key, value);
        }
    }
}
