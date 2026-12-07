package com.dsh.translator;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.EditText;

/** 高度随内容增长，但不超过设定上限的多行输入框。 */
public class MaxHeightEditText extends EditText {
    private int maxHeightPx;

    public MaxHeightEditText(Context context) {
        super(context);
    }

    public MaxHeightEditText(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public MaxHeightEditText(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setMaxHeightPx(int maxHeightPx) {
        this.maxHeightPx = maxHeightPx;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (maxHeightPx > 0) {
            int mode = MeasureSpec.getMode(heightMeasureSpec);
            int size = MeasureSpec.getSize(heightMeasureSpec);
            int cap = maxHeightPx;
            if (mode == MeasureSpec.AT_MOST) cap = Math.min(cap, size);
            heightMeasureSpec = MeasureSpec.makeMeasureSpec(cap, MeasureSpec.AT_MOST);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
