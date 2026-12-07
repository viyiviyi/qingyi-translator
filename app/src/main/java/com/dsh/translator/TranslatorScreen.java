package com.dsh.translator;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.dsh.translator.engine.BingEngine;
import com.dsh.translator.engine.Engine;
import com.dsh.translator.engine.LlmEngine;
import com.dsh.translator.engine.TranslationRunner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 翻译界面本体。主界面与划词浮窗加载的是同一份 activity_main 布局，
 * 这里统一处理输入、自动方向、多引擎结果卡片、状态栏与设置入口。
 */
public final class TranslatorScreen {
    private final Activity activity;
    private final View root;
    private final boolean floating;
    private final TranslationRunner runner = new TranslationRunner();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Integer> statuses = new HashMap<>();
    private final Map<String, String> results = new HashMap<>();
    private final Map<String, String> errors = new HashMap<>();

    private Settings settings;
    private Palette palette;
    private String selected = Settings.BING;
    private ResultBoard board;
    private ImageButton btnHistory;
    private ImageButton btnCopyInput;
    private HistoryStore history;
    private String lastSource;
    private String lastTarget;
    private String exclusive;
    private ScrollView resultsScroll;
    private boolean floatingInputActive;
    private boolean floatingEngineActive;

    private View inputArea;
    private LinearLayout resultsContainer;
    private LinearLayout statusBar;
    private HorizontalScrollView statusScroll;
    private EditText input;
    private TextView subtitle;
    private TextView title;
    private TextView btnTranslate;
    private TextView btnTarget;
    private ImageButton btnEngineSettings;
    private ImageButton btnAppSettings;
    private ImageButton btnSwapText;
    private ImageButton btnRefine;
    private View divider;

    private final ResultBoard.Listener boardListener = new ResultBoard.Listener() {
        @Override
        public void onSendToInput(String engineId, String text) {
            input.setText(text);
            input.setSelection(input.length());
            updateDirection();
        }

        @Override
        public void onCopy(String engineId, String text) {
            copyToClipboard(text);
        }

        @Override
        public void onSelect(String engineId) {
            selectEngine(engineId);
        }

        @Override
        public void onToggleExclusive(String engineId) {
            toggleExclusive(engineId);
        }

        @Override
        public void onEditorFocus(String engineId) {
            markEngineActive();
        }
    };

    public TranslatorScreen(Activity activity, View root, boolean floating) {
        this.activity = activity;
        this.root = root;
        this.floating = floating;
    }

    public void start() {
        settings = new Settings(activity);
        palette = Palette.of(settings);
        history = new HistoryStore(activity);
        BingEngine.warmup();
        root.setFitsSystemWindows(!floating);
        bindViews();
        board = new ResultBoard(activity, resultsContainer, boardListener, floating);
        wireEvents();
        applyTheme();
        selected = pickSelected();
        syncExclusive();
        updateDirection();
        updateFloatingSplit();
        rebuildChips();
        rebuildResultCards();

        if (!floating) {
            String draft = settings.draft();
            if (draft != null && !draft.isEmpty()) {
                input.setText(draft);
                input.setSelection(input.length());
            }
        }
        updateInputCopyVisibility();
    }

    public void resume() {
        if (settings == null) return;
        settings = new Settings(activity);
        palette = Palette.of(settings);
        selected = pickSelected();
        syncExclusive();
        applyTheme();
        updateDirection();
        rebuildChips();
        rebuildResultCards();
    }

    public void pause() {
        if (settings != null && !floating) {
            settings.setDraft(input.getText().toString());
        }
    }

    public void destroy() {
        runner.cancel();
    }

    /** 预填内容并自动翻译，用于划词唤起或外部传入文本。 */
    public void openWithText(String text) {
        if (TextUtils.isEmpty(text)) return;
        input.setText(text);
        input.setSelection(input.length());
        updateDirection();
        handler.postDelayed(this::translate, 250);
    }

