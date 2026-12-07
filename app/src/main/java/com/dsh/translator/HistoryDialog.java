package com.dsh.translator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 最近的翻译历史，点一条回填到主界面或浮窗。 */
public final class HistoryDialog {
    public interface OnPick {
        void onPick(HistoryStore.Item item);
    }

    private HistoryDialog() {
    }

    public static void show(final Activity activity, final Palette palette,
                            final HistoryStore store, final OnPick onPick) {
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.round(palette.surface, Ui.dp(activity, 18)));
        card.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 10));

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(activity);
        title.setText("翻译历史");
        title.setTextColor(palette.text);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        final TextView clear = new TextView(activity);
        clear.setText("清空");
        clear.setTextColor(palette.error);
        clear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        clear.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 10), dp(activity, 6));
        header.addView(clear);

        ImageButton close = new ImageButton(activity);
        close.setImageResource(R.drawable.ic_close);
        close.setBackgroundColor(Color.TRANSPARENT);
        close.setPadding(dp(activity, 6), dp(activity, 6), dp(activity, 6), dp(activity, 6));
        close.setColorFilter(palette.textSecondary);
        close.setContentDescription("关闭历史");
        close.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 32));
        closeParams.setMarginStart(dp(activity, 2));
        header.addView(close, closeParams);
        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        scrollParams.topMargin = dp(activity, 6);
        card.addView(scroll, scrollParams);

        fillList(list, activity, palette, store, dialog, onPick);

        clear.setOnClickListener(v -> new AlertDialog.Builder(activity)
                .setTitle("清空翻译历史")
                .setMessage("全部历史记录将被删除，且不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (d, which) -> {
                    store.clear();
                    fillList(list, activity, palette, store, dialog, onPick);
                })
                .show());

        dialog.setContentView(card);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.4f);
        }
        dialog.show();
        if (window != null) {
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (Ui.screenWidth(activity) * 0.9f);
            params.height = (int) (Ui.screenHeight(activity) * 0.6f);
            params.gravity = Gravity.CENTER;
            window.setAttributes(params);
        }
    }

    private static void fillList(final LinearLayout list, final Activity activity, final Palette palette,
                                 final HistoryStore store, final Dialog dialog, final OnPick onPick) {
        list.removeAllViews();
        List<HistoryStore.Item> items = store.recent();
        if (items.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText("还没有翻译历史");
            empty.setTextColor(palette.textSecondary);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(activity, 40), 0, dp(activity, 40));
            list.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        for (int i = 0; i < items.size(); i++) {
            final HistoryStore.Item item = items.get(i);

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));
            row.setBackground(Ui.ripple(activity, Ui.round(0x00000000, dp(activity, 10)),
                    Palette.alpha(palette.accent, 30)));

            TextView meta = new TextView(activity);
            meta.setText(format.format(new Date(item.time)) + "   →   " + Langs.name(item.target));
            meta.setTextColor(palette.textSecondary);
            meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            row.addView(meta);

            TextView source = new TextView(activity);
            source.setText(item.source);
            source.setTextColor(palette.text);
            source.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            source.setMaxLines(2);
            source.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams sourceParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sourceParams.topMargin = dp(activity, 3);
            row.addView(source, sourceParams);

            row.setOnClickListener(v -> {
                dialog.dismiss();
                onPick.onPick(item);
            });
            list.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            if (i < items.size() - 1) {
                View divider = new View(activity);
                divider.setBackgroundColor(palette.border);
                LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
                dividerParams.setMarginStart(dp(activity, 10));
                dividerParams.setMarginEnd(dp(activity, 10));
                list.addView(divider, dividerParams);
            }
        }
    }

    private static int dp(Activity activity, float value) {
        return Ui.dp(activity, value);
    }
}
