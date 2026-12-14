package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.zhongnei.lanben.RowLayout;

public class AgreementActivity extends Activity {
    private static final int BOTTOM_TOLERANCE_DP = 12;
    public static final String EXTRA_MANDATORY = "mandatory";
    private TextView btnAgree;
    private BottomScroll scroll;
    private TextView tvHint;
    private boolean mandatory = true;
    private boolean bottomReached = false;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Intent intent = getIntent();
        boolean z = true;
        if (intent != null && !intent.getBooleanExtra(EXTRA_MANDATORY, true)) {
            z = false;
        }
        this.mandatory = z;
        setContentView(buildRoot());
    }

    @Override
    public void onBackPressed() {
        if (this.mandatory) {
            finishAffinity();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            checkBottom();
        }
    }

    private View buildRoot() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(UI.BG);
        linearLayout.addView(buildHeader());
        BottomScroll bottomScroll = new BottomScroll(this);
        this.scroll = bottomScroll;
        bottomScroll.setVerticalScrollBarEnabled(false);
        this.scroll.setClipToPadding(false);
        linearLayout.addView(this.scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(dp(14.0f), dp(14.0f), dp(14.0f), dp(18.0f));
        this.scroll.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout2.addView(buildWarningCard(), UI.match(this, 0));
        linearLayout2.addView(buildCard("一、题库来源", new String[]{"本应用题库内容整理自互联网公开资料，仅供学习参考，并非任何院校或考试机构发布的官方题库。", "题目、答案与解析可能存在错漏、过时或不准确之处，请以教材、课堂讲授及任课教师的要求为准。"}), UI.match(this, BOTTOM_TOLERANCE_DP));
        linearLayout2.addView(buildCard("二、重要提醒", new String[]{"期末考试不一定按本应用中的题目出题，刷题不能替代系统复习。", "请不要只刷题、不看书。务必结合教材、讲义与课堂笔记全面复习。", "建议将本应用作为巩固与自测的辅助工具，而非唯一复习来源。"}), UI.match(this, BOTTOM_TOLERANCE_DP));
        linearLayout2.addView(buildCard("三、免责声明", new String[]{"本应用仅作学习交流用途，不对题库内容的准确性、完整性作任何明示或暗示的保证。", "因使用本应用内容而产生的任何学业后果（包括但不限于考试成绩不理想、挂科），由使用者自行承担，本应用及制作者不承担相关责任。", "如发现内容有误或涉及侵权，请及时联系制作者处理。"}), UI.match(this, BOTTOM_TOLERANCE_DP));
        linearLayout2.addView(buildCard("四、隐私说明", new String[]{"本应用不收集、不上传任何个人信息。", "答题记录、错题本与收藏仅保存在本机，不会同步至任何服务器。", "应用内更新检查会联网获取版本信息，不涉及个人数据。"}), UI.match(this, BOTTOM_TOLERANCE_DP));
        FitTextView fitTextViewBody = UI.body(this, 11.5f, UI.TEXT_FAINT);
        fitTextViewBody.setText("协议版本 v1 · 中内蓝本 v" + BuildConfig.VERSION_NAME);
        fitTextViewBody.setGravity(17);
        fitTextViewBody.setPadding(0, dp(16.0f), 0, 0);
        linearLayout2.addView(fitTextViewBody);
        linearLayout.addView(buildBottomBar());
        linearLayout.post(new Runnable() {
            @Override
            public void run() {
                AgreementActivity.this.checkBottom();
            }
        });
        return linearLayout;
    }

    private View buildHeader() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 0.0f, this));
        linearLayout.setPadding(dp(22.0f), dp(24.0f), dp(22.0f), dp(20.0f));
        FitTextView fitTextViewBody = UI.body(this, 22.0f, -1);
        fitTextViewBody.setText("用户协议与免责声明");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 12.5f, Color.rgb(211, 236, 224));
        fitTextViewBody2.setText(this.mandatory ? "首次使用，请仔细阅读以下内容" : "以下内容适用于本应用全部功能");
        fitTextViewBody2.setPadding(0, dp(6.0f), 0, 0);
        linearLayout.addView(fitTextViewBody2);
        return linearLayout;
    }

    private View buildWarningCard() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(UI.stroked(UI.WRONG_BG, UI.WRONG, 2, 16.0f, this));
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(18.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(UI.badge(this, "务 必 注 意", UI.WRONG, -1, 11.5f));
        linearLayout.addView(linearLayout2);
        FitTextView fitTextViewBody = UI.body(this, 18.0f, UI.WRONG);
        fitTextViewBody.setText("如果只刷题，不背书，考试不考里面的原题，最后挂科了不要赖学委");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        fitTextViewBody.setGravity(17);
        fitTextViewBody.setPadding(0, dp(14.0f), 0, dp(2.0f));
        linearLayout.addView(fitTextViewBody);
        return linearLayout;
    }

    private View buildCard(String str, String[] strArr) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        UI.styleCard(linearLayout, 16.0f);
        linearLayout.setPadding(dp(16.0f), dp(15.0f), dp(16.0f), dp(16.0f));
        FitTextView fitTextViewBody = UI.body(this, 15.0f, UI.PRIMARY);
        fitTextViewBody.setText(str);
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(fitTextViewBody);
        int i = 0;
        while (i < strArr.length) {
            FitTextView fitTextViewBody2 = UI.body(this, 14.0f, UI.TEXT_BODY);
            int i2 = i + 1;
            fitTextViewBody2.setText(i2 + ". " + strArr[i]);
            linearLayout.addView(fitTextViewBody2, UI.match(this, i == 0 ? 10 : 8));
            i = i2;
        }
        return linearLayout;
    }

    private View buildBottomBar() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-1);
        linearLayout.setElevation(dp(8.0f));
        linearLayout.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(18.0f));
        if (this.mandatory) {
            FitTextView fitTextViewBody = UI.body(this, 12.0f, UI.TEXT_FAINT);
            this.tvHint = fitTextViewBody;
            fitTextViewBody.setText("请滑动阅读至底部后，再点「同意并继续」");
            this.tvHint.setGravity(17);
            this.tvHint.setPadding(0, 0, 0, dp(10.0f));
            linearLayout.addView(this.tvHint);
        }
        RowLayout rowLayoutRow = UI.row(this);
        if (this.mandatory) {
            TextView textViewOutlineButton = UI.outlineButton(this, "不同意，退出", UI.TEXT_SUB, 14.0f, 14.5f);
            textViewOutlineButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    AgreementActivity.this.finishAffinity();
                }
            });
            addBtn(rowLayoutRow, textViewOutlineButton, 1.0f, 10);
            TextView textViewButton = UI.button(this, "请先阅读至底部", UI.DIVIDER, UI.DIVIDER, UI.TEXT_FAINT, 14.0f, 14.5f);
            this.btnAgree = textViewButton;
            textViewButton.setEnabled(false);
            this.btnAgree.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    AgreementActivity.this.onAgree();
                }
            });
            addBtn(rowLayoutRow, this.btnAgree, 1.25f, 0);
        } else {
            TextView textViewButton2 = UI.button(this, "我知道了", UI.PRIMARY, UI.PRIMARY_DARK, -1, 14.0f, 15.0f);
            textViewButton2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    AgreementActivity.this.finish();
                }
            });
            addBtn(rowLayoutRow, textViewButton2, 1.0f, 0);
        }
        linearLayout.addView(rowLayoutRow, new LinearLayout.LayoutParams(-1, -2));
        return linearLayout;
    }

    private void addBtn(RowLayout rowLayout, View view, float f, int i) {
        RowLayout.LayoutParams layoutParams = new RowLayout.LayoutParams(0, -2, f);
        layoutParams.rightMargin = dp(i);
        layoutParams.centerVertical = true;
        rowLayout.addView(view, layoutParams);
    }

    public void onAgree() {
        Store.setAgreed(this);
        startActivity(new Intent(this, (Class<?>) MainActivity.class));
        finish();
    }

    private void activateAgree() {
        TextView textView;
        if (this.bottomReached || (textView = this.btnAgree) == null) {
            return;
        }
        this.bottomReached = true;
        textView.setText("同意并继续");
        this.btnAgree.setTextColor(-1);
        this.btnAgree.setBackground(UI.pressable(UI.rounded(UI.PRIMARY, 14.0f, this), UI.rounded(UI.PRIMARY_DARK, 14.0f, this)));
        this.btnAgree.setEnabled(true);
        TextView textView2 = this.tvHint;
        if (textView2 != null) {
            textView2.setText("已阅读完毕，感谢配合");
            this.tvHint.setTextColor(UI.CORRECT);
        }
    }

    public void checkBottom() {
        BottomScroll bottomScroll;
        if (this.bottomReached || (bottomScroll = this.scroll) == null) {
            return;
        }
        View childAt = bottomScroll.getChildAt(0);
        if (childAt == null || childAt.getHeight() <= 0) {
            return;
        }
        int iDp = dp(12.0f);
        boolean z = childAt.getHeight() <= this.scroll.getHeight();
        boolean z2 = childAt.getHeight() <= (this.scroll.getHeight() + this.scroll.getScrollY()) + iDp;
        if (z || z2) {
            activateAgree();
        }
    }

    private final class BottomScroll extends ScrollView {
        BottomScroll(Context context) {
            super(context);
        }

        @Override
        protected void onScrollChanged(int i, int i2, int i3, int i4) {
            super.onScrollChanged(i, i2, i3, i4);
            AgreementActivity.this.checkBottom();
        }

        @Override
        protected void onLayout(boolean z, int i, int i2, int i3, int i4) {
            super.onLayout(z, i, i2, i3, i4);
            AgreementActivity.this.checkBottom();
        }
    }

    private int dp(float f) {
        return UI.dp(this, f);
    }
}
