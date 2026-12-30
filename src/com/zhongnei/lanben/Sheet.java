package com.zhongnei.lanben;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

public final class Sheet {
    private static final int UNANSWERED_STROKE = Color.rgb(198, 208, 202);

    public interface OnPick {
        void onPick(int i);
    }

    private Sheet() {
    }

    public static class Item {
        public final boolean highlight;
        public final String icon;
        public final int iconColor;
        public final String subtitle;
        public final String title;
        public final String trailing;

        public Item(String str, int i, String str2, String str3, String str4) {
            this(str, i, str2, str3, str4, false);
        }

        public Item(String str, int i, String str2, String str3, String str4, boolean z) {
            this.icon = str;
            this.iconColor = i;
            this.title = str2;
            this.subtitle = str3;
            this.trailing = str4;
            this.highlight = z;
        }
    }

    private static final class Frame {
        Dialog dialog;
        LinearLayout root;

        private Frame() {
        }
    }

    private static Frame create(Context context, String str, String str2) {
        Frame frame = new Frame();
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(1);
        frame.dialog = dialog;
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(UI.topRounded(-1, 22.0f, context));
        linearLayout.setPadding(0, UI.dp(context, 10.0f), 0, 0);
        frame.root = linearLayout;
        View view = new View(context);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(UI.dp(context, 36.0f), UI.dp(context, 4.0f));
        layoutParams.gravity = 1;
        view.setBackground(UI.rounded(UI.DIVIDER, 2.0f, context));
        linearLayout.addView(view, layoutParams);
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(UI.TEXT_DARK);
        textView.setTextSize(18.5f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setPadding(UI.dp(context, 20.0f), UI.dp(context, 16.0f), UI.dp(context, 20.0f), 0);
        linearLayout.addView(textView);
        if (str2 != null && !str2.isEmpty()) {
            TextView textView2 = new TextView(context);
            textView2.setText(str2);
            textView2.setTextColor(UI.TEXT_FAINT);
            textView2.setTextSize(12.5f);
            textView2.setPadding(UI.dp(context, 20.0f), UI.dp(context, 5.0f), UI.dp(context, 20.0f), 0);
            linearLayout.addView(textView2);
        }
        dialog.setContentView(linearLayout);
        dialog.setCanceledOnTouchOutside(true);
        return frame;
    }

    private static void show(Frame frame) {
        Window window = frame.dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.width = -1;
            attributes.height = -2;
            attributes.gravity = 80;
            window.setAttributes(attributes);
        }
        frame.dialog.show();
    }

    private static ScrollView cappedScroll(final Context context, final float f) {
        return new ScrollView(context) {
            @Override
            protected void onMeasure(int i, int i2) {
                super.onMeasure(i, View.MeasureSpec.makeMeasureSpec((int) (context.getResources().getDisplayMetrics().heightPixels * f), Integer.MIN_VALUE));
            }
        };
    }

    private static TextView cancelButton(Context context, Dialog dialog, String str) {
        return cancelButton(context, dialog, str, null);
    }

