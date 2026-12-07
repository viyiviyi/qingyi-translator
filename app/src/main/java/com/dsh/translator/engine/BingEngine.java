package com.dsh.translator.engine;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 免费必应翻译：先拿翻译页里的 IG 与 AbusePrevention 参数，再调用 ttranslatev3。
 * 凭证约 8 分钟失效，这里缓存并在失败时重取一次。
 */
public class BingEngine extends Engine {
    private static final String HOME = "https://cn.bing.com";
    private static final Pattern IG_PATTERN = Pattern.compile("IG:\"([0-9A-Fa-f]{32})\"");
    private static final Pattern PARAM_PATTERN = Pattern.compile(
            "params_AbusePreventionHelper\\s*=\\s*\\[(\\d+),\\s*\"([^\"]+)\",\\s*\\d+\\]");

    private static final Object LOCK = new Object();
    private static String ig;
    private static String key;
    private static String token;
    private static long issuedAt;

    public BingEngine() {
        super("bing", "必应");
    }

    /** 应用启动时先取一次凭证，缩短第一次翻译的等待。 */
    public static void warmup() {
        new Thread(() -> {
            try {
                credentials(false);
            } catch (Exception ignored) {
            }
        }, "bing-warmup").start();
    }

    @Override
    public Result translate(String text, String target) throws Exception {
        final String to = "zh".equals(target) ? "zh-Hans" : "en";
        final String from = "zh".equals(target) ? "en" : "zh-Hans";
        Exception last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String[] credentials = credentials(attempt > 0);
                Map<String, String> form = new LinkedHashMap<>();
                form.put("fromLang", from);
                form.put("to", to);
                form.put("text", text);
                form.put("token", credentials[1]);
                form.put("key", credentials[0]);

                Map<String, String> headers = new LinkedHashMap<>();
                headers.put("Referer", HOME + "/translator");
                headers.put("Origin", HOME);

                String url = HOME + "/ttranslatev3?isVertical=1&IG=" + credentials[2]
                        + "&IID=translator.5028.1";
                Http.Response response = Http.postForm(url, headers, form);
                if (response.code == 205 || response.code == 401 || response.code >= 400
                        || response.body.trim().startsWith("<")) {
                    last = new EngineException("必应接口异常（HTTP " + response.code + "）");
                    invalidate();
                    continue;
                }
                JSONArray array = new JSONArray(response.body);
                if (array.length() == 0) throw new EngineException("必应返回为空");
                JSONObject item = array.getJSONObject(0);
                JSONArray translations = item.optJSONArray("translations");
                if (translations == null || translations.length() == 0) {
                    throw new EngineException("必应返回格式异常");
                }
                Result result = new Result();
                result.text = translations.getJSONObject(0).getString("text");
                JSONObject detected = item.optJSONObject("detectedLanguage");
                if (detected != null) result.source = detected.optString("language", null);
                return result;
            } catch (Exception e) {
                last = e;
                invalidate();
            }
        }
        throw last != null ? last : new EngineException("必应翻译失败");
    }

    private static void invalidate() {
        synchronized (LOCK) {
            ig = null;
            key = null;
            token = null;
        }
    }

    private static String[] credentials(boolean force) throws Exception {
        synchronized (LOCK) {
            long now = System.currentTimeMillis();
            if (!force && ig != null && key != null && token != null
                    && now - issuedAt < 8 * 60 * 1000L) {
                return new String[]{key, token, ig};
            }
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            Http.Response page = Http.get(HOME + "/translator?from=en&to=zh-Hans&setlang=zh-CN", headers);
            if (!page.ok()) throw new EngineException("无法连接必应（HTTP " + page.code + "）");
            Matcher igMatcher = IG_PATTERN.matcher(page.body);
            Matcher paramMatcher = PARAM_PATTERN.matcher(page.body);
            if (!igMatcher.find() || !paramMatcher.find()) {
                throw new EngineException("必应页面结构已变化，暂时拿不到翻译凭证");
            }
            ig = igMatcher.group(1);
            key = paramMatcher.group(1);
            token = paramMatcher.group(2);
            issuedAt = now;
            return new String[]{key, token, ig};
        }
    }
}
