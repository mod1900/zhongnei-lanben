package com.zhongnei.lanben;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

public final class UI {
    public static final int CARD = -1;
    public static final int PRIMARY = Color.rgb(15, 93, 74);
    public static final int PRIMARY_DARK = Color.rgb(10, 68, 54);
    public static final int PRIMARY_SOFT = Color.rgb(27, 122, 98);
    public static final int ACCENT = Color.rgb(24, 165, 124);
    public static final int ACCENT_DEEP = Color.rgb(18, 125, 94);
    public static final int MINT = Color.rgb(230, 244, 237);
    public static final int MINT_DEEP = Color.rgb(210, 235, 223);
    public static final int BG = Color.rgb(242, 246, 244);
    public static final int TEXT_DARK = Color.rgb(22, 36, 30);
    public static final int TEXT_BODY = Color.rgb(46, 61, 54);
    public static final int TEXT_SUB = Color.rgb(90, 107, 99);
    public static final int TEXT_FAINT = Color.rgb(147, 163, 155);
    public static final int DIVIDER = Color.rgb(231, 238, 234);
    /** 卡片描边：比 DIVIDER 更浅，用来在不加重阴影的前提下分层。 */
    public static final int HAIRLINE = Color.rgb(232, 239, 235);
    /** 次级表面：统计条、图标块、空状态底色。 */
    public static final int SURFACE_MUTED = Color.rgb(243, 247, 245);
    public static final int TEXT_ON_PRIMARY = Color.rgb(226, 242, 234);
    public static final int CORRECT = Color.rgb(23, 153, 106);
    public static final int CORRECT_BG = Color.rgb(230, 246, 238);
    public static final int WRONG = Color.rgb(214, 69, 65);
    public static final int WRONG_BG = Color.rgb(252, 236, 235);
    public static final int GOLD = Color.rgb(169, 118, 26);
    public static final int GOLD_BG = Color.rgb(251, 243, 226);
    public static final int BLUE = Color.rgb(42, 108, 176);
    public static final int BLUE_BG = Color.rgb(231, 240, 249);
    private static float density = -1.0f;

    private UI() {
    }

    public static int dp(Context context, float f) {
        if (density <= 0.0f) {
            density = context.getResources().getDisplayMetrics().density;
        }
        return Math.round(f * density);
    }

