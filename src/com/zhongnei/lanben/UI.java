package com.zhongnei.lanben;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * 统一设计系统：配色 / 圆角 / 渐变 / 卡片 / 按压态 / 徽章 / 进度条 / 文本样式。
 * 纯原生实现，无第三方依赖，保证构建与启动速度。
 */
public final class UI {

    // ---------- 配色（墨绿 + 青绿，呼应「蓝本」教材气质） ----------
    public static final int PRIMARY       = Color.rgb(0x0F, 0x5D, 0x4A); // 深墨绿
    public static final int PRIMARY_DARK  = Color.rgb(0x0A, 0x44, 0x36); // 更深（状态栏）
    public static final int PRIMARY_SOFT  = Color.rgb(0x1B, 0x7A, 0x62);
    public static final int ACCENT        = Color.rgb(0x18, 0xA5, 0x7C); // 青绿
    public static final int ACCENT_DEEP   = Color.rgb(0x12, 0x7D, 0x5E);
    public static final int MINT          = Color.rgb(0xE6, 0xF4, 0xED); // 浅薄荷
    public static final int MINT_DEEP     = Color.rgb(0xD2, 0xEB, 0xDF);
    public static final int BG            = Color.rgb(0xF2, 0xF6, 0xF4); // 页面底色
    public static final int CARD          = Color.WHITE;
    public static final int TEXT_DARK     = Color.rgb(0x16, 0x24, 0x1E);
    public static final int TEXT_BODY     = Color.rgb(0x2E, 0x3D, 0x36);
    public static final int TEXT_SUB      = Color.rgb(0x5A, 0x6B, 0x63);
    public static final int TEXT_FAINT    = Color.rgb(0x93, 0xA3, 0x9B);
    public static final int DIVIDER       = Color.rgb(0xE7, 0xEE, 0xEA);
    public static final int CORRECT       = Color.rgb(0x17, 0x99, 0x6A);
    public static final int CORRECT_BG    = Color.rgb(0xE6, 0xF6, 0xEE);
    public static final int WRONG         = Color.rgb(0xD6, 0x45, 0x41);
    public static final int WRONG_BG      = Color.rgb(0xFC, 0xEC, 0xEB);
    public static final int GOLD          = Color.rgb(0xA9, 0x76, 0x1A);
    public static final int GOLD_BG       = Color.rgb(0xFB, 0xF3, 0xE2);
    public static final int BLUE          = Color.rgb(0x2A, 0x6C, 0xB0);
    public static final int BLUE_BG       = Color.rgb(0xE7, 0xF0, 0xF9);