    private void bindViews() {
        inputArea = root.findViewById(R.id.input_area);
        resultsContainer = root.findViewById(R.id.results_container);
        resultsScroll = root.findViewById(R.id.results_scroll);
        resultsScroll.addOnLayoutChangeListener((v, left, top, right, bottom,
                                                 oldLeft, oldTop, oldRight, oldBottom) -> {
            if (exclusive != null && board != null) {
                int fill = (bottom - top) - Ui.dp(activity, 6);
                if (fill > 0) board.setFillHeight(fill);
            }
        });
        statusBar = root.findViewById(R.id.status_bar);
        statusScroll = root.findViewById(R.id.status_scroll);
        input = root.findViewById(R.id.input);
        subtitle = root.findViewById(R.id.subtitle);
        title = root.findViewById(R.id.title);
        btnTranslate = root.findViewById(R.id.btn_translate);
        btnTarget = root.findViewById(R.id.btn_target);
        btnEngineSettings = root.findViewById(R.id.btn_engine_settings);
        btnAppSettings = root.findViewById(R.id.btn_app_settings);
        btnSwapText = root.findViewById(R.id.btn_swap_text);
        btnRefine = root.findViewById(R.id.btn_refine);
        btnHistory = root.findViewById(R.id.btn_history);
        btnCopyInput = root.findViewById(R.id.btn_copy_input);
        divider = root.findViewById(R.id.divider);
    }

