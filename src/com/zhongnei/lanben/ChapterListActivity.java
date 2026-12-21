package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.zhongnei.lanben.Sheet;
import java.util.ArrayList;

public class ChapterListActivity extends Activity {
    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(UI.BG);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f), UI.dp(this, 28.0f));
        scrollView.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(buildHeader());
        int i = 0;
        while (true) {
            int i2 = 14;
            if (i < QuestionBank.SECTIONS.length) {
                LinearLayout linearLayoutBuildSection = buildSection(QuestionBank.SECTIONS[i], i);
                if (i == 0) {
                    i2 = 16;
                }
                linearLayout.addView(linearLayoutBuildSection, UI.match(this, i2));
                i++;
            } else {
                TextView textView = new TextView(this);
                textView.setText("点击病种可选择答题或背题；点击大类右上角可练习整章");
                textView.setTextColor(UI.TEXT_FAINT);
                textView.setTextSize(11.5f);
                textView.setGravity(17);
                textView.setPadding(UI.dp(this, 8.0f), UI.dp(this, 18.0f), UI.dp(this, 8.0f), 0);
                linearLayout.addView(textView);
                linearLayout.addView(buildBottomBar(), UI.match(this, 14));
                setContentView(scrollView);
                return;
            }
        }
    }

    private LinearLayout buildHeader() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 24.0f, this));
        linearLayout.setPadding(UI.dp(this, 18.0f), UI.dp(this, 18.0f), UI.dp(this, 18.0f), UI.dp(this, 18.0f));
        linearLayout.setElevation(UI.dp(this, 2.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this);
        textView.setText("‹");
        textView.setTextColor(-1);
        textView.setTextSize(28.0f);
        textView.setPadding(UI.dp(this, 2.0f), 0, UI.dp(this, 10.0f), 0);
        textView.setClickable(true);
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ChapterListActivity.this.finish();
            }
        });
        linearLayout2.addView(textView);
        FitTextView fitTextViewBody = UI.body(this, 22.0f, -1);
        fitTextViewBody.setText("章节题库");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(fitTextViewBody, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(UI.pill(this, QuestionBank.size() + " 题", 872415231, -1, 11.5f));
        linearLayout.addView(linearLayout2);
        FitTextView fitTextViewBody2 = UI.body(this, 12.5f, UI.TEXT_ON_PRIMARY);
        fitTextViewBody2.setText("按教学进度逐章突破，答案与解析随时可查");
        fitTextViewBody2.setPadding(UI.dp(this, 2.0f), UI.dp(this, 7.0f), 0, 0);
        linearLayout.addView(fitTextViewBody2);
        return linearLayout;
    }

    private LinearLayout buildSection(String[] strArr, int i) {
        String str = strArr[0];
        int iChapterCount = QuestionBank.chapterCount(str);
        int iDoneCountOf = Store.doneCountOf(this, QuestionBank.getByChapter(str));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        UI.styleCard(linearLayout, 18.0f);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(UI.dp(this, 14.0f), UI.dp(this, 10.0f), UI.dp(this, 12.0f), UI.dp(this, 8.0f));
        linearLayout2.addView(UI.softTile(this, String.valueOf(i + 1), UI.tint(UI.ACCENT, 0.14f), UI.PRIMARY_SOFT, 34.0f));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = UI.dp(this, 11.0f);
        FitTextView fitTextViewBody = UI.body(this, 16.5f, UI.TEXT_DARK);
        fitTextViewBody.setText(str);
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout3.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 11.5f, UI.TEXT_FAINT);
        fitTextViewBody2.setText((strArr.length - 1) + " 个病种 · " + iChapterCount + " 题 · 已做 " + iDoneCountOf);
        fitTextViewBody2.setPadding(0, UI.dp(this, 3.0f), 0, 0);
        linearLayout3.addView(fitTextViewBody2);
        linearLayout2.addView(linearLayout3, layoutParams);
        TextView textViewButton = UI.pill(this, "整章练习", UI.MINT, UI.PRIMARY, 12.0f);
        textViewButton.setPadding(UI.dp(this, 12.0f), UI.dp(this, 8.0f), UI.dp(this, 12.0f), UI.dp(this, 8.0f));
        textViewButton.setMinHeight(UI.dp(this, 44.0f));
        textViewButton.setClickable(true);
        textViewButton.setBackground(UI.pressable(UI.rounded(UI.MINT, 99.0f, this), UI.rounded(UI.MINT_DEEP, 99.0f, this)));
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ChapterListActivity.this.chooseMode(str, null);
            }
        });
        linearLayout2.addView(textViewButton);
        linearLayout.addView(linearLayout2);
        ProgressBar progressBarHorizontalProgress = UI.horizontalProgress(this);
        progressBarHorizontalProgress.setProgress(iChapterCount <= 0 ? 0 : (iDoneCountOf * 100) / iChapterCount);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, UI.dp(this, 4.0f));
        layoutParams2.leftMargin = UI.dp(this, 14.0f);
        layoutParams2.rightMargin = UI.dp(this, 14.0f);
        linearLayout.addView(progressBarHorizontalProgress, layoutParams2);
        View view = new View(this);
        view.setBackgroundColor(UI.HAIRLINE);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, UI.dp(this, 1.0f));
        layoutParams3.topMargin = UI.dp(this, 13.0f);
        linearLayout.addView(view, layoutParams3);
        int i3 = 1;
        while (i3 < strArr.length) {
            final String str3 = strArr[i3];
            int diseaseCount = QuestionBank.diseaseCount(str3);
            int iDoneCountOf2 = Store.doneCountOf(this, QuestionBank.getByDisease(str3));
            LinearLayout linearLayout4 = new LinearLayout(this);
            linearLayout4.setOrientation(0);
            linearLayout4.setGravity(16);
            linearLayout4.setPadding(UI.dp(this, 14.0f), UI.dp(this, 14.0f), UI.dp(this, 8.0f), UI.dp(this, 14.0f));
            linearLayout4.setBackground(UI.pressable(UI.rounded(-1, 14.0f, this), UI.rounded(UI.MINT, 14.0f, this)));
            linearLayout4.setClickable(true);
            linearLayout4.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view2) {
                    ChapterListActivity.this.chooseMode(null, str3);
                }
            });
            FitTextView fitTextViewBody3 = UI.body(this, 15.0f, UI.TEXT_BODY);
            fitTextViewBody3.setText(str3);
            linearLayout4.addView(fitTextViewBody3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            FitTextView fitTextViewBody4 = UI.body(this, 11.5f, UI.TEXT_FAINT);
            fitTextViewBody4.setText(iDoneCountOf2 + " / " + diseaseCount);
            fitTextViewBody4.setGravity(17);
            linearLayout4.addView(fitTextViewBody4);
            linearLayout4.addView(UI.chevron(this, UI.TEXT_FAINT));
            linearLayout.addView(linearLayout4);
            i3++;
        }
        return linearLayout;
    }

    public void chooseMode(final String str, final String str2) {
        final boolean z = str2 != null;
        String str3 = z ? str2 : str;
        int iDiseaseCount = z ? QuestionBank.diseaseCount(str2) : QuestionBank.chapterCount(str);
        if (iDiseaseCount == 0) {
            toast("该范围暂无题目");
            return;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Sheet.Item("答", UI.ACCENT, "开始答题", "作答后查看解析", iDiseaseCount + " 题"));
        arrayList.add(new Sheet.Item("背", UI.BLUE, "背题模式", "直接看答案与解析", iDiseaseCount + " 题"));
        Sheet.list(this, str3, iDiseaseCount + " 题 · 共两种练习方式", arrayList, new Sheet.OnPick() {
            @Override
            public void onPick(int i) {
                String str4 = z ? "disease" : "chapter";
                if (i == 0) {
                    ChapterListActivity chapterListActivity = ChapterListActivity.this;
                    chapterListActivity.startActivity(QuizActivity.newSessionIntent(chapterListActivity, str4, str, str2));
                    return;
                }
                Intent intent = new Intent(ChapterListActivity.this, (Class<?>) ReviewActivity.class);
                intent.putExtra(MainActivity.EXTRA_MODE, str4);
                if (z) {
                    intent.putExtra("disease", str2);
                } else {
                    intent.putExtra("chapter", str);
                }
                ChapterListActivity.this.startActivity(intent);
            }
        });
    }

    private LinearLayout buildBottomBar() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setWeightSum(4.0f);
        UI.styleCard(linearLayout, 16.0f);
        linearLayout.setPadding(UI.dp(this, 6.0f), UI.dp(this, 6.0f), UI.dp(this, 6.0f), UI.dp(this, 6.0f));
        linearLayout.addView(navItem("首页", false, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ChapterListActivity.this.finish();
            }
        }), UI.weight(this, 1.0f, 0));
        linearLayout.addView(navItem("章节", true, null), UI.weight(this, 1.0f, 0));
        linearLayout.addView(navItem("收藏", false, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (Store.favCount(ChapterListActivity.this) == 0) {
                    ChapterListActivity.this.toast("暂无收藏题目");
                } else {
                    ChapterListActivity chapterListActivity = ChapterListActivity.this;
                    chapterListActivity.startActivity(QuizActivity.newSessionIntent(chapterListActivity, MainActivity.MODE_FAV, null, null));
                }
            }
        }), UI.weight(this, 1.0f, 0));
        linearLayout.addView(navItem("刷题", false, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ChapterListActivity chapterListActivity = ChapterListActivity.this;
                chapterListActivity.startActivity(QuizActivity.newSessionIntent(chapterListActivity, MainActivity.MODE_RANDOM, null, null));
            }
        }), UI.weight(this, 1.0f, 0));
        return linearLayout;
    }

    private TextView navItem(String str, boolean z, View.OnClickListener onClickListener) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(13.5f);
        textView.setGravity(17);
        textView.setPadding(UI.dp(this, 4.0f), UI.dp(this, 12.0f), UI.dp(this, 4.0f), UI.dp(this, 12.0f));
        textView.setTextColor(z ? UI.PRIMARY : UI.TEXT_SUB);
        textView.setTypeface(z ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        if (z) {
            textView.setBackground(UI.rounded(UI.MINT, 12.0f, this));
        }
        if (onClickListener != null) {
            textView.setClickable(true);
            textView.setOnClickListener(onClickListener);
        }
        return textView;
    }

    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }
}
