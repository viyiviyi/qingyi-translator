package com.dsh.translator;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.dsh.translator.engine.Engine;
import com.dsh.translator.engine.LlmEngine;

import java.util.Collections;
import java.util.List;

public class EngineSettingsActivity extends Activity {
    private Settings settings;
    private Palette palette;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new Settings(this);
        palette = Palette.of(settings);
        Ui.applySystemBars(this, palette);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(palette.bg);
        root.setFitsSystemWindows(true);

        root.addView(buildHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        buildContent();
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 16), 0);

        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_arrow_back);
        back.setBackgroundColor(0x00000000);
        back.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        Ui.tint(back, palette.text);
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        TextView title = new TextView(this);
        title.setText("引擎设置");
        title.setTextColor(palette.text);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.setMarginStart(Ui.dp(this, 8));
        header.addView(title, titleParams);
        return header;
    }

    private void buildContent() {
        content.removeAllViews();
        content.addView(concurrencyCard());
        content.addView(enginesCard());
        content.addView(llmCard());
        content.addView(bingInfoCard());
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        card.setBackground(Ui.round(palette.surface, Ui.dp(this, 18), Ui.dp(this, 1), palette.border));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 14);
        card.setLayoutParams(params);
        return card;
    }

    private TextView title(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(palette.text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private TextView subtitle(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(palette.textSecondary);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        view.setLineSpacing(Ui.dp(this, 2), 1f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 4);
        view.setLayoutParams(params);
        return view;
    }

    private void tintSeekBar(SeekBar bar) {
        bar.setProgressTintList(ColorStateList.valueOf(palette.accent));
        bar.setThumbTintList(ColorStateList.valueOf(palette.accent));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(palette.border));
    }

    private LinearLayout concurrencyCard() {
        LinearLayout card = card();
        card.addView(title("并发查询"));
        card.addView(subtitle("同时查询的引擎数。超出上限时，当前选中的引擎优先，其余按显示顺序排队。"));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = Ui.dp(this, 10);

        SeekBar bar = new SeekBar(this);
        bar.setMax(4);
        bar.setProgress(settings.concurrency() - 1);
        tintSeekBar(bar);
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView value = new TextView(this);
        value.setTextColor(palette.accent);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setText(settings.concurrency() + " 个");
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                Ui.dp(this, 56), ViewGroup.LayoutParams.WRAP_CONTENT);
        valueParams.setMarginStart(Ui.dp(this, 8));
        value.setGravity(Gravity.END);
        row.addView(value, valueParams);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int count = progress + 1;
                settings.setConcurrency(count);
                value.setText(count + " 个");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        card.addView(row, rowParams);
        return card;
    }

    private LinearLayout enginesCard() {
        LinearLayout card = card();
        card.addView(title("翻译引擎"));
        card.addView(subtitle("开关控制是否启用；箭头调整显示顺序，也决定并发不足时的查询顺序。"));

        List<String> order = settings.order();
        for (int i = 0; i < order.size(); i++) {
            card.addView(engineRow(order.get(i), i, order.size()));
        }
        return card;
    }

    private View engineRow(String id, int index, int total) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(Engines.name(id));
        name.setTextColor(palette.text);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        TextView desc = new TextView(this);
        desc.setText(engineDescription(id));
        desc.setTextColor(palette.textSecondary);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        info.addView(name);
        info.addView(desc);
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        ImageButton up = smallIcon(R.drawable.ic_arrow_up, index > 0);
        up.setOnClickListener(v -> moveEngine(id, index, -1));
        ImageButton down = smallIcon(R.drawable.ic_arrow_down, index < total - 1);
        down.setOnClickListener(v -> moveEngine(id, index, 1));
        row.addView(up);
        row.addView(down);

        Switch toggle = new Switch(this);
        toggle.setChecked(settings.isEnabled(id));
        Ui.styleSwitch(toggle, palette);
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toggleParams.setMarginStart(Ui.dp(this, 6));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (settings.isEnabled(id) == isChecked) return;
            settings.setEnabled(id, isChecked);
            content.post(this::buildContent);
        });
        row.addView(toggle, toggleParams);
        return row;
    }

    private String engineDescription(String id) {
        if (Settings.LLM.equals(id)) {
            return settings.llmKey().isEmpty() ? "OpenAI 兼容接口 · 未配置" : "OpenAI 兼容接口 · 已配置";
        }
        return "免费必应接口 · 无需配置";
    }

    private ImageButton smallIcon(int drawable, boolean enabled) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(drawable);
        button.setBackgroundColor(0x00000000);
        button.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        Ui.tint(button, enabled ? palette.textSecondary : Palette.alpha(palette.textSecondary, 70));
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
        button.setContentDescription(drawable == R.drawable.ic_arrow_up ? "上移" : "下移");
        button.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        return button;
    }

    private void moveEngine(String id, int index, int delta) {
        List<String> order = settings.order();
        int target = index + delta;
        if (index < 0 || target < 0 || target >= order.size()) return;
        Collections.swap(order, index, target);
        settings.setOrder(order);
        content.post(this::buildContent);
    }

    private LinearLayout llmCard() {
        LinearLayout card = card();
        card.addView(title("大模型接口"));
        card.addView(subtitle("OpenAI 兼容协议，请求 {接口地址}/chat/completions。留空则使用内置翻译提示词。"));

        EditText baseUrl = field("接口地址，例如 https://api.openai.com/v1", settings.llmBaseUrl());
        baseUrl.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        bind(baseUrl, settings::setLlmBaseUrl);
        card.addView(baseUrl);

        EditText model = field("模型名称，例如 gpt-4o-mini", settings.llmModel());
        model.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        bind(model, settings::setLlmModel);
        card.addView(model);

        EditText key = field("API Key", settings.llmKey());
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        bind(key, settings::setLlmKey);
        card.addView(key);

        EditText prompt = field("自定义系统提示词（可选）", settings.llmPrompt());
        prompt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        prompt.setSingleLine(false);
        prompt.setMinLines(2);
        prompt.setGravity(Gravity.TOP | Gravity.START);
        bind(prompt, settings::setLlmPrompt);
        card.addView(prompt);

        LinearLayout testRow = new LinearLayout(this);
        testRow.setOrientation(LinearLayout.HORIZONTAL);
        testRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams testRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testRowParams.topMargin = Ui.dp(this, 12);

        TextView test = new TextView(this);
        test.setText("测试连接");
        test.setTextColor(palette.accent);
        test.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        test.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        test.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        test.setBackground(Ui.round(palette.accentSoft, Ui.dp(this, 10)));
        testRow.addView(test);

        TextView status = new TextView(this);
        status.setTextColor(palette.textSecondary);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        status.setLineSpacing(Ui.dp(this, 2), 1f);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        statusParams.setMarginStart(Ui.dp(this, 10));
        testRow.addView(status, statusParams);
        card.addView(testRow, testRowParams);

        test.setOnClickListener(v -> testConnection(test, status));
        return card;
    }

    private EditText field(String hint, String value) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setText(value);
        field.setTextColor(palette.text);
        field.setHintTextColor(palette.textSecondary);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        field.setBackground(Ui.round(palette.surfaceAlt, Ui.dp(this, 12)));
        field.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        field.setSingleLine(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        field.setLayoutParams(params);
        return field;
    }

    private void bind(EditText field, final TextWriter writer) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                writer.write(s.toString());
            }
        });
    }

    private interface TextWriter {
        void write(String value);
    }

    private void testConnection(TextView button, TextView status) {
        button.setEnabled(false);
        status.setTextColor(palette.textSecondary);
        status.setText("正在请求…");
        new Thread(() -> {
            String message;
            boolean ok;
            try {
                Engine.Result result = new LlmEngine(this).translate("Hello, world!", "zh");
                message = "连接成功：" + result.text;
                ok = true;
            } catch (Exception e) {
                String detail = e.getMessage();
                if (detail == null || detail.trim().isEmpty()) detail = e.getClass().getSimpleName();
                message = "连接失败：" + detail;
                ok = false;
            }
            final String finalMessage = message;
            final boolean finalOk = ok;
            runOnUiThread(() -> {
                button.setEnabled(true);
                status.setTextColor(finalOk ? palette.success : palette.error);
                status.setText(finalMessage);
            });
        }).start();
    }

    private LinearLayout bingInfoCard() {
        LinearLayout card = card();
        card.addView(title("必应翻译"));
        card.addView(subtitle("使用 cn.bing.com 的免费网页翻译接口，不需要密钥。"
                + "首次请求会先取一次临时凭证，之后缓存复用；凭证失效会自动重取。"));
        return card;
    }
}
