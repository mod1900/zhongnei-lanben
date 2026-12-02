package com.zhongnei.lanben;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 章节题库：按「大类 → 具体病种」两级组织，与教学进度同步。
 * 每个病种显示题数，可进入答题或背题模式。
 */
public class ChapterListActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("章节题库");

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 16));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // 顶部横幅
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 16, this));
        header.setPadding(UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16));
        page.addView(header, lpMatch(0));

        TextView title = new TextView(this);
        title.setText("章节题库 · 按病种精练");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        TextView meta = new TextView(this);
        int diseaseCount = 0;
        for (String[] sec : QuestionBank.SECTIONS) diseaseCount += sec.length - 1;
        meta.setText(QuestionBank.CHAPTERS.length + " 大类中内病证 · " + diseaseCount
                + " 个病种 · 共 " + QuestionBank.size() + " 题（含详细解析）");
        meta.setTextColor(Color.rgb(0xD5, 0xEC, 0xDE));
        meta.setTextSize(12);
        meta.setPadding(0, UI.dp(this, 6), 0, 0);
        header.addView(meta);

        // 各大类
        for (int i = 0; i < QuestionBank.SECTIONS.length; i++) {
            final String[] sec = QuestionBank.SECTIONS[i];
            final String chapter = sec[0];
            final String[] diseases = java.util.Arrays.copyOfRange(sec, 1, sec.length);
            int total = 0;
            for (String d : diseases) total += QuestionBank.diseaseCount(d);

            // 大类标题
            TextView groupTitle = new TextView(this);
            groupTitle.setText("  " + chapter + "   " + total + "题");
            groupTitle.setTextColor(UI.PRIMARY);
            groupTitle.setTextSize(15);
            groupTitle.setTypeface(Typeface.DEFAULT_BOLD);
            groupTitle.setGravity(Gravity.CENTER_VERTICAL);
            groupTitle.setPadding(UI.dp(this, 10), UI.dp(this, 9), UI.dp(this, 2), UI.dp(this, 9));
            groupTitle.setBackground(UI.rounded(UI.MINT, 7, this));
            page.addView(groupTitle, lpMatch(i == 0 ? 14 : 12));

            // 病种卡片
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(UI.rounded(UI.CARD, 12, this));
            page.addView(box, lpMatch(6));

            for (int j = 0; j < diseases.length; j++) {
                final String disease = diseases[j];
                box.addView(diseaseRow(disease, QuestionBank.diseaseCount(disease),
                        j < diseases.length - 1));
            }
        }

        TextView tip = new TextView(this);
        tip.setText("点击病种可选择「开始答题」或「背题模式」");
        tip.setTextColor(UI.TEXT_FAINT);
        tip.setTextSize(11);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, UI.dp(this, 14), 0, 0);
        page.addView(tip, lpMatch(0));

        // 底部导航
        page.addView(buildBottomBar(), lpMatch(14));

        setContentView(root);
    }

    /** 病种行：病种名 + 题数 + 开始按钮 */
    private LinearLayout diseaseRow(String disease, int count, boolean showDivider) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UI.dp(this, 13), UI.dp(this, 11), UI.dp(this, 12), UI.dp(this, 11));
        if (showDivider) {
            row.setBackground(UI.pressable(
                    UI.stroked(UI.CARD, UI.DIVIDER, 1, 10, this),
                    UI.stroked(UI.MINT, UI.ACCENT, 1, 10, this)));
        } else {
            row.setBackground(UI.pressable(UI.rounded(UI.CARD, 10, this), UI.rounded(UI.MINT, 10, this)));
        }
        // 单实例监听器复用，避免每行生成匿名内部类导致类膨胀
        row.setOnClickListener(new DiseaseClick(disease));

        TextView badge = UI.circleBadge(this, "病", UI.MINT, UI.ACCENT, 30);
        row.addView(badge);

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        tp.leftMargin = UI.dp(this, 11);
        TextView name = new TextView(this);
        name.setText(disease);
        name.setTextColor(UI.TEXT_DARK);
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(name);
        TextView sub = new TextView(this);
        sub.setText(count + " 题 · 含答案与解析");
        sub.setTextColor(UI.TEXT_FAINT);
        sub.setTextSize(10.5f);
        sub.setPadding(0, UI.dp(this, 2), 0, 0);
        text.addView(sub);
        row.addView(text, tp);

        TextView go = new TextView(this);
        go.setText("开始 ›");
        go.setTextColor(UI.ACCENT);
        go.setTextSize(13);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(go);
        return row;
    }

    /** 单实例监听器，供所有病种行复用，避免生成大量匿名内部类 */
    private class DiseaseClick implements View.OnClickListener {
        private final String disease;
        DiseaseClick(String disease) { this.disease = disease; }
        public void onClick(View v) {
            final int count = QuestionBank.diseaseCount(disease);
            if (count == 0) { Toast.makeText(ChapterListActivity.this, "该病种暂无题目", Toast.LENGTH_SHORT).show(); return; }
            new AlertDialog.Builder(ChapterListActivity.this)
                    .setTitle(disease + "（" + count + " 题）")
                    .setItems(new String[]{"开始答题（答题后看解析）", "背题模式（直接看答案解析）"},
                            new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int which) {
                                    Intent i = new Intent(ChapterListActivity.this,
                                            which == 0 ? QuizActivity.class : ReviewActivity.class);
                                    i.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_DISEASE);
                                    i.putExtra(MainActivity.EXTRA_DISEASE, disease);
                                    startActivity(i);
                                }
                            })
                    .setNegativeButton("取消", null)
                    .show();
        }
    }

    /** 底部导航：首页 / 章节 / 收藏 / 刷题 */
    private LinearLayout buildBottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setWeightSum(4);
        bar.setBackground(UI.rounded(UI.CARD, 12, this));
        bar.setPadding(0, UI.dp(this, 8), 0, UI.dp(this, 8));
        bar.addView(navItem("首页", false, new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        }), lpWeight(1));
        bar.addView(navItem("章节", true, null), lpWeight(1));
        bar.addView(navItem("收藏", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (Store.getFavSet(ChapterListActivity.this).isEmpty()) { toast("暂无收藏题目"); return; }
                Intent i = new Intent(ChapterListActivity.this, QuizActivity.class);
                i.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_FAV);
                startActivity(i);
            }
        }), lpWeight(1));
        bar.addView(navItem("刷题", false, new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(ChapterListActivity.this, QuizActivity.class);
                i.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_RANDOM);
                startActivity(i);
            }
        }), lpWeight(1));
        return bar;
    }

    private TextView navItem(String label, boolean active, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, UI.dp(this, 8), 0, UI.dp(this, 8));
        t.setTextColor(active ? UI.PRIMARY : UI.TEXT_FAINT);
        t.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
        }
        return t;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private LinearLayout.LayoutParams lpMatch(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = UI.dp(this, top);
        return p;
    }
    private LinearLayout.LayoutParams lpWeight(float w) {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, w);
    }
}