    private UI() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    /** 圆角纯色背景 */
    public static GradientDrawable rounded(int color, float radiusDp, Context c) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(c, radiusDp));
        gd.setColor(color);
        return gd;
    }

    /** 圆角描边背景 */
    public static GradientDrawable stroked(int bg, int strokeColor, int strokePx, float radiusDp, Context c) {
        GradientDrawable gd = rounded(bg, radiusDp, c);
        gd.setStroke(dp(c, strokePx), strokeColor);
        return gd;
    }

    /** 仅上方圆角（用于底部面板） */
    public static GradientDrawable topRounded(int color, float radiusDp, Context c) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        float r = dp(c, radiusDp);
        gd.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        gd.setColor(color);
        return gd;
    }

    /** 对角渐变圆角背景 */
    public static GradientDrawable gradient(int from, int to, float radiusDp, Context c) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{from, to});
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(c, radiusDp));
        return gd;
    }

    /** 按压态 drawable（按下时变色） */
    public static StateListDrawable pressable(Drawable normal, Drawable pressed) {
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, pressed);
        sld.addState(new int[]{android.R.attr.state_focused}, pressed);
        sld.addState(new int[]{}, normal);
        return sld;
    }

    /** 给视图应用卡片样式：白色圆角 + 柔和投影 */
    public static void styleCard(View v, float radiusDp) {
        v.setBackground(rounded(CARD, radiusDp, v.getContext()));
        v.setElevation(dp(v.getContext(), 1.5f));
    }

    /** 主按钮 */
    public static TextView button(Context c, String text, int bg, int pressed,
                                  int textColor, float radiusDp, float textSp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(textColor);
        t.setTextSize(textSp);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 13), dp(c, 12), dp(c, 13));
        t.setClickable(true);
        t.setFocusable(true);
        t.setBackground(pressable(rounded(bg, radiusDp, c), rounded(pressed, radiusDp, c)));
        return t;
    }

    /** 描边次级按钮 */
    public static TextView outlineButton(Context c, String text, int textColor, float radiusDp, float textSp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(textColor);
        t.setTextSize(textSp);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        t.setClickable(true);
        t.setFocusable(true);
        t.setBackground(pressable(
                stroked(CARD, DIVIDER, 1, radiusDp, c),
                stroked(MINT, ACCENT, 1, radiusDp, c)));
        return t;
    }

    /** 圆形文字徽章（可作图标） */
    public static TextView circleBadge(Context c, String text, int bg, int textColor, float sizeDp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(textColor);
        t.setTextSize(Math.max(13, sizeDp * 0.42f));
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, sizeDp);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(bg);
        t.setBackground(gd);
        t.setWidth(px);
        t.setHeight(px);
        return t;
    }

    /** 圆角小标签（题型徽章 / 题数徽章） */
    public static TextView badge(Context c, String text, int bg, int fg, float textSp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(fg);
        t.setTextSize(textSp);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 9), dp(c, 4), dp(c, 9), dp(c, 4));
        t.setBackground(rounded(bg, 7, c));
        return t;
    }

    /** 节标题：左侧墨绿竖条 + 文字 */
    public static TextView sectionTitle(Context c, String text) {
        TextView t = new TextView(c);
        t.setText("   " + text);
        t.setTextColor(PRIMARY);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(c, 8), dp(c, 3), dp(c, 4), dp(c, 3));
        t.setBackground(rounded(MINT, 6, c));
        return t;
    }

    /**
     * 正文文本（题干 / 选项 / 解析）：保证自动换行、完整展示、不截断。
     *
     * 关键点（曾导致长文本末行被裁切）：
     *   1. 必须保留 includeFontPadding（默认 true）。若关闭，TextView 高度只按字体 ascent/descent
     *      计算，而中文字形墨迹常超出 descent，末行下半部会被父容器裁掉，表现为"文字显示不全"。
     *   2. 不设置 maxLines / ellipsize，保证长文本完整展示。
     *   3. 不使用 setTextIsSelectable，避免拦截 ScrollView 的滚动手势。
     */
    public static TextView body(Context c, float textSp, int color) {
        TextView t = new TextView(c);
        t.setTextSize(textSp);
        t.setTextColor(color);
        t.setLineSpacing(dp(c, 4), 1.16f);
        t.setIncludeFontPadding(true);
        t.setHorizontallyScrolling(false);
        return t;
    }

    /** 水平进度条：轨道浅灰 + 进度主色圆角 */
    public static ProgressBar horizontalProgress(Context c) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        GradientDrawable track = rounded(DIVIDER, 5, c);
        GradientDrawable prog = rounded(ACCENT, 5, c);
        ClipDrawable clip = new ClipDrawable(prog, Gravity.LEFT, ClipDrawable.HORIZONTAL);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{track, clip});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        pb.setProgressDrawable(ld);
        pb.setMax(100);
        pb.setProgress(0);
        return pb;
    }

    /** 细分隔线 */
    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(DIVIDER);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 1)));
        return v;
    }

    // ---------- 布局参数便捷方法 ----------
    public static LinearLayout.LayoutParams match(Context c, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topDp);
        return p;
    }

    public static LinearLayout.LayoutParams weight(Context c, float w, int leftDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, w);
        p.leftMargin = dp(c, leftDp);
        return p;
    }
}
