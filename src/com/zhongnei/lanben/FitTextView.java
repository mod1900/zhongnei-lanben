package com.zhongnei.lanben;

import android.content.Context;
import android.text.Layout;
import android.view.View;
import android.widget.TextView;

public class FitTextView extends TextView {
    public FitTextView(Context context) {
        super(context);
    }

    @Override
    protected void onMeasure(int i, int i2) {
        super.onMeasure(i, i2);
        int measuredHeight = getMeasuredHeight();
        int iRequiredHeight = requiredHeight();
        if (iRequiredHeight <= 0 || iRequiredHeight <= measuredHeight) {
            return;
        }
        if (View.MeasureSpec.getMode(i2) == 1073741824) {
            iRequiredHeight = Math.min(iRequiredHeight, View.MeasureSpec.getSize(i2));
        }
        if (iRequiredHeight > getMeasuredHeight()) {
            setMeasuredDimension(getMeasuredWidth(), iRequiredHeight);
        }
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (i == i3 || requiredHeight() <= i2) {
            return;
        }
        requestLayout();
    }

    private int requiredHeight() {
        Layout layout = getLayout();
        if (layout == null) {
            return 0;
        }
        return layout.getHeight() + getCompoundPaddingTop() + getCompoundPaddingBottom();
    }
}
