package com.zhongnei.lanben;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

public class RowLayout extends ViewGroup {

    public static class LayoutParams extends ViewGroup.MarginLayoutParams {
        public boolean centerVertical;
        public float weight;

        public LayoutParams(int i, int i2) {
            super(i, i2);
        }

        public LayoutParams(int i, int i2, float f) {
            super(i, i2);
            this.weight = f;
        }
    }

    public RowLayout(Context context) {
        super(context);
    }

    public static RowLayout create(Context context) {
        return new RowLayout(context);
    }

    @Override
    public LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(-2, -2);
    }

    @Override
    public LayoutParams generateLayoutParams(ViewGroup.LayoutParams layoutParams) {
        return layoutParams instanceof LayoutParams ? (LayoutParams) layoutParams : new LayoutParams(layoutParams.width, layoutParams.height);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams layoutParams) {
        return layoutParams instanceof LayoutParams;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = View.MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = View.MeasureSpec.getSize(widthMeasureSpec);
        int paddingLeft = getPaddingLeft();
        int paddingRight = getPaddingRight();
        int paddingTop = getPaddingTop();
        int paddingBottom = getPaddingBottom();
        int horizontalPadding = paddingLeft + paddingRight;
        int verticalPadding = paddingTop + paddingBottom;
        int childCount = getChildCount();
        int fixedWidth = 0;
        int maxHeight = 0;
        float totalWeight = 0.0f;

        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child == null || child.getVisibility() == View.GONE) {
                continue;
            }
            LayoutParams params = (LayoutParams) child.getLayoutParams();
            if (params.weight > 0.0f) {
                totalWeight += params.weight;
                continue;
            }
            child.measure(
                    getChildMeasureSpec(widthMeasureSpec, horizontalPadding + fixedWidth
                            + params.leftMargin + params.rightMargin, params.width),
                    getChildMeasureSpec(heightMeasureSpec, verticalPadding
                            + params.topMargin + params.bottomMargin, params.height));
            fixedWidth += child.getMeasuredWidth() + params.leftMargin + params.rightMargin;
            maxHeight = Math.max(maxHeight, child.getMeasuredHeight()
                    + params.topMargin + params.bottomMargin);
        }

        int remainingWidth = Math.max(0, widthSize - horizontalPadding - fixedWidth);
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child == null || child.getVisibility() == View.GONE) {
                continue;
            }
            LayoutParams params = (LayoutParams) child.getLayoutParams();
            if (params.weight <= 0.0f) {
                continue;
            }
            int allocatedWidth = totalWeight > 0.0f
                    ? (int) (remainingWidth * params.weight / totalWeight) : remainingWidth;
            int childWidth = Math.max(0, allocatedWidth - params.leftMargin - params.rightMargin);
            child.measure(
                    View.MeasureSpec.makeMeasureSpec(childWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            fixedWidth += allocatedWidth;
            maxHeight = Math.max(maxHeight, child.getMeasuredHeight()
                    + params.topMargin + params.bottomMargin);
        }

        int measuredWidth = widthMode == View.MeasureSpec.EXACTLY
                ? widthSize : Math.min(widthSize, horizontalPadding + fixedWidth);
        setMeasuredDimension(resolveSize(measuredWidth, widthMeasureSpec),
                resolveSize(verticalPadding + maxHeight, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean z, int i, int i2, int i3, int i4) {
        int paddingLeft = getPaddingLeft();
        int paddingTop = getPaddingTop();
        int measuredHeight = (getMeasuredHeight() - paddingTop) - getPaddingBottom();
        int childCount = getChildCount();
        for (int i5 = 0; i5 < childCount; i5++) {
            View childAt = getChildAt(i5);
            if (childAt != null && childAt.getVisibility() != 8) {
                LayoutParams layoutParams = (LayoutParams) childAt.getLayoutParams();
                int i6 = paddingLeft + layoutParams.leftMargin;
                int measuredHeight2 = childAt.getMeasuredHeight();
                int iMax = layoutParams.topMargin + paddingTop;
                if (layoutParams.centerVertical) {
                    iMax = Math.max(0, (measuredHeight - measuredHeight2) / 2) + paddingTop;
                }
                childAt.layout(i6, iMax, childAt.getMeasuredWidth() + i6, measuredHeight2 + iMax);
                paddingLeft = i6 + childAt.getMeasuredWidth() + layoutParams.rightMargin;
            }
        }
    }

    public void addFlex(View view, float f, int i, int i2) {
        LayoutParams layoutParams = new LayoutParams(0, -2, f);
        layoutParams.leftMargin = dp(i);
        layoutParams.rightMargin = dp(i2);
        addView(view, layoutParams);
    }

    public void addFixed(View view, int i, int i2) {
        LayoutParams layoutParams = new LayoutParams(-2, -2);
        layoutParams.leftMargin = dp(i);
        layoutParams.rightMargin = dp(i2);
        addView(view, layoutParams);
    }

    private int dp(float f) {
        return Math.round(f * getResources().getDisplayMetrics().density);
    }
}
