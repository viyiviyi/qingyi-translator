package com.dsh.translator;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 结果区：每个启用的引擎一张卡片，同时展示多份译文。
 * 大模型独占时卡片正文可编辑；每张卡片有独占、复制和发送到输入操作。
 */
public final class ResultBoard {
    public interface Listener {
        void onSendToInput(String engineId, String text);

        void onCopy(String engineId, String text);

        void onSelect(String engineId);

        void onToggleExclusive(String engineId);

        void onEditorFocus(String engineId);
    }

    public static final int ST_IDLE = 0;
    public static final int ST_WAIT = 1;
    public static final int ST_RUNNING = 2;
    public static final int ST_SUCCESS = 3;
    public static final int ST_ERROR = 4;

    private final Context context;
    private final LinearLayout container;
    private final Listener listener;
    private final boolean compact;
    private final LinkedHashMap<String, Card> cards = new LinkedHashMap<>();
    private Palette palette;
    private float scale = 1f;
    private String selected;
    private String exclusive;
    private int fillHeight;

    private static final class Card {
        String id;
        LinearLayout root;
        TextView title;
        TextView state;
        TextView body;
        MaxHeightScrollView bodyScroll;
        EditText editor;
        boolean editing;
        ImageButton exclusiveButton;
        ImageButton copy;
        ImageButton send;
        int status;
        String result;
        String error;
    }

    public ResultBoard(Context context, LinearLayout container, Listener listener, boolean compact) {
        this.context = context;
        this.container = container;
        this.listener = listener;
        this.compact = compact;
    }

    public void style(Palette palette, float scale) {
        this.palette = palette;
        this.scale = scale;
        for (Card card : cards.values()) {
            render(card, card.status, card.result, card.error);
        }
    }

    public void setExclusive(String engineId, int fillHeight) {
        this.exclusive = engineId;
        this.fillHeight = fillHeight;
    }

    /** 只调整独占卡片高度，不重建视图，避免编辑框失去焦点。 */
    public void setFillHeight(int fillHeight) {
        if (this.fillHeight == fillHeight) return;
        this.fillHeight = fillHeight;
        Card card = cards.get(exclusive);
        if (card != null) render(card, card.status, card.result, card.error);
    }

    public void show(List<String> ids, Map<String, Integer> statuses, Map<String, String> results,
                     Map<String, String> errors, String selected) {
        if (palette == null) throw new IllegalStateException("style() 必须在 show() 之前调用");
        container.removeAllViews();
        cards.clear();
        this.selected = selected;
        if (ids.isEmpty()) {
            TextView hint = new TextView(context);
            hint.setText("译文会显示在这里");
            hint.setTextColor(palette.textSecondary);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, (compact ? 13f : 15f) * scale);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, dp(36), 0, 0);
            container.addView(hint, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        for (String id : ids) {
            Card card = createCard(id);
            cards.put(id, card);
            container.addView(card.root);
            Integer status = statuses.get(id);
            render(card, status == null ? ST_IDLE : status, results.get(id), errors.get(id));
        }
    }

    public void update(String engineId, int status, String result, String error, String selected) {
        this.selected = selected;
        Card card = cards.get(engineId);
        if (card != null) render(card, status, result, error);
    }

    public void setSelected(String engineId) {
        this.selected = engineId;
        for (Card card : cards.values()) {
            render(card, card.status, card.result, card.error);
        }
    }

    /** 独占大模型时用户可能改过译文；取卡片当前显示文本。 */
    public String getEditedResult(String engineId) {
        Card card = cards.get(engineId);
        if (card == null) return null;
        if (card.editor.getVisibility() == View.VISIBLE) {
            return card.editor.getText().toString();
        }
        return card.result;
    }

    public static String statusLabel(int status) {
        switch (status) {
            case ST_WAIT:
                return "排队中";
            case ST_RUNNING:
                return "翻译中";
            case ST_SUCCESS:
                return "完成";
            case ST_ERROR:
                return "失败";
            default:
                return "就绪";
        }
    }

