package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 章节题库：大类 → 病种，支持整章或单病种答题、背题。 */
public class ChapterListActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        root.setFillViewport(true);
        root.setClipToPadding(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 28));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        for (int i = 0; i < QuestionBank.SECTIONS.length; i++) {
            page.addView(buildSection(QuestionBank.SECTIONS[i], i), UI.match(this, i == 0 ? 16 : 14));
        }

        TextView tip = new TextView(this);
        tip.setText("点击病种可选择答题或背题；点击大类右上角可练习整章");
        tip.setTextColor(UI.TEXT_FAINT);
        tip.setTextSize(11.5f);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(UI.dp(this, 8), UI.dp(this, 18), UI.dp(this, 8), 0);
        page.addView(tip);
        page.addView(buildBottomBar(), UI.match(this, 14));
        setContentView(root);
    }

    private LinearLayout buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 22, this));
        header.setPadding(UI.dp(this, 20), UI.dp(this, 20), UI.dp(this, 20), UI.dp(this, 20));
        header.setElevation(UI.dp(this, 3));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(Color.WHITE);
        back.setTextSize(30);
        back.setPadding(UI.dp(this, 2), 0, UI.dp(this, 12), 0);
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        top.addView(back);
        TextView title = new TextView(this);
        title.setText("章节题库");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(UI.badge(this, QuestionBank.size() + " 题", 0x33FFFFFF, Color.WHITE, 12));
        header.addView(top);

        TextView sub = new TextView(this);
        sub.setText("按教学进度逐章突破，答案与解析随时可查");
        sub.setTextColor(Color.rgb(0xD5, 0xEC, 0xDE));
        sub.setTextSize(12.5f);
        sub.setPadding(UI.dp(this, 2), UI.dp(this, 8), 0, 0);
        header.addView(sub);
        return header;
    }

    private LinearLayout buildSection(final String[] section, int sectionIndex) {
        final String chapter = section[0];
        int total = QuestionBank.chapterCount(chapter);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(card, 18);

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(UI.dp(this, 14), UI.dp(this, 15), UI.dp(this, 12), UI.dp(this, 13));
        heading.addView(UI.circleBadge(this, String.valueOf(sectionIndex + 1), UI.MINT, UI.PRIMARY, 34));
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        tp.leftMargin = UI.dp(this, 12);
        TextView title = new TextView(this);
        title.setText(chapter);
        title.setTextColor(UI.TEXT_DARK);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleBox.addView(title);
        TextView count = new TextView(this);
        count.setText((section.length - 1) + " 个病种 · " + total + " 题");
        count.setTextColor(UI.TEXT_FAINT);
        count.setTextSize(11.5f);
        count.setPadding(0, UI.dp(this, 3), 0, 0);
        titleBox.addView(count);
        heading.addView(titleBox, tp);
        TextView practice = UI.button(this, "整章练习", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 10, 12);
        practice.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { chooseMode(chapter, null); }
        });
        heading.addView(practice);
        card.addView(heading);
        card.addView(UI.divider(this));

        for (int i = 1; i < section.length; i++) {
            final String disease = section[i];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14));
            row.setBackground(UI.pressable(
                    UI.rounded(UI.CARD, 8, this), UI.rounded(UI.MINT, 8, this)));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { chooseMode(null, disease); }
            });
            TextView name = new TextView(this);
            name.setText(disease);
            name.setTextColor(UI.TEXT_BODY);
            name.setTextSize(15);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(UI.badge(this, QuestionBank.diseaseCount(disease) + " 题",
                    UI.MINT, UI.PRIMARY, 11.5f));
            TextView arrow = new TextView(this);
            arrow.setText(" ›");
            arrow.setTextColor(UI.TEXT_FAINT);
            arrow.setTextSize(22);
            row.addView(arrow);
            card.addView(row);
            if (i < section.length - 1) {
                View divider = UI.divider(this);
                LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, UI.dp(this, 1));
                dp.leftMargin = UI.dp(this, 16);
                dp.rightMargin = UI.dp(this, 16);
                card.addView(divider, dp);
            }
        }
        return card;
    }

    /** 选择练习方式（底部面板） */
    private void chooseMode(final String chapter, final String disease) {
        final boolean byDisease = disease != null;
        final String scope = byDisease ? disease : chapter;
        final int count = byDisease ? QuestionBank.diseaseCount(disease)
                : QuestionBank.chapterCount(chapter);
        if (count == 0) {
            toast("该范围暂无题目");
            return;
        }

        List<Sheet.Item> items = new ArrayList<>();
        items.add(new Sheet.Item("答", UI.ACCENT, "开始答题", "作答后查看解析", count + " 题"));
        items.add(new Sheet.Item("背", UI.BLUE, "背题模式", "直接看答案与解析", count + " 题"));

        Sheet.list(this, scope, count + " 题 · 共两种练习方式", items, new Sheet.OnPick() {
            public void onPick(int which) {
                Intent intent = new Intent(ChapterListActivity.this,
                        which == 0 ? QuizActivity.class : ReviewActivity.class);
                intent.putExtra(MainActivity.EXTRA_MODE,
                        byDisease ? MainActivity.MODE_DISEASE : MainActivity.MODE_CHAPTER);
                if (byDisease) intent.putExtra(MainActivity.EXTRA_DISEASE, disease);
                else intent.putExtra(MainActivity.EXTRA_CHAPTER, chapter);
                startActivity(intent);
            }
        });
    }

    private LinearLayout buildBottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setWeightSum(4);
        UI.styleCard(bar, 16);
        bar.setPadding(UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 6));
        bar.addView(navItem("首页", false, new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        }), UI.weight(this, 1, 0));
        bar.addView(navItem("章节", true, null), UI.weight(this, 1, 0));
        bar.addView(navItem("收藏", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (Store.getFavSet(ChapterListActivity.this).isEmpty()) {
                    toast("暂无收藏题目");
                    return;
                }
                Intent intent = new Intent(ChapterListActivity.this, QuizActivity.class);
                intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_FAV);
                startActivity(intent);
            }
        }), UI.weight(this, 1, 0));
        bar.addView(navItem("刷题", false, new View.OnClickListener() {
            public void onClick(View v) {
                Intent intent = new Intent(ChapterListActivity.this, QuizActivity.class);
                intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_RANDOM);
                startActivity(intent);
            }
        }), UI.weight(this, 1, 0));
        return bar;
    }

    private TextView navItem(String label, boolean active, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(UI.dp(this, 4), UI.dp(this, 11), UI.dp(this, 4), UI.dp(this, 11));
        t.setTextColor(active ? UI.PRIMARY : UI.TEXT_SUB);
        t.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        if (active) t.setBackground(UI.rounded(UI.MINT, 10, this));
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
        }
        return t;
    }

    private void toast(String text) {
        android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_SHORT).show();
    }
}
