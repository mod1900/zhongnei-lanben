package com.zhongnei.lanben;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

/**
 * 统一 UI 工具：圆角 / 渐变 / 按压态 / 徽章。
 * 纯原生实现，无第三方依赖，保证构建与启动速度。
 */
public final class UI {
    // ---------- 配色（墨绿 + 青绿，呼应「蓝本」教材气质） ----------
    public static final int PRIMARY       = Color.rgb(0x1B, 0x5E, 0x4A); // 深墨绿
    public static final int PRIMARY_DARK  = Color.rgb(0x12, 0x40, 0x32); // 更深
    public static final int ACCENT        = Color.rgb(0x2E, 0x8B, 0x57); // 青绿
    public static final int ACCENT_DEEP   = Color.rgb(0x23, 0x6E, 0x45);
    public static final int MINT          = Color.rgb(0xE7, 0xF4, 0xEC); // 浅薄荷
    public static final int BG            = Color.rgb(0xF3, 0xF7, 0xF4); // 页面底色
    public static final int CARD          = Color.WHITE;
    public static final int TEXT_DARK     = Color.rgb(0x23, 0x2B, 0x26);
    public static final int TEXT_SUB      = Color.rgb(0x6E, 0x7A, 0x72);
    public static final int TEXT_FAINT    = Color.rgb(0x9A, 0xA4, 0x9D);
    public static final int DIVIDER       = Color.rgb(0xEC, 0xF1, 0xEE);
    public static final int CORRECT       = Color.rgb(0x2E, 0x8B, 0x57);
    public static final int CORRECT_BG    = Color.rgb(0xE3, 0xF3, 0xE9);
    public static final int WRONG         = Color.rgb(0xCE, 0x3F, 0x33);
    public static final int WRONG_BG      = Color.rgb(0xFB, 0xE9, 0xE7);
    public static final int GOLD          = Color.rgb(0xC8, 0x96, 0x36);
    public static final int GOLD_BG       = Color.rgb(0xFA, 0xF2, 0xE1);
    public static final int BLUE          = Color.rgb(0x35, 0x73, 0x9E);
    public static final int BLUE_BG       = Color.rgb(0xE6, 0xF0, 0xF7);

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
        gd.setStroke(strokePx, strokeColor);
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

    /** 按压态 drawable（按下时变深） */
    public static StateListDrawable pressable(Drawable normal, Drawable pressed) {
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, pressed);
        sld.addState(new int[]{android.R.attr.state_focused}, pressed);
        sld.addState(new int[]{}, normal);
        return sld;
    }

    /** 生成一个可点击的圆角按钮（用 TextView，避免系统 default tint 干扰） */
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

    /** 生成一个描边次级按钮 */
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

    /** 生成一个圆形文字徽章（可作图标） */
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

    /** 节标题：左侧墨绿竖条 + 文字 */
    public static TextView sectionTitle(Context c, String text) {
        TextView t = new TextView(c);
        t.setText("  " + text);
        t.setTextColor(PRIMARY);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(c, 10), dp(c, 2), dp(c, 2), dp(c, 2));
        t.setBackground(rounded(MINT, 5, c));
        return t;
    }
}
