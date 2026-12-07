package com.dsh.translator;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class AppSettingsActivity extends Activity {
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
        title.setText("软件设置");
        title.setTextColor(palette.text);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(Ui.dp(this, 8));
        header.addView(title, params);
        return header;
    }

    private void buildContent() {
        content.removeAllViews();
        content.addView(colorCard());
        content.addView(fontCard());
        content.addView(floatCard());
        content.addView(aboutCard());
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

    private Switch styledSwitch(boolean checked) {
        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        Ui.styleSwitch(toggle, palette);
        return toggle;
    }

    private LinearLayout colorCard() {
        LinearLayout card = card();
        card.addView(title("配色"));
        card.addView(subtitle("选择一个主题色，立即生效。"));

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams swatchRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swatchRowParams.topMargin = Ui.dp(this, 12);
        for (int i = 0; i < Palette.ACCENTS.length; i++) {
            final int index = i;
            TextView swatch = new TextView(this);
            boolean active = settings.accent() == i;
            swatch.setText(active ? "✓" : "");
            swatch.setGravity(Gravity.CENTER);
            swatch.setTextColor(0xFFFFFFFF);
            swatch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            android.graphics.drawable.GradientDrawable shape =
                    Ui.round(Palette.ACCENTS[i], Ui.dp(this, 20));
            shape.setStroke(Ui.dp(this, active ? 3 : 0), palette.text);
            swatch.setBackground(shape);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Ui.dp(this, 40), Ui.dp(this, 40));
            params.setMarginEnd(Ui.dp(this, 10));
            swatch.setLayoutParams(params);
            swatch.setOnClickListener(v -> {
                settings.setAccent(index);
                recreate();
            });
            swatches.addView(swatch);
        }
        card.addView(swatches, swatchRowParams);

        LinearLayout darkRow = new LinearLayout(this);
        darkRow.setOrientation(LinearLayout.HORIZONTAL);
        darkRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams darkParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        darkParams.topMargin = Ui.dp(this, 16);
        TextView darkLabel = new TextView(this);
        darkLabel.setText("深色模式");
        darkLabel.setTextColor(palette.text);
        darkLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        darkRow.addView(darkLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Switch dark = styledSwitch(settings.dark());
        dark.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (settings.dark() == isChecked) return;
            settings.setDark(isChecked);
            recreate();
        });
        darkRow.addView(dark);
        card.addView(darkRow, darkParams);
        return card;
    }

    private LinearLayout fontCard() {
        LinearLayout card = card();
        card.addView(title("字体大小"));
        card.addView(subtitle("输入框、译文和引擎状态文字一起缩放。"));

        TextView preview = new TextView(this);
        preview.setText("字体预览：你好，Hello");
        preview.setTextColor(palette.text);
        preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * settings.fontScale());
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewParams.topMargin = Ui.dp(this, 12);
        card.addView(preview, previewParams);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = Ui.dp(this, 8);

        SeekBar bar = new SeekBar(this);
        bar.setMax(70);
        int progress = Math.round(settings.fontScale() * 100) - 80;
        bar.setProgress(Math.max(0, Math.min(70, progress)));
        tintSeekBar(bar);
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView value = new TextView(this);
        value.setTextColor(palette.accent);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setGravity(Gravity.END);
        value.setText(Math.round(settings.fontScale() * 100) + "%");
        row.addView(value, new LinearLayout.LayoutParams(Ui.dp(this, 56), ViewGroup.LayoutParams.WRAP_CONTENT));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int valueProgress, boolean fromUser) {
                float scale = (80 + valueProgress) / 100f;
                settings.setFontScale(scale);
                preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * scale);
                value.setText(Math.round(scale * 100) + "%");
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

    private LinearLayout floatCard() {
        LinearLayout card = card();
        card.addView(title("浮窗"));
        card.addView(subtitle("在网页或其他应用里选中文字后，从菜单唤起「轻译」。"
                + "关闭浮窗则会直接打开主界面。"));

        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchParams.topMargin = Ui.dp(this, 12);
        TextView label = new TextView(this);
        label.setText("使用浮窗显示");
        label.setTextColor(palette.text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        switchRow.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Switch toggle = styledSwitch(settings.floatEnabled());
        switchRow.addView(toggle);
        card.addView(switchRow, switchParams);

        final TextView widthValue = new TextView(this);
        SeekBar widthBar = addSlider(card, "宽度", 55, 100, settings.floatWidth(), widthValue);
        final TextView heightValue = new TextView(this);
        SeekBar heightBar = addSlider(card, "高度", 35, 90, settings.floatHeight(), heightValue);

        widthBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int width = 55 + progress;
                settings.setFloatWidth(width);
                widthValue.setText(width + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        heightBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int height = 35 + progress;
                settings.setFloatHeight(height);
                heightValue.setText(height + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setFloatEnabled(isChecked);
            widthBar.setEnabled(isChecked);
            heightBar.setEnabled(isChecked);
            widthBar.setAlpha(isChecked ? 1f : 0.4f);
            heightBar.setAlpha(isChecked ? 1f : 0.4f);
        });
        widthBar.setEnabled(settings.floatEnabled());
        heightBar.setEnabled(settings.floatEnabled());
        widthBar.setAlpha(settings.floatEnabled() ? 1f : 0.4f);
        heightBar.setAlpha(settings.floatEnabled() ? 1f : 0.4f);
        return card;
    }

    /** 加一行「标签 + 滑杆 + 数值」，返回滑杆供调用方挂监听。 */
    private SeekBar addSlider(LinearLayout parent, String labelText, int min, int max, int initial,
                              TextView valueView) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 12);

        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextColor(palette.textSecondary);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        label.setPadding(0, 0, Ui.dp(this, 8), 0);
        row.addView(label);

        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, initial - min)));
        tintSeekBar(bar);
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        valueView.setTextColor(palette.accent);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        valueView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        valueView.setGravity(Gravity.END);
        valueView.setText(initial + "%");
        row.addView(valueView, new LinearLayout.LayoutParams(Ui.dp(this, 54), ViewGroup.LayoutParams.WRAP_CONTENT));

        parent.addView(row, params);
        return bar;
    }

    private LinearLayout aboutCard() {
        LinearLayout card = card();
        card.addView(title("关于"));
        card.addView(subtitle("轻译 1.0.12\n翻译引擎：必应（免费）+ 大模型（OpenAI 兼容）"));
        return card;
    }
}