    private Card createCard(final String id) {
        Card card = new Card();
        card.id = id;
        card.root = new LinearLayout(context);
        card.root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rootParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rootParams.bottomMargin = dp(7);
        card.root.setLayoutParams(rootParams);
        card.root.setOnClickListener(v -> listener.onSelect(id));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        card.title = new TextView(context);
        card.title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.title.setTextColor(palette.text);
        header.addView(card.title);

        card.state = new TextView(context);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stateParams.setMarginStart(dp(6));
        header.addView(card.state, stateParams);

        View spacer = new View(context);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));

        card.exclusiveButton = iconButton(R.drawable.ic_exclusive);
        card.exclusiveButton.setOnClickListener(v -> listener.onToggleExclusive(card.id));
        card.copy = iconButton(R.drawable.ic_copy);
        card.copy.setColorFilter(palette.textSecondary);
        card.copy.setOnClickListener(v -> {
            String text = currentText(card);
            if (text != null && !text.trim().isEmpty()) listener.onCopy(card.id, text);
        });
        card.send = iconButton(R.drawable.ic_send_input);
        card.send.setColorFilter(palette.accent);
        card.send.setOnClickListener(v -> {
            String text = currentText(card);
            if (text != null && !text.trim().isEmpty()) listener.onSendToInput(card.id, text);
        });
        header.addView(card.exclusiveButton, new LinearLayout.LayoutParams(dp(26), dp(26)));
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(dp(26), dp(26));
        copyParams.setMarginStart(dp(8));
        header.addView(card.copy, copyParams);
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(dp(26), dp(26));
        sendParams.setMarginStart(dp(8));
        header.addView(card.send, sendParams);

        card.body = new TextView(context);
        card.body.setTextIsSelectable(true);
        card.body.setLineSpacing(dp(3), 1f);

        card.bodyScroll = new MaxHeightScrollView(context);
        card.bodyScroll.setFillViewport(false);
        card.bodyScroll.setVerticalScrollBarEnabled(true);
        card.bodyScroll.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
        card.bodyScroll.addView(card.body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(4);

        card.editor = new EditText(context);
        card.editor.setGravity(Gravity.TOP | Gravity.START);
        card.editor.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.editor.setHint("可直接修改译文，再点翻译右侧 ↑ 让大模型调整原文");
        card.editor.setContentDescription("编辑大模型译文");
        card.editor.setVerticalScrollBarEnabled(true);
        card.editor.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
        card.editor.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) listener.onEditorFocus(card.id);
        });
        card.editor.setVisibility(View.GONE);
        LinearLayout.LayoutParams editorParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        editorParams.topMargin = dp(4);

        card.root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.root.addView(card.bodyScroll, bodyParams);
        card.root.addView(card.editor, editorParams);
        card.root.setPadding(dp(compact ? 10 : 11), dp(compact ? 7 : 9),
                dp(compact ? 10 : 11), dp(compact ? 7 : 9));
        return card;
    }

    private String currentText(Card card) {
        if (card.editor.getVisibility() == View.VISIBLE) {
            return card.editor.getText().toString();
        }
        return card.result;
    }

    private ImageButton iconButton(int drawable) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(drawable);
        button.setBackgroundColor(0x00000000);
        button.setPadding(dp(4), dp(4), dp(4), dp(4));
        return button;
    }

    private void render(Card card, int status, String result, String error) {
        card.status = status;
        card.result = result;
        card.error = error;
        boolean isExclusive = card.id.equals(exclusive);
        boolean editable = isExclusive && Settings.LLM.equals(card.id)
                && status == ST_SUCCESS && result != null && !result.trim().isEmpty();

        card.title.setText(Engines.name(card.id));
        card.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, (compact ? 12f : 13.5f) * scale);
        card.state.setText(statusLabel(status));
        card.state.setTextSize(TypedValue.COMPLEX_UNIT_SP, (compact ? 10f : 11f) * scale);
        card.state.setTextColor(palette.statusForeground(status));

        int bodyColor;
        String bodyText;
        if (status == ST_ERROR) {
            bodyColor = palette.error;
            bodyText = error == null || error.trim().isEmpty() ? "翻译失败" : error;
        } else if (status == ST_RUNNING) {
            bodyColor = palette.textSecondary;
            bodyText = "正在翻译…";
        } else if (result != null && !result.trim().isEmpty()) {
            bodyColor = palette.text;
            bodyText = result;
        } else {
            bodyColor = palette.textSecondary;
            bodyText = status == ST_WAIT ? "排队等待中…" : "译文会显示在这里";
        }
        card.body.setText(bodyText);
        card.body.setTextColor(bodyColor);
        card.body.setTextSize(TypedValue.COMPLEX_UNIT_SP, (compact ? 14.5f : 16f) * scale);

        int maxBody = dp(240);
        if (isExclusive && fillHeight > 0) {
            maxBody = Math.max(dp(120), fillHeight - dp(56));
        }
        card.bodyScroll.setMaxHeightPx(maxBody);

        if (editable) {
            card.bodyScroll.setVisibility(View.GONE);
            card.editor.setVisibility(View.VISIBLE);
            card.editor.setTextColor(palette.text);
            card.editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, (compact ? 14.5f : 16f) * scale);
            card.editor.setHintTextColor(palette.textSecondary);
            card.editor.setBackground(Ui.round(palette.surfaceAlt, dp(10)));
            card.editor.setPadding(dp(8), dp(8), dp(8), dp(8));
            if (!card.editing) {
                card.editor.setText(result);
                card.editor.setSelection(result.length());
                card.editing = true;
            }
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.editor.getLayoutParams();
            if (fillHeight > 0) {
                params.height = 0;
                params.weight = 1;
            } else {
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                params.weight = 0;
            }
            card.editor.setLayoutParams(params);
        } else {
            card.editing = false;
            card.bodyScroll.setVisibility(View.VISIBLE);
            card.editor.setVisibility(View.GONE);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.editor.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            params.weight = 0;
            card.editor.setLayoutParams(params);
        }

        boolean hasResult = result != null && !result.trim().isEmpty();
        card.copy.setVisibility(hasResult ? View.VISIBLE : View.GONE);
        card.send.setVisibility(hasResult ? View.VISIBLE : View.GONE);
        card.copy.setContentDescription("复制译文：" + Engines.name(card.id));
        card.send.setContentDescription("发送到输入：" + Engines.name(card.id));
        card.exclusiveButton.setColorFilter(isExclusive ? palette.accent : palette.textSecondary);
        card.exclusiveButton.setContentDescription(
                (isExclusive ? "取消独占：" : "独占显示：") + Engines.name(card.id));

        GradientDrawable shape = Ui.round(palette.surface, dp(compact ? 12 : 14),
                dp(card.id.equals(selected) || isExclusive ? 1.5f : 1f),
                isExclusive || card.id.equals(selected) ? palette.accent : palette.border);
        card.root.setBackground(shape);
        card.root.setPadding(dp(compact ? 10 : 11), dp(compact ? 7 : 9),
                dp(compact ? 10 : 11), dp(compact ? 7 : 9));

        LinearLayout.LayoutParams rootParams = (LinearLayout.LayoutParams) card.root.getLayoutParams();
        if (isExclusive && fillHeight > 0) {
            rootParams.height = fillHeight;
        } else {
            rootParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        }
        card.root.setLayoutParams(rootParams);
    }

    private int dp(float value) {
        return Ui.dp(context, value);
    }
}