    private static TextView cancelButton(Context context, final Dialog dialog, String str, final Runnable runnable) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(UI.TEXT_SUB);
        textView.setTextSize(15.0f);
        textView.setGravity(17);
        textView.setPadding(UI.dp(context, 12.0f), UI.dp(context, 13.0f), UI.dp(context, 12.0f), UI.dp(context, 13.0f));
        textView.setClickable(true);
        textView.setBackground(UI.pressable(UI.stroked(-1, UI.DIVIDER, 1, 14.0f, context), UI.stroked(UI.MINT, UI.ACCENT, 1, 14.0f, context)));
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        });
        return textView;
    }

    public static void list(Context context, String str, String str2, List<Item> list, final OnPick onPick) {
        final Frame frameCreate = create(context, str, str2);
        ScrollView scrollViewCappedScroll = cappedScroll(context, 0.68f);
        scrollViewCappedScroll.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        float f = 12.0f;
        linearLayout.setPadding(UI.dp(context, 12.0f), UI.dp(context, 10.0f), UI.dp(context, 12.0f), UI.dp(context, 4.0f));
        scrollViewCappedScroll.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        int i = 0;
        while (i < list.size()) {
            final int itemIndex = i;
            Item item = list.get(i);
            LinearLayout linearLayout2 = new LinearLayout(context);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.setPadding(UI.dp(context, f), UI.dp(context, 12.0f), UI.dp(context, 14.0f), UI.dp(context, 12.0f));
            linearLayout2.setBackground(UI.pressable(UI.rounded(item.highlight ? UI.MINT : 0, 16.0f, context), UI.rounded(UI.MINT, 16.0f, context)));
            linearLayout2.setClickable(true);
            linearLayout2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    frameCreate.dialog.dismiss();
                    OnPick onPick2 = onPick;
                    if (onPick2 != null) {
                        onPick2.onPick(itemIndex);
                    }
                }
            });
            if (item.icon != null) {
                boolean z = item.iconColor != 0;
                linearLayout2.addView(UI.softTile(context, item.icon, z ? UI.tint(item.iconColor, 0.14f) : UI.MINT, z ? item.iconColor : UI.PRIMARY, 38.0f));
            }
            LinearLayout linearLayout3 = new LinearLayout(context);
            linearLayout3.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = UI.dp(context, item.icon != null ? 12.0f : 4.0f);
            FitTextView fitTextViewBody = UI.body(context, 15.5f, UI.TEXT_DARK);
            fitTextViewBody.setText(item.title);
            fitTextViewBody.setTypeface(item.highlight ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            linearLayout3.addView(fitTextViewBody);
            if (item.subtitle != null && !item.subtitle.isEmpty()) {
                FitTextView fitTextViewBody2 = UI.body(context, 12.0f, UI.TEXT_FAINT);
                fitTextViewBody2.setText(item.subtitle);
                fitTextViewBody2.setPadding(0, UI.dp(context, 3.0f), 0, 0);
                linearLayout3.addView(fitTextViewBody2);
            }
            linearLayout2.addView(linearLayout3, layoutParams);
            if (item.trailing != null && !item.trailing.isEmpty()) {
                TextView textView = new TextView(context);
                textView.setText(item.trailing);
                textView.setTextColor(UI.TEXT_SUB);
                textView.setTextSize(12.5f);
                textView.setPadding(UI.dp(context, 8.0f), 0, 0, 0);
                linearLayout2.addView(textView);
            }
            linearLayout.addView(linearLayout2, UI.match(context, i == 0 ? 0 : 2));
            i++;
            f = 12.0f;
        }
        frameCreate.root.addView(scrollViewCappedScroll, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams layoutParamsMatch = UI.match(context, 8);
        layoutParamsMatch.leftMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.rightMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.bottomMargin = UI.dp(context, 20.0f);
        frameCreate.root.addView(cancelButton(context, frameCreate.dialog, "取消"), layoutParamsMatch);
        show(frameCreate);
    }

    public static void numbers(Context context, String str, String str2, int i, int i2, boolean[] zArr, boolean[] zArr2, OnPick onPick) {
        numbers(context, str, str2, i, i2, zArr, zArr2, null, onPick);
    }

    public static void numbers(final Context context, String str, String str2, int i, int i2, boolean[] zArr, boolean[] zArr2, int[] iArr, final OnPick onPick) {
        final Frame frameCreate = create(context, str, str2);
        GridView gridView = new GridView(context) {
            @Override
            protected void onMeasure(int i3, int i4) {
                super.onMeasure(i3, View.MeasureSpec.makeMeasureSpec((int) (context.getResources().getDisplayMetrics().heightPixels * 0.56f), Integer.MIN_VALUE));
            }
        };
        gridView.setNumColumns(5);
        gridView.setStretchMode(2);
        gridView.setVerticalSpacing(UI.dp(context, 10.0f));
        gridView.setHorizontalSpacing(UI.dp(context, 10.0f));
        gridView.setPadding(UI.dp(context, 16.0f), UI.dp(context, 14.0f), UI.dp(context, 16.0f), UI.dp(context, 8.0f));
        gridView.setSelector(new ColorDrawable(0));
        gridView.setAdapter((ListAdapter) new NumberAdapter(context, i, i2, zArr, zArr2, iArr, new OnPick() {
            @Override
            public void onPick(int i3) {
                frameCreate.dialog.dismiss();
                OnPick onPick2 = onPick;
                if (onPick2 != null) {
                    onPick2.onPick(i3);
                }
            }
        }));
        frameCreate.root.addView(gridView, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(17);
        linearLayout.setPadding(UI.dp(context, 16.0f), UI.dp(context, 6.0f), UI.dp(context, 16.0f), UI.dp(context, 2.0f));
        linearLayout.addView(legendDot(context, UI.PRIMARY, "当前"));
        linearLayout.addView(legendDot(context, UI.CORRECT, "答对"));
        linearLayout.addView(legendDot(context, UI.WRONG, "答错"));
        linearLayout.addView(legendDot(context, -1, "未答"));
        frameCreate.root.addView(linearLayout);
        LinearLayout.LayoutParams layoutParamsMatch = UI.match(context, 8);
        layoutParamsMatch.leftMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.rightMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.bottomMargin = UI.dp(context, 20.0f);
        frameCreate.root.addView(cancelButton(context, frameCreate.dialog, "关闭"), layoutParamsMatch);
        show(frameCreate);
    }

    private static LinearLayout legendDot(Context context, int i, String str) {
        GradientDrawable gradientDrawableRounded;
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        View view = new View(context);
        if (i == -1) {
            gradientDrawableRounded = UI.stroked(-1, UNANSWERED_STROKE, 1, 5.0f, context);
        } else {
            gradientDrawableRounded = UI.rounded(i, 5.0f, context);
        }
        view.setBackground(gradientDrawableRounded);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(UI.dp(context, 8.0f), UI.dp(context, 8.0f));
        layoutParams.rightMargin = UI.dp(context, 6.0f);
        linearLayout.addView(view, layoutParams);
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(UI.TEXT_FAINT);
        textView.setTextSize(11.5f);
        linearLayout.addView(textView);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.leftMargin = UI.dp(context, 12.0f);
        linearLayout.setLayoutParams(layoutParams2);
        return linearLayout;
    }

    public static void confirm(Context context, String str, String str2, String str3, String str4, Runnable runnable) {
        confirm(context, str, str2, str3, str4, runnable, UI.WRONG, Color.rgb(184, 54, 51), true);
    }

    public static void confirm(Context context, String str, String str2, String str3, String str4, Runnable runnable, int i, int i2, boolean z) {
        confirm(context, str, str2, str3, str4, runnable, null, i, i2, z);
    }

    public static void confirm(Context context, String str, String str2, String str3, String str4, final Runnable runnable, Runnable runnable2, int i, int i2, boolean z) {
        final Frame frameCreate = create(context, str, null);
        frameCreate.dialog.setCanceledOnTouchOutside(z);
        frameCreate.dialog.setCancelable(z);
        frameCreate.root.addView(messageView(context, str2));
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setWeightSum(2.0f);
        linearLayout.addView(cancelButton(context, frameCreate.dialog, str4, runnable2), UI.weight(context, 1.0f, 0));
        TextView textViewButton = UI.button(context, str3, i, i2, -1, 14.0f, 15.0f);
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                frameCreate.dialog.dismiss();
                Runnable runnable3 = runnable;
                if (runnable3 != null) {
                    runnable3.run();
                }
            }
        });
        linearLayout.addView(textViewButton, UI.weight(context, 1.0f, 10));
        LinearLayout.LayoutParams layoutParamsMatch = UI.match(context, 18);
        layoutParamsMatch.leftMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.rightMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.bottomMargin = UI.dp(context, 20.0f);
        frameCreate.root.addView(linearLayout, layoutParamsMatch);
        show(frameCreate);
    }

    public static void info(Context context, String str, String str2, String str3) {
        final Frame frameCreate = create(context, str, null);
        frameCreate.root.addView(messageView(context, str2));
        TextView textViewButton = UI.button(context, str3, UI.PRIMARY, UI.PRIMARY_DARK, -1, 14.0f, 15.0f);
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                frameCreate.dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams layoutParamsMatch = UI.match(context, 18);
        layoutParamsMatch.leftMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.rightMargin = UI.dp(context, 16.0f);
        layoutParamsMatch.bottomMargin = UI.dp(context, 20.0f);
        frameCreate.root.addView(textViewButton, layoutParamsMatch);
        show(frameCreate);
    }

    public static Dialog loading(Context context, String str, String str2) {
        Frame frameCreate = create(context, str, null);
        frameCreate.dialog.setCanceledOnTouchOutside(false);
        frameCreate.dialog.setCancelable(false);
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(UI.dp(context, 20.0f), UI.dp(context, 18.0f), UI.dp(context, 20.0f), UI.dp(context, 26.0f));
        ProgressBar progressBar = new ProgressBar(context);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(UI.dp(context, 24.0f), UI.dp(context, 24.0f));
        layoutParams.rightMargin = UI.dp(context, 14.0f);
        linearLayout.addView(progressBar, layoutParams);
        FitTextView fitTextViewBody = UI.body(context, 14.5f, UI.TEXT_SUB);
        fitTextViewBody.setText(str2);
        linearLayout.addView(fitTextViewBody);
        frameCreate.root.addView(linearLayout);
        show(frameCreate);
        return frameCreate.dialog;
    }

    private static View messageView(Context context, String str) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(UI.TEXT_SUB);
        textView.setTextSize(14.5f);
        textView.setLineSpacing(UI.dp(context, 4.0f), 1.15f);
        textView.setPadding(UI.dp(context, 20.0f), UI.dp(context, 12.0f), UI.dp(context, 20.0f), UI.dp(context, 2.0f));
        ScrollView scrollViewCappedScroll = cappedScroll(context, 0.5f);
        scrollViewCappedScroll.setVerticalScrollBarEnabled(false);
        scrollViewCappedScroll.addView(textView, new FrameLayout.LayoutParams(-1, -2));
        return scrollViewCappedScroll;
    }

    public static final class Progress {
        private final ProgressBar bar;
        private final Dialog dialog;
        private final TextView label;
        private int lastPercent = -1;

        Progress(Dialog dialog, ProgressBar progressBar, TextView textView) {
            this.dialog = dialog;
            this.bar = progressBar;
            this.label = textView;
        }

        public void setProgress(int i) {
            int percent = Math.max(0, Math.min(100, i));
            if (this.lastPercent == percent) {
                return;
            }
            this.lastPercent = percent;
            ProgressBar progressBar = this.bar;
            if (progressBar != null) {
                progressBar.setProgress(percent);
            }
            TextView textView = this.label;
            if (textView != null) {
                textView.setText("已完成 " + percent + "%");
            }
        }

        public void dismiss() {
            try {
                Dialog dialog = this.dialog;
                if (dialog == null || !dialog.isShowing()) {
                    return;
                }
                this.dialog.dismiss();
            } catch (Exception e) {
            }
        }
    }

    public static Progress progress(Context context, String str) {
        Frame frameCreate = create(context, str, null);
        frameCreate.dialog.setCanceledOnTouchOutside(false);
        frameCreate.dialog.setCancelable(false);
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(UI.dp(context, 20.0f), UI.dp(context, 18.0f), UI.dp(context, 20.0f), UI.dp(context, 26.0f));
        ProgressBar progressBarHorizontalProgress = UI.horizontalProgress(context);
        linearLayout.addView(progressBarHorizontalProgress, new LinearLayout.LayoutParams(-1, UI.dp(context, 8.0f)));
        FitTextView fitTextViewBody = UI.body(context, 13.0f, UI.TEXT_SUB);
        fitTextViewBody.setText("已完成 0%");
        fitTextViewBody.setGravity(8388613);
        fitTextViewBody.setPadding(0, UI.dp(context, 10.0f), 0, 0);
        linearLayout.addView(fitTextViewBody);
        frameCreate.root.addView(linearLayout);
        show(frameCreate);
        return new Progress(frameCreate.dialog, progressBarHorizontalProgress, fitTextViewBody);
    }

    private static final class NumberCell {
        static final int CURRENT = 0;
        static final int UNANSWERED = 1;
        static final int CORRECT = 2;
        static final int WRONG = 3;

        final TextView number;
        final LinearLayout root;
        final TextView type;
        final GradientDrawable[] backgrounds = new GradientDrawable[4];
        int position;
        int backgroundState = -1;
        int textColor = Integer.MIN_VALUE;

        NumberCell(LinearLayout linearLayout, TextView textView, TextView textView2) {
            this.root = linearLayout;
            this.number = textView;
            this.type = textView2;
        }
    }

    private static final class NumberAdapter extends BaseAdapter {
        private final Context c;
        private final boolean[] correct;
        private final int current;
        private final boolean[] done;
        private final OnPick pick;
        private final int total;
        private final int[] typeCodes;

        NumberAdapter(Context context, int i, int i2, boolean[] zArr, boolean[] zArr2, int[] iArr, OnPick onPick) {
            this.c = context;
            this.total = i;
            this.current = i2;
            this.done = zArr;
            this.correct = zArr2;
            this.typeCodes = iArr;
            this.pick = onPick;
        }

        @Override
        public int getCount() {
            return this.total;
        }

        @Override
        public Object getItem(int i) {
            return Integer.valueOf(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final NumberCell cell;
            if (convertView != null && convertView.getTag() instanceof NumberCell) {
                cell = (NumberCell) convertView.getTag();
            } else {
                LinearLayout root = new LinearLayout(this.c);
                root.setOrientation(LinearLayout.VERTICAL);
                root.setGravity(17);
                root.setPadding(UI.dp(this.c, 2.0f), UI.dp(this.c, 6.0f),
                        UI.dp(this.c, 2.0f), UI.dp(this.c, 6.0f));
                root.setClickable(true);
                root.setLayoutParams(new AbsListView.LayoutParams(-1, UI.dp(this.c, 60.0f)));

                TextView number = new TextView(this.c);
                number.setTextSize(14.5f);
                number.setTypeface(Typeface.DEFAULT_BOLD);
                number.setGravity(17);
                root.addView(number, new LinearLayout.LayoutParams(-1, -2));

                TextView type = new TextView(this.c);
                type.setTextSize(9.5f);
                type.setGravity(17);
                type.setPadding(0, UI.dp(this.c, 1.0f), 0, 0);
                root.addView(type, new LinearLayout.LayoutParams(-1, -2));

                cell = new NumberCell(root, number, type);
                root.setTag(cell);
                root.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        if (NumberAdapter.this.pick != null) {
                            NumberAdapter.this.pick.onPick(cell.position);
                        }
                    }
                });
            }
            cell.position = position;

            String typeLabel = this.typeCodes == null || position >= this.typeCodes.length
                    ? "" : typeLabel(this.typeCodes[position]);
            int displayNumber = position + 1;
            cell.number.setText(String.valueOf(displayNumber));
            cell.type.setText(typeLabel);
            cell.type.setVisibility(typeLabel.isEmpty() ? View.GONE : View.VISIBLE);

            final int state;
            final int textColor;
            if (position == this.current) {
                state = NumberCell.CURRENT;
                textColor = -1;
            } else if (this.done == null || position >= this.done.length || !this.done[position]) {
                state = NumberCell.UNANSWERED;
                textColor = UI.PRIMARY;
            } else if (this.correct != null && position < this.correct.length
                    && this.correct[position]) {
                state = NumberCell.CORRECT;
                textColor = UI.CORRECT;
            } else {
                state = NumberCell.WRONG;
                textColor = UI.WRONG;
            }

            if (cell.backgrounds[state] == null) {
                switch (state) {
                    case NumberCell.CURRENT:
                        cell.backgrounds[state] = UI.rounded(UI.PRIMARY, 12.0f, this.c);
                        break;
                    case NumberCell.UNANSWERED:
                        cell.backgrounds[state] = UI.stroked(-1, UI.HAIRLINE, 1, 12.0f, this.c);
                        break;
                    case NumberCell.CORRECT:
                        cell.backgrounds[state] = UI.rounded(UI.CORRECT_BG, 12.0f, this.c);
                        break;
                    default:
                        cell.backgrounds[state] = UI.rounded(UI.WRONG_BG, 12.0f, this.c);
                        break;
                }
            }
            if (cell.backgroundState != state) {
                cell.root.setBackground(cell.backgrounds[state]);
                cell.backgroundState = state;
            }
            if (cell.textColor != textColor) {
                cell.number.setTextColor(textColor);
                cell.type.setTextColor(textColor);
                cell.textColor = textColor;
            }
            cell.root.setContentDescription("第 " + displayNumber + " 题"
                    + (typeLabel.isEmpty() ? "" : "，" + typeLabel)
                    + (position == this.current ? "，当前题" : ""));
            return cell.root;
        }

        private static String typeLabel(int i) {
            switch (i) {
                case Question.T_SINGLE:
                    return "A1/2";
                case 1:
                    return "多选";
                case 2:
                    return "判断";
                case 3:
                    return "填空";
                case Question.T_TERM:
                    return "名词解释";
                case Question.T_SHORT:
                    return "简答";
                case Question.T_ESSAY:
                    return "问答";
                case Question.T_CASE:
                    return "病例分析";
                default:
                    return "题目";
            }
        }
    }
}
