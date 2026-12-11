package com.zhongnei.lanben;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * 底部弹出面板：替代原生 AlertDialog，统一圆角、层次与配色。
 * 支持三种形态：
 *   - list     列表选择（图标徽章 + 主副文案 + 右侧题数）
 *   - numbers  题号网格（5 列，当前题 / 已答对错着色）
 *   - confirm  确认面板（说明 + 两个按钮）
 */
public final class Sheet {

    private Sheet() {}

    /** 列表项 */
    public static class Item {
        public final String icon;
        public final int iconColor;
        public final String title;
        public final String subtitle;
        public final String trailing;
        public final boolean highlight;

        public Item(String icon, int iconColor, String title, String subtitle, String trailing) {
            this(icon, iconColor, title, subtitle, trailing, false);
        }

        public Item(String icon, int iconColor, String title, String subtitle, String trailing,
                    boolean highlight) {
            this.icon = icon;
            this.iconColor = iconColor;
            this.title = title;
            this.subtitle = subtitle;
            this.trailing = trailing;
            this.highlight = highlight;
        }
    }

    public interface OnPick { void onPick(int which); }

    /** 面板骨架持有者 */
    private static final class Frame {
        Dialog dialog;
        LinearLayout root;
    }

    private static Frame create(Context c, String title, String subtitle) {
        Frame f = new Frame();
        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        f.dialog = dialog;

        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(UI.topRounded(Color.WHITE, 22, c));
        root.setPadding(0, UI.dp(c, 10), 0, 0);
        f.root = root;

        View handle = new View(c);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(UI.dp(c, 40), UI.dp(c, 4));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        handle.setBackground(UI.rounded(UI.DIVIDER, 2, c));
        root.addView(handle, hp);

        TextView tv = new TextView(c);
        tv.setText(title);
        tv.setTextColor(UI.TEXT_DARK);
        tv.setTextSize(18);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(UI.dp(c, 20), UI.dp(c, 16), UI.dp(c, 20), 0);
        root.addView(tv);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = new TextView(c);
            sub.setText(subtitle);
            sub.setTextColor(UI.TEXT_FAINT);
            sub.setTextSize(12.5f);
            sub.setPadding(UI.dp(c, 20), UI.dp(c, 5), UI.dp(c, 20), 0);
            root.addView(sub);
        }

        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);
        return f;
    }

    private static void show(Frame f) {
        Window w = f.dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM;
            w.setAttributes(lp);
        }
        f.dialog.show();
    }

    /** 高度受限的滚动容器：内容不足时自适应，超长时最多占屏高 maxRatio */
    private static ScrollView cappedScroll(final Context c, final float maxRatio) {
        return new ScrollView(c) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int maxH = (int) (c.getResources().getDisplayMetrics().heightPixels * maxRatio);
                int capped = MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST);
                super.onMeasure(widthSpec, capped);
            }
        };
    }

    private static TextView cancelButton(final Context c, final Dialog dialog, String label) {
        TextView cancel = new TextView(c);
        cancel.setText(label);
        cancel.setTextColor(UI.TEXT_SUB);
        cancel.setTextSize(15);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(UI.dp(c, 12), UI.dp(c, 13), UI.dp(c, 12), UI.dp(c, 13));
        cancel.setClickable(true);
        cancel.setBackground(UI.pressable(
                UI.stroked(Color.WHITE, UI.DIVIDER, 1, 14, c),
                UI.stroked(UI.MINT, UI.ACCENT, 1, 14, c)));
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialog.dismiss(); }
        });
        return cancel;
    }

    /** 底部列表选择面板 */
    public static void list(final Context c, String title, String subtitle,
                            final List<Item> items, final OnPick pick) {
        final Frame f = create(c, title, subtitle);

        ScrollView scroll = cappedScroll(c, 0.68f);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(c);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(UI.dp(c, 12), UI.dp(c, 10), UI.dp(c, 12), UI.dp(c, 4));
        scroll.addView(listBox, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            final Item it = items.get(i);
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UI.dp(c, 12), UI.dp(c, 13), UI.dp(c, 14), UI.dp(c, 13));
            row.setBackground(UI.pressable(
                    UI.rounded(it.highlight ? UI.MINT : Color.TRANSPARENT, 14, c),
                    UI.rounded(UI.MINT, 14, c)));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    f.dialog.dismiss();
                    if (pick != null) pick.onPick(index);
                }
            });

            if (it.icon != null) {
                boolean colored = it.iconColor != 0;
                row.addView(UI.circleBadge(c, it.icon,
                        colored ? it.iconColor : UI.MINT,
                        colored ? Color.WHITE : UI.PRIMARY, 38));
            }

            LinearLayout text = new LinearLayout(c);
            text.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.leftMargin = UI.dp(c, it.icon != null ? 12 : 4);
            TextView t = new TextView(c);
            t.setText(it.title);
            t.setTextColor(UI.TEXT_DARK);
            t.setTextSize(15.5f);
            t.setTypeface(it.highlight ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            text.addView(t);
            if (it.subtitle != null && !it.subtitle.isEmpty()) {
                TextView s = new TextView(c);
                s.setText(it.subtitle);
                s.setTextColor(UI.TEXT_FAINT);
                s.setTextSize(12);
                s.setPadding(0, UI.dp(c, 3), 0, 0);
                text.addView(s);
            }
            row.addView(text, tp);

            if (it.trailing != null && !it.trailing.isEmpty()) {
                TextView tr = new TextView(c);
                tr.setText(it.trailing);
                tr.setTextColor(UI.TEXT_SUB);
                tr.setTextSize(12.5f);
                tr.setPadding(UI.dp(c, 8), 0, 0, 0);
                row.addView(tr);
            }
            listBox.addView(row, UI.match(c, i == 0 ? 0 : 2));
        }
        f.root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams cp = UI.match(c, 8);
        cp.leftMargin = UI.dp(c, 16);
        cp.rightMargin = UI.dp(c, 16);
        cp.bottomMargin = UI.dp(c, 20);
        f.root.addView(cancelButton(c, f.dialog, "取消"), cp);

        show(f);
    }

    /** 题号网格面板 */
    public static void numbers(Context c, String title, String subtitle,
                               final int total, final int current,
                               final boolean[] done, final boolean[] correct,
                               final OnPick pick) {
        final Frame f = create(c, title, subtitle);

        GridView grid = new GridView(c) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int maxH = (int) (c.getResources().getDisplayMetrics().heightPixels * 0.56f);
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST));
            }
        };
        grid.setNumColumns(5);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(UI.dp(c, 10));
        grid.setHorizontalSpacing(UI.dp(c, 10));
        grid.setPadding(UI.dp(c, 16), UI.dp(c, 14), UI.dp(c, 16), UI.dp(c, 8));
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setAdapter(new NumberAdapter(c, total, current, done, correct, new OnPick() {
            public void onPick(int which) {
                f.dialog.dismiss();
                if (pick != null) pick.onPick(which);
            }
        }));
        f.root.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout legend = new LinearLayout(c);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.setGravity(Gravity.CENTER);
        legend.setPadding(UI.dp(c, 16), UI.dp(c, 6), UI.dp(c, 16), UI.dp(c, 2));
        legend.addView(legendDot(c, UI.PRIMARY, "当前"));
        legend.addView(legendDot(c, UI.CORRECT, "答对"));
        legend.addView(legendDot(c, UI.WRONG, "答错"));
        legend.addView(legendDot(c, UI.MINT_DEEP, "未答"));
        f.root.addView(legend);

        LinearLayout.LayoutParams cp = UI.match(c, 8);
        cp.leftMargin = UI.dp(c, 16);
        cp.rightMargin = UI.dp(c, 16);
        cp.bottomMargin = UI.dp(c, 20);
        f.root.addView(cancelButton(c, f.dialog, "关闭"), cp);

        show(f);
    }

    private static LinearLayout legendDot(Context c, int color, String label) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(c);
        dot.setBackground(UI.rounded(color, 5, c));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(UI.dp(c, 9), UI.dp(c, 9));
        dp.rightMargin = UI.dp(c, 5);
        box.addView(dot, dp);
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextColor(UI.TEXT_FAINT);
        t.setTextSize(11.5f);
        box.addView(t);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.leftMargin = UI.dp(c, 12);
        box.setLayoutParams(bp);
        return box;
    }

    /** 确认面板 */
    public static void confirm(Context c, String title, String message,
                               String positive, String negative,
                               final Runnable onPositive) {
        final Frame f = create(c, title, null);

        TextView msg = new TextView(c);
        msg.setText(message);
        msg.setTextColor(UI.TEXT_SUB);
        msg.setTextSize(14.5f);
        msg.setLineSpacing(UI.dp(c, 4), 1.15f);
        msg.setPadding(UI.dp(c, 20), UI.dp(c, 12), UI.dp(c, 20), UI.dp(c, 2));
        f.root.addView(msg);

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setWeightSum(2);
        row.addView(cancelButton(c, f.dialog, negative), UI.weight(c, 1, 0));
        TextView yes = UI.button(c, positive, UI.WRONG, Color.rgb(0xB8, 0x36, 0x33),
                Color.WHITE, 14, 15);
        yes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                f.dialog.dismiss();
                if (onPositive != null) onPositive.run();
            }
        });
        row.addView(yes, UI.weight(c, 1, 10));
        LinearLayout.LayoutParams rp = UI.match(c, 18);
        rp.leftMargin = UI.dp(c, 16);
        rp.rightMargin = UI.dp(c, 16);
        rp.bottomMargin = UI.dp(c, 20);
        f.root.addView(row, rp);

        show(f);
    }

    /** 题号网格适配器 */
    private static final class NumberAdapter extends BaseAdapter {
        private final Context c;
        private final int total, current;
        private final boolean[] done, correct;
        private final OnPick pick;

        NumberAdapter(Context c, int total, int current, boolean[] done, boolean[] correct, OnPick pick) {
            this.c = c;
            this.total = total;
            this.current = current;
            this.done = done;
            this.correct = correct;
            this.pick = pick;
        }

        public int getCount() { return total; }
        public Object getItem(int p) { return p; }
        public long getItemId(int p) { return p; }

        public View getView(final int p, View convertView, ViewGroup parent) {
            TextView t = new TextView(c);
            t.setText(String.valueOf(p + 1));
            t.setTextSize(14);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(new AbsListView.LayoutParams(
                    AbsListView.LayoutParams.MATCH_PARENT, UI.dp(c, 44)));

            int bg, fg;
            if (p == current) { bg = UI.PRIMARY; fg = Color.WHITE; }
            else if (done != null && p < done.length && done[p]) {
                boolean ok = correct != null && p < correct.length && correct[p];
                bg = ok ? UI.CORRECT_BG : UI.WRONG_BG;
                fg = ok ? UI.CORRECT : UI.WRONG;
            } else { bg = UI.MINT; fg = UI.PRIMARY; }

            t.setBackground(UI.rounded(bg, 11, c));
            t.setTextColor(fg);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { pick.onPick(p); }
            });
            return t;
        }
    }
}
