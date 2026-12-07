package com.dsh.translator.engine;

import android.content.Context;

import com.dsh.translator.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** OpenAI 兼容的 chat/completions 接口。 */
public class LlmEngine extends Engine {
    private final Settings settings;

    public LlmEngine(Context context) {
        super("llm", "大模型");
        this.settings = new Settings(context);
    }

    @Override
    public Result translate(String text, String target) throws Exception {
        String content = chat(defaultPrompt(target), text, 0.2);
        Result result = new Result();
        result.text = content.trim();
        return result;
    }

    /**
     * 根据原输入、原译文和用户修改后的译文，反推原文应该怎么改。
     * 返回的文本直接回填到输入框。
     */
    public String refineSource(String source, String originalTranslation,
                               String editedTranslation, String target) throws Exception {
        String language = "zh".equals(target) ? "简体中文" : "英文";
        String system = "你是翻译改写助手。用户提供一段原文、它当前被翻译成" + language
                + "的译文，以及用户手动修改后的期望译文。请反推并给出修改后的原文，"
                + "使这段原文在正常翻译后能得到用户修改后的译文。"
                + "要求：只输出修改后的原文，不要解释，不要加引号，不要输出多个方案；"
                + "尽量保留原意、语气和结构，只做必要的措辞调整。";
        String user = "原文：\n" + source
                + "\n\n原译文：\n" + originalTranslation
                + "\n\n用户修改后的译文：\n" + editedTranslation
                + "\n\n请输出修改后的原文。";
        return chat(system, user, 0.4).trim();
    }

    private String chat(String system, String user, double temperature) throws Exception {
        String base = settings.llmBaseUrl();
        String apiKey = settings.llmKey();
        String model = settings.llmModel();
        if (base.isEmpty()) throw new EngineException("未配置接口地址，请到「引擎设置」填写");
        if (model.isEmpty()) throw new EngineException("未配置模型名称，请到「引擎设置」填写");
        if (apiKey.isEmpty()) throw new EngineException("未配置 API Key，请到「引擎设置」填写");

        JSONObject payload = new JSONObject();
        payload.put("model", model);
        payload.put("temperature", temperature);
        payload.put("stream", false);

        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "system").put("content", system));
        messages.put(new JSONObject().put("role", "user").put("content", user));
        payload.put("messages", messages);

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Authorization", "Bearer " + apiKey);
        Http.Response response = Http.postJson(endpoint(base), headers, payload.toString());
        if (!response.ok()) throw new EngineException(httpError(response));

        JSONObject root = new JSONObject(response.body);
        JSONArray choices = root.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            throw new EngineException("大模型返回中没有 choices");
        }
        JSONObject message = choices.getJSONObject(0).optJSONObject("message");
        String content = extractContent(message);
        if (content == null || content.trim().isEmpty()) {
            throw new EngineException("大模型返回了空内容");
        }
        return content;
    }

    private static String endpoint(String base) {
        String value = base.trim();
        while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
        if (value.endsWith("/chat/completions")) return value;
        return value + "/chat/completions";
    }

    private static String defaultPrompt(String target) {
        String language = "zh".equals(target) ? "简体中文" : "英文";
        return "你是专业的中英翻译引擎。把用户提供的内容翻译成" + language
                + "。只输出译文，不要解释，不要加引号，不要附原文或拼音。保持原有段落与换行。";
    }

    private static String extractContent(JSONObject message) {
        if (message == null) return null;
        Object content = message.opt("content");
        if (content instanceof String) return (String) content;
        if (content instanceof JSONArray) {
            StringBuilder builder = new StringBuilder();
            JSONArray parts = (JSONArray) content;
            for (int i = 0; i < parts.length(); i++) {
                JSONObject part = parts.optJSONObject(i);
                if (part != null && "text".equals(part.optString("type"))) {
                    builder.append(part.optString("text"));
                }
            }
            return builder.toString();
        }
        return null;
    }

    private static String httpError(Http.Response response) {
        String message = null;
        try {
            JSONObject root = new JSONObject(response.body);
            JSONObject error = root.optJSONObject("error");
            message = error != null ? error.optString("message", null) : root.optString("message", null);
        } catch (Exception ignored) {
        }
        if (message == null || message.isEmpty()) {
            message = response.body.length() > 160 ? response.body.substring(0, 160) : response.body;
        }
        return "接口错误 HTTP " + response.code + (message.isEmpty() ? "" : "：" + message);
    }
}