    private void wireEvents() {
        btnEngineSettings.setOnClickListener(v ->
                activity.startActivity(new Intent(activity, EngineSettingsActivity.class)));
        btnAppSettings.setOnClickListener(v ->
                activity.startActivity(new Intent(activity, AppSettingsActivity.class)));
        btnTranslate.setOnClickListener(v -> translate());
        btnSwapText.setOnClickListener(v -> swapFirstResult());
        btnRefine.setOnClickListener(v -> refineSource());
        btnCopyInput.setOnClickListener(v -> copyInput());
        btnHistory.setOnClickListener(v -> HistoryDialog.show(activity, palette, history, this::applyHistory));
        btnTarget.setClickable(false);
        input.setOnFocusChangeListener((v, hasFocus) -> {
            if (!floating) return;
            floatingInputActive = hasFocus;
            if (hasFocus) floatingEngineActive = false;
            updateFloatingSplit();
        });
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateDirection();
                updateInputCopyVisibility();
            }
        });
    }

    private void applyTheme() {
        float scale = settings.fontScale();
        if (floating) {
            root.setBackground(Ui.round(palette.bg, Ui.dp(activity, 20)));
            statusScroll.setBackgroundColor(Color.TRANSPARENT);
        } else {
            Ui.applySystemBars(activity, palette);
            root.setBackgroundColor(palette.bg);
            statusScroll.setBackgroundColor(palette.bg);
        }
        title.setTextColor(palette.text);
        subtitle.setTextColor(palette.textSecondary);

        Ui.tint(btnEngineSettings, palette.text);
        Ui.tint(btnAppSettings, palette.text);

        input.setBackground(Ui.round(palette.surface, Ui.dp(activity, 16),
                Ui.dp(activity, 1), palette.border));
        input.setTextColor(palette.text);
        input.setHintTextColor(palette.textSecondary);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f * scale);

        btnTranslate.setBackground(Ui.round(palette.accent, Ui.dp(activity, 18)));
        btnTranslate.setTextColor(Color.WHITE);
        btnTranslate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f * scale);

        int ripple = Palette.alpha(palette.text, 40);
        btnSwapText.setBackground(Ui.rippleCircle(activity, palette.surfaceAlt, ripple));
        Ui.tint(btnSwapText, palette.text);
        btnRefine.setBackground(Ui.rippleCircle(activity, palette.surfaceAlt, ripple));
        Ui.tint(btnRefine, palette.accent);
        Ui.tint(btnCopyInput, palette.textSecondary);

        btnTarget.setBackground(Ui.round(palette.accentSoft, Ui.dp(activity, 16)));
        btnTarget.setTextColor(palette.accent);
        btnTarget.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scale);

        divider.setBackgroundColor(palette.border);
        Ui.tint(btnHistory, palette.textSecondary);
        if (board != null) board.style(palette, scale);
        updateRefineVisibility();
        refreshAllChips();
    }

    private List<String> enabledEngines() {
        List<String> list = new ArrayList<>();
        for (String id : settings.order()) {
            if (settings.isEnabled(id)) list.add(id);
        }
        return list;
    }

    private String pickSelected() {
        List<String> enabled = enabledEngines();
        String current = settings.selected();
        if (!enabled.isEmpty() && !enabled.contains(current)) {
            current = enabled.get(0);
            settings.setSelected(current);
        }
        return current;
    }

    private void updateInputCopyVisibility() {
        if (btnCopyInput == null) return;
        btnCopyInput.setVisibility(input.getText().length() > 0 ? View.VISIBLE : View.GONE);
    }

    private void copyInput() {
        String text = input.getText().toString();
        if (text.isEmpty()) {
            toast("输入区没有内容");
            return;
        }
        ClipboardManager manager = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        manager.setPrimaryClip(ClipData.newPlainText("source", text));
        toast("已复制原文");
    }

    private void updateDirection() {
        String target = Langs.targetFor(input.getText().toString(), settings.target());
        boolean toChinese = Langs.ZH.equals(target);
        subtitle.setText(toChinese ? "英文 → 中文" : "中文 → English");
        btnTarget.setText(toChinese ? "中文" : "English");
        btnTarget.setContentDescription("目标语言（自动识别）：" + (toChinese ? "中文" : "English"));
    }

    private void rebuildChips() {
        statusBar.removeAllViews();
        List<String> enabled = enabledEngines();
        if (enabled.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText("未启用翻译引擎，请点右上角「引擎设置」启用");
            empty.setTextColor(palette.textSecondary);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f * settings.fontScale());
            statusBar.addView(empty);
            return;
        }
        for (String id : enabled) {
            TextView chip = new TextView(activity);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(activity, 26));
            params.setMarginEnd(Ui.dp(activity, 5));
            chip.setLayoutParams(params);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(activity, 10), 0, Ui.dp(activity, 10), 0);
            chip.setTag(id);
            chip.setOnClickListener(v -> selectEngine((String) v.getTag()));
            statusBar.addView(chip);
            styleChip(chip, id);
        }
    }

    private void styleChip(TextView chip, String id) {
        int status = statuses.containsKey(id) ? statuses.get(id) : ResultBoard.ST_IDLE;
        android.graphics.drawable.GradientDrawable shape = Ui.round(
                palette.statusBackground(status), Ui.dp(activity, 13));
        if (id.equals(selected)) {
            shape.setStroke(Ui.dp(activity, 1.2f), palette.accent);
        }
        chip.setBackground(shape);
        chip.setTextColor(palette.statusForeground(status));
        chip.setTypeface(Typeface.DEFAULT, id.equals(selected) ? Typeface.BOLD : Typeface.NORMAL);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f * settings.fontScale());
        chip.setText(Engines.name(id) + " · " + ResultBoard.statusLabel(status));
    }

    private void refreshChip(String id) {
        if (statusBar == null) return;
        for (int i = 0; i < statusBar.getChildCount(); i++) {
            View child = statusBar.getChildAt(i);
            if (child instanceof TextView && id.equals(child.getTag())) {
                styleChip((TextView) child, id);
                return;
            }
        }
    }

    private void refreshAllChips() {
        if (statusBar == null) return;
        for (int i = 0; i < statusBar.getChildCount(); i++) {
            View child = statusBar.getChildAt(i);
            if (child instanceof TextView && child.getTag() instanceof String) {
                styleChip((TextView) child, (String) child.getTag());
            }
        }
    }

    private void selectEngine(String id) {
        markEngineActive();
        if (exclusive != null && !id.equals(exclusive)) {
            exclusive = null;
            settings.setExclusive(null);
        }
        selected = id;
        settings.setSelected(id);
        refreshAllChips();
        if (board != null) board.setSelected(id);
        rebuildResultCards();
    }

    private void markEngineActive() {
        if (!floating) return;
        floatingEngineActive = true;
        floatingInputActive = false;
        updateFloatingSplit();
    }

    /** 浮窗里按输入/引擎激活状态调整上下区域比例。 */
    private void updateFloatingSplit() {
        if (!floating || inputArea == null || resultsScroll == null) return;
        int inputWeight = 1;
        int resultWeight = 1;
        if (floatingInputActive) {
            inputWeight = 2;
            resultWeight = 1;
        } else if (floatingEngineActive) {
            inputWeight = 1;
            resultWeight = 2;
        }
        ViewGroup.LayoutParams inputParams = inputArea.getLayoutParams();
        ViewGroup.LayoutParams resultParams = resultsScroll.getLayoutParams();
        if (!(inputParams instanceof LinearLayout.LayoutParams)
                || !(resultParams instanceof LinearLayout.LayoutParams)) return;
        LinearLayout.LayoutParams in = (LinearLayout.LayoutParams) inputParams;
        LinearLayout.LayoutParams out = (LinearLayout.LayoutParams) resultParams;
        if (in.weight == inputWeight && out.weight == resultWeight) return;
        in.weight = inputWeight;
        out.weight = resultWeight;
        inputArea.setLayoutParams(in);
        resultsScroll.setLayoutParams(out);
    }

    private List<String> visibleEngines() {
        List<String> enabled = enabledEngines();
        if (exclusive != null && enabled.contains(exclusive)) {
            return Collections.singletonList(exclusive);
        }
        return enabled;
    }

    private void toggleExclusive(String engineId) {
        if (engineId == null) return;
        markEngineActive();
        if (engineId.equals(exclusive)) {
            exclusive = null;
        } else {
            exclusive = engineId;
            selected = engineId;
            settings.setSelected(engineId);
        }
        settings.setExclusive(exclusive);
        refreshAllChips();
        rebuildResultCards();
    }

    /** 启动、返回界面时把持久化的独占状态恢复出来，并校验引擎仍启用。 */
    private void syncExclusive() {
        String saved = settings.exclusive();
        exclusive = Settings.isKnown(saved) ? saved : null;
        if (exclusive != null && !enabledEngines().contains(exclusive)) {
            exclusive = null;
            settings.setExclusive(null);
        } else if (exclusive != null) {
            selected = exclusive;
            settings.setSelected(exclusive);
        }
    }

    private void rebuildResultCards() {
        if (board == null) return;
        List<String> enabled = enabledEngines();
        if (exclusive != null && !enabled.contains(exclusive)) {
            exclusive = null;
            settings.setExclusive(null);
        }
        List<String> visible = visibleEngines();
        int fill = 0;
        if (exclusive != null && resultsScroll != null) {
            fill = resultsScroll.getHeight() - Ui.dp(activity, 6);
            if (fill <= 0) {
                resultsScroll.post(() -> {
                    if (exclusive != null && resultsScroll.getHeight() > 0) rebuildResultCards();
                });
            }
        }
        board.setExclusive(exclusive, fill);
        boolean untouched = statuses.isEmpty() && results.isEmpty() && errors.isEmpty();
        board.show(exclusive != null ? visible : (untouched ? new ArrayList<>() : visible),
                statuses, results, errors, selected);
        updateRefineVisibility();
    }

    /** 只有大模型独占且已经有成功译文时，才显示「调整原文」按钮。 */
    private void updateRefineVisibility() {
        if (btnRefine == null) return;
        Integer status = statuses.get(Settings.LLM);
        boolean show = exclusive != null
                && Settings.LLM.equals(exclusive)
                && results.get(Settings.LLM) != null
                && status != null
                && status == ResultBoard.ST_SUCCESS;
        btnRefine.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void translate() {
        String text = input.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            toast("请输入要翻译的内容");
            return;
        }
        List<String> enabled = enabledEngines();
        if (enabled.isEmpty()) {
            toast("请先在「引擎设置」中启用翻译引擎");
            return;
        }
        if (exclusive != null && !enabled.contains(exclusive)) {
            exclusive = null;
            settings.setExclusive(null);
        }
        String detected = Langs.detect(text);
        if (detected != null) settings.setTarget(Langs.opposite(detected));
        updateDirection();

        hideKeyboard();
        final List<String> runOrder = exclusive != null
                ? new ArrayList<>(Collections.singletonList(exclusive))
                : new ArrayList<>(enabled);
        selected = exclusive != null ? exclusive : pickSelected();
        settings.setSelected(selected);
        results.clear();
        errors.clear();
        statuses.clear();
        for (String id : enabled) statuses.put(id, ResultBoard.ST_IDLE);
        for (String id : runOrder) statuses.put(id, ResultBoard.ST_WAIT);
        refreshAllChips();
        rebuildResultCards();

        final int gen = runner.begin(settings.concurrency());
        final AtomicInteger remaining = new AtomicInteger(runOrder.size());
        final TranslationRunner.Listener listener = new TranslationRunner.Listener() {
            @Override
            public void onStart(String engineId) {
                statuses.put(engineId, ResultBoard.ST_RUNNING);
                refreshChip(engineId);
                board.update(engineId, ResultBoard.ST_RUNNING, null, null, selected);
                updateRefineVisibility();
            }

            @Override
            public void onResult(String engineId, String translated) {
                statuses.put(engineId, ResultBoard.ST_SUCCESS);
                results.put(engineId, translated);
                errors.remove(engineId);
                refreshChip(engineId);
                board.update(engineId, ResultBoard.ST_SUCCESS, translated, null, selected);
                updateRefineVisibility();
            }

            @Override
            public void onError(String engineId, String message) {
                statuses.put(engineId, ResultBoard.ST_ERROR);
                errors.put(engineId, message);
                refreshChip(engineId);
                board.update(engineId, ResultBoard.ST_ERROR, null, message, selected);
                updateRefineVisibility();
            }
        };

        final String target = settings.target();
        lastSource = text;
        lastTarget = target;
        for (final String id : runOrder) {
            Engine engine = Engines.create(activity, id);
            runner.submit(gen, engine, text, target, listener, () -> {
                if (remaining.decrementAndGet() == 0) onAllFinished();
            });
        }
    }

    private void onAllFinished() {
        boolean anySuccess = false;
        for (String id : enabledEngines()) {
            Integer status = statuses.get(id);
            if (status != null && status == ResultBoard.ST_SUCCESS) anySuccess = true;
        }
        if (anySuccess) {
            if (history != null && lastSource != null && lastTarget != null) {
                history.add(lastSource, lastTarget, new HashMap<>(results), new HashMap<>(errors));
            }
        } else {
            toast("所有引擎都翻译失败，点状态栏可查看原因");
        }
    }

    /** 从历史回填：恢复原文、方向、各引擎结果与状态。 */
    private void applyHistory(HistoryStore.Item item) {
        if (item == null) return;
        input.setText(item.source);
        input.setSelection(input.length());
        settings.setTarget(item.target);
        statuses.clear();
        results.clear();
        errors.clear();
        for (String id : enabledEngines()) {
            String result = item.results.get(id);
            String error = item.errors.get(id);
            if (result != null && !result.trim().isEmpty()) {
                results.put(id, result);
                statuses.put(id, ResultBoard.ST_SUCCESS);
            } else if (error != null && !error.trim().isEmpty()) {
                errors.put(id, error);
                statuses.put(id, ResultBoard.ST_ERROR);
            } else {
                statuses.put(id, ResultBoard.ST_IDLE);
            }
        }
        selected = pickSelected();
        updateDirection();
        rebuildChips();
        rebuildResultCards();
    }

    /** 让大模型根据原输入、原译文和用户改后的译文，反推原文应该怎么改。 */
    private void refineSource() {
        if (exclusive == null || !Settings.LLM.equals(exclusive)) {
            toast("请先独占大模型的结果");
            return;
        }
        final String source = input.getText().toString().trim();
        final String original = results.get(Settings.LLM);
        final String edited = board == null ? null : board.getEditedResult(Settings.LLM);
        if (source.isEmpty()) {
            toast("输入区没有原文");
            return;
        }
        if (original == null || edited == null || edited.trim().isEmpty()) {
            toast("当前没有可调整的大模型译文");
            return;
        }
        final String target = settings.target();
        btnRefine.setEnabled(false);
        toast("正在让大模型调整原文…");
        new Thread(() -> {
            String adjusted = null;
            String error = null;
            try {
                adjusted = new LlmEngine(activity).refineSource(source, original, edited, target);
            } catch (Exception e) {
                error = e.getMessage();
                if (error == null || error.trim().isEmpty()) error = e.getClass().getSimpleName();
            }
            final String resultText = adjusted;
            final String errorText = error;
            activity.runOnUiThread(() -> {
                btnRefine.setEnabled(true);
                if (errorText != null) {
                    toast("调整失败：" + errorText);
                    return;
                }
                if (resultText == null || resultText.trim().isEmpty()) {
                    toast("大模型没有返回调整后的原文");
                    return;
                }
                input.setText(resultText.trim());
                input.setSelection(input.length());
                statuses.clear();
                results.clear();
                errors.clear();
                selected = exclusive;
                refreshAllChips();
                rebuildResultCards();
                toast("已按修改后的译文调整原文，可重新翻译");
            });
        }).start();
    }

    /** 交换按钮：把第一条成功译文与输入内容真正互换。 */
    private void swapFirstResult() {
        String engineId = null;
        String translated = null;
        for (String id : visibleEngines()) {
            String text = results.get(id);
            if (text != null && !text.trim().isEmpty()) {
                engineId = id;
                translated = text;
                break;
            }
        }
        if (engineId == null) {
            toast("还没有可交换的译文");
            return;
        }
        String oldInput = input.getText().toString();
        input.setText(translated);
        input.setSelection(input.length());

        statuses.clear();
        results.clear();
        errors.clear();
        if (!oldInput.trim().isEmpty()) {
            results.put(engineId, oldInput);
            statuses.put(engineId, ResultBoard.ST_SUCCESS);
        } else {
            statuses.put(engineId, ResultBoard.ST_IDLE);
        }
        selected = engineId;
        settings.setSelected(engineId);
        updateDirection();
        refreshAllChips();
        rebuildResultCards();
        toast("已交换上下内容");
    }

    private void copyToClipboard(String text) {
        if (text == null || text.trim().isEmpty()) return;
        ClipboardManager manager = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        manager.setPrimaryClip(ClipData.newPlainText("translation", text));
        toast("已复制译文");
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
