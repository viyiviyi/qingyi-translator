package com.dsh.translator;

import android.content.Context;

import com.dsh.translator.engine.BingEngine;
import com.dsh.translator.engine.Engine;
import com.dsh.translator.engine.LlmEngine;

public final class Engines {
    private Engines() {
    }

    public static Engine create(Context context, String id) {
        if (Settings.LLM.equals(id)) return new LlmEngine(context);
        return new BingEngine();
    }

    public static String name(String id) {
        return Settings.LLM.equals(id) ? "大模型" : "必应";
    }

    public static String description(String id) {
        return Settings.LLM.equals(id) ? "OpenAI 兼容接口，需自行配置" : "免费必应接口，无需配置";
    }
}
