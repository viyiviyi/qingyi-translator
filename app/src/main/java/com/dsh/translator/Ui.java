package com.dsh.translator;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.Switch;

public final class Ui {
    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static int screenWidth(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        return dm.widthPixels;
    }

    public static int screenHeight(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        return dm.heightPixels;
    }

    public static GradientDrawable round(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    public static GradientDrawable round(int color, float radius, int strokeWidth, int strokeColor) {
        GradientDrawable drawable = round(color, radius);
        if (strokeWidth > 0) drawable.setStroke(strokeWidth, strokeColor);
        return drawable;
    }

    /** 圆形按钮底：保留点击涟漪。 */
    public static Drawable rippleCircle(Context context, int fill, int rippleColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setShape(GradientDrawable.OVAL);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null);
    }

    public static Drawable ripple(Context context, Drawable content, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static void tint(ImageView view, int color) {
        view.setColorFilter(color);
    }

    /** 开关按选中态区分颜色，关的时候是灰的，不会看起来像开着。 */
    public static void styleSwitch(Switch toggle, Palette palette) {
        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new ColorStateList(states,
                new int[]{palette.accent, palette.textSecondary}));
        toggle.setTrackTintList(new ColorStateList(states,
                new int[]{Palette.alpha(palette.accent, 100), palette.border}));
    }

    public static void setVisible(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public static void applySystemBars(Activity activity, Palette palette) {
        Window window = activity.getWindow();
        window.setStatusBarColor(palette.bg);
        window.setNavigationBarColor(palette.bg);
        int flags = window.getDecorView().getSystemUiVisibility();
        if (palette.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }
}