    public static GradientDrawable rounded(int i, float f, Context context) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        gradientDrawable.setCornerRadius(dp(context, f));
        gradientDrawable.setColor(i);
        return gradientDrawable;
    }

    public static GradientDrawable stroked(int i, int i2, int i3, float f, Context context) {
        GradientDrawable gradientDrawableRounded = rounded(i, f, context);
        gradientDrawableRounded.setStroke(dp(context, i3), i2);
        return gradientDrawableRounded;
    }

    public static GradientDrawable topRounded(int i, float f, Context context) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        float fDp = dp(context, f);
        gradientDrawable.setCornerRadii(new float[]{fDp, fDp, fDp, fDp, 0.0f, 0.0f, 0.0f, 0.0f});
        gradientDrawable.setColor(i);
        return gradientDrawable;
    }

    public static GradientDrawable gradient(int i, int i2, float f, Context context) {
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{i, i2});
        gradientDrawable.setShape(0);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static StateListDrawable pressable(Drawable drawable, Drawable drawable2) {
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_pressed}, drawable2);
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, drawable2);
        stateListDrawable.addState(new int[0], drawable);
        return stateListDrawable;
    }

    public static void styleCard(View view, float f) {
        // 浅描边 + 1dp 投影：比大阴影更轻，卡片层次靠线与留白表达。
        view.setBackground(stroked(-1, HAIRLINE, 1, f, view.getContext()));
        view.setElevation(dp(view.getContext(), 1.0f));
    }

    public static TextView button(Context context, String str, int i, int i2, int i3, float f, float f2) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i3);
        textView.setTextSize(f2);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(context, 12.0f), dp(context, 14.0f), dp(context, 12.0f), dp(context, 14.0f));
        textView.setMinHeight(dp(context, 44.0f));
        textView.setClickable(true);
        textView.setFocusable(true);
        textView.setBackground(pressable(rounded(i, f, context), rounded(i2, f, context)));
        return textView;
    }

    public static TextView outlineButton(Context context, String str, int i, float f, float f2) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i);
        textView.setTextSize(f2);
        textView.setGravity(17);
        textView.setPadding(dp(context, 12.0f), dp(context, 12.0f), dp(context, 12.0f), dp(context, 12.0f));
        textView.setMinHeight(dp(context, 44.0f));
        textView.setClickable(true);
        textView.setFocusable(true);
        textView.setBackground(pressable(stroked(-1, DIVIDER, 1, f, context), stroked(MINT, ACCENT, 1, f, context)));
        return textView;
    }

    public static TextView circleBadge(Context context, String str, int i, int i2, float f) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i2);
        textView.setTextSize(Math.max(13.0f, 0.42f * f));
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        int iDp = dp(context, f);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(i);
        textView.setBackground(gradientDrawable);
        textView.setWidth(iDp);
        textView.setHeight(iDp);
        return textView;
    }

    public static TextView badge(Context context, String str, int i, int i2, float f) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i2);
        textView.setTextSize(f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(context, 9.0f), dp(context, 4.0f), dp(context, 9.0f), dp(context, 4.0f));
        textView.setBackground(rounded(i, 7.0f, context));
        return textView;
    }

    public static TextView sectionTitle(Context context, String str) {
        return sectionTitle(context, str, null);
    }

    /** 分区标题：左侧强调条 + 16sp 粗体；右侧可放一句极轻的说明。 */
    public static TextView sectionTitle(Context context, String str, String str2) {
        TextView textView = new TextView(context);
        textView.setText(str2 == null ? str : (str + "    " + str2));
        textView.setTextColor(PRIMARY);
        textView.setTextSize(16.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(16);
        GradientDrawable gradientDrawable = rounded(ACCENT, 2.0f, context);
        gradientDrawable.setBounds(0, 0, dp(context, 3.0f), dp(context, 15.0f));
        textView.setCompoundDrawables(gradientDrawable, null, null, null);
        textView.setCompoundDrawablePadding(dp(context, 8.0f));
        textView.setPadding(dp(context, 2.0f), dp(context, 2.0f), dp(context, 2.0f), dp(context, 2.0f));
        return textView;
    }

    /** 按比例稀释颜色，用于图标块、强调底。 */
    public static int tint(int i, float f) {
        return Color.argb((int) (255.0f * Math.max(0.0f, Math.min(1.0f, f))), Color.red(i), Color.green(i), Color.blue(i));
    }

    /** 圆角方形图标块：现代风格的入口图标底座，替代纯圆形。尺寸锁死，避免被 wrap_content 压扁。 */
    public static TextView softTile(Context context, String str, int i, int i2, float f) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i2);
        textView.setTextSize(Math.max(13.0f, 0.4f * f));
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setBackground(rounded(i, Math.max(10.0f, f * 0.28f), context));
        int iDp = dp(context, f);
        textView.setWidth(iDp);
        textView.setHeight(iDp);
        textView.setMinWidth(iDp);
        textView.setMinHeight(iDp);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
        textView.setLayoutParams(layoutParams);
        return textView;
    }

    /** 胶囊标签：用于「答对 12」「第 3 章」这类轻量状态。 */
    public static TextView pill(Context context, String str, int i, int i2, float f) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i2);
        textView.setTextSize(f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(context, 9.0f), dp(context, 4.0f), dp(context, 9.0f), dp(context, 4.0f));
        textView.setBackground(rounded(i, 99.0f, context));
        return textView;
    }

    /** 右侧箭头，统一「可进入」的视觉暗示。 */
    public static TextView chevron(Context context, int i) {
        TextView textView = new TextView(context);
        textView.setText("›");
        textView.setTextColor(i);
        textView.setTextSize(21.0f);
        textView.setGravity(17);
        textView.setPadding(dp(context, 6.0f), 0, dp(context, 2.0f), 0);
        return textView;
    }

    /** 筛选胶囊：选中态为强调色实心白字，未选为浅底次色文字。 */
    public static TextView filterChip(Context context, String text, boolean selected) {
        TextView textView = new TextView(context);
        textView.setText(text);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextSize(13.0f);
        textView.setGravity(17);
        textView.setMinHeight(dp(context, 40.0f));
        textView.setClickable(true);
        textView.setFocusable(true);
        textView.setPadding(dp(context, 13.0f), dp(context, 9.0f), dp(context, 13.0f), dp(context, 9.0f));
        if (selected) {
            textView.setTextColor(-1);
            textView.setBackground(pressable(rounded(ACCENT, 99.0f, context), rounded(ACCENT_DEEP, 99.0f, context)));
        } else {
            textView.setTextColor(TEXT_SUB);
            textView.setBackground(pressable(rounded(SURFACE_MUTED, 99.0f, context), rounded(MINT, 99.0f, context)));
        }
        return textView;
    }

    /** 统计条里的竖分隔线。 */
    public static View statDivider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(HAIRLINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 1.0f), dp(context, 26.0f)));
        return view;
    }

    public static FitTextView body(Context context, float f, int i) {
        FitTextView fitTextView = new FitTextView(context);
        fitTextView.setTextSize(f);
        fitTextView.setTextColor(i);
        fitTextView.setLineSpacing(dp(context, 6.0f), 1.3f);
        fitTextView.setIncludeFontPadding(true);
        fitTextView.setHorizontallyScrolling(false);
        return fitTextView;
    }

    public static RowLayout row(Context context) {
        return new RowLayout(context);
    }

    public static ProgressBar horizontalProgress(Context context) {
        ProgressBar progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        LayerDrawable layerDrawable = new LayerDrawable(new Drawable[]{rounded(MINT_DEEP, 5.0f, context), new ClipDrawable(rounded(ACCENT, 5.0f, context), 3, 1)});
        layerDrawable.setId(0, android.R.id.background);
        layerDrawable.setId(1, android.R.id.progress);
        progressBar.setProgressDrawable(layerDrawable);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        return progressBar;
    }

    /** 深色渐变/深绿底上的白色进度条。 */
    public static ProgressBar progressOnPrimary(Context context) {
        ProgressBar progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        LayerDrawable layerDrawable = new LayerDrawable(new Drawable[]{rounded(Color.argb(64, 255, 255, 255), 4.0f, context), new ClipDrawable(rounded(-1, 4.0f, context), 3, 1)});
        layerDrawable.setId(0, android.R.id.background);
        layerDrawable.setId(1, android.R.id.progress);
        progressBar.setProgressDrawable(layerDrawable);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        return progressBar;
    }

    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(DIVIDER);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(context, 1.0f)));
        return view;
    }

    public static LinearLayout.LayoutParams match(Context context, int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(context, i);
        return layoutParams;
    }

    public static LinearLayout.LayoutParams weight(Context context, float f, int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, f);
        layoutParams.leftMargin = dp(context, i);
        return layoutParams;
    }
}
