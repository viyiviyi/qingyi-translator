package com.dsh.translator;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * 从系统文本选择菜单唤起。浮窗里加载的就是主界面同一份布局，
 * 可以编辑、翻译、交换、切结果，只是窗口按设置缩到屏幕中间。
 */
public class ProcessTextActivity extends Activity {
    private TranslatorScreen screen;
    private Dialog dialog;
    private Settings settings;
    private int baseWidth;
    private int baseHeight;
    private int lastHeight = -1;
    private int lastGravity = -1;
    private int lastY = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new Settings(this);
        String text = extractText(getIntent());
        if (TextUtils.isEmpty(text)) {
            finish();
            return;
        }
        if (!settings.floatEnabled()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(MainActivity.EXTRA_TEXT, text);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
            return;
        }
        showFloating(text);
    }

    private String extractText(Intent intent) {
        if (intent == null) return null;
        CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        if (text == null) text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        return text == null ? null : text.toString().trim();
    }

    private void showFloating(String text) {
        dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View root = getLayoutInflater().inflate(R.layout.activity_main, null);
        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnDismissListener(d -> finish());

        screen = new TranslatorScreen(this, root, true);
        screen.start();
        screen.openWithText(text);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.45f);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        baseWidth = (int) (Ui.screenWidth(this) * settings.floatWidth() / 100f);
        baseHeight = (int) (Ui.screenHeight(this) * settings.floatHeight() / 100f);
        dialog.show();
        if (window != null) {
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = baseWidth;
            params.height = baseHeight;
            params.gravity = Gravity.CENTER;
            window.setAttributes(params);
            window.getDecorView().getViewTreeObserver()
                    .addOnGlobalLayoutListener(this::tuneDialogForKeyboard);
            window.getDecorView().post(this::tuneDialogForKeyboard);
        }
    }

    /** 键盘弹出时把浮窗缩到可见区域并贴到键盘上方。 */
    private void tuneDialogForKeyboard() {
        if (dialog == null || !dialog.isShowing()) return;
        Window window = dialog.getWindow();
        if (window == null) return;
        View decor = window.getDecorView();
        Rect rect = new Rect();
        decor.getWindowVisibleDisplayFrame(rect);
        int screenHeight = Ui.screenHeight(this);
        int keyboardHeight = screenHeight - rect.bottom;
        boolean imeVisible = keyboardHeight > Ui.dp(this, 120);

        int height = baseHeight;
        int gravity = Gravity.CENTER;
        int y = 0;
        if (imeVisible) {
            int top = rect.top > 0 ? rect.top : statusBarHeight();
            int available = rect.bottom - top - Ui.dp(this, 10);
            if (available < Ui.dp(this, 240)) available = Ui.dp(this, 240);
            height = Math.min(baseHeight, available);
            gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            y = top + Ui.dp(this, 4);
        }
        if (height == lastHeight && gravity == lastGravity && y == lastY) return;
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = baseWidth;
        params.height = height;
        params.gravity = gravity;
        params.y = y;
        window.setAttributes(params);
        lastHeight = height;
        lastGravity = gravity;
        lastY = y;
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : Ui.dp(this, 24);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen != null) screen.resume();
    }

    @Override
    protected void onPause() {
        if (screen != null) screen.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (screen != null) screen.destroy();
        super.onDestroy();
    }
}
