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

/** 主界面：中内蓝本 —— 中医内科学刷题 */
public class MainActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CHAPTER = "chapter";
    public static final String EXTRA_DISEASE = "disease";
    public static final String MODE_CHAPTER = "chapter";
    public static final String MODE_DISEASE = "disease";  // 按具体病种练习
    public static final String MODE_RANDOM = "random";   // 答题：全部题目随机
    public static final String MODE_ALL    = "all";      // 背题：全部题目顺序
    public static final String MODE_WRONG  = "wrong";
    public static final String MODE_FAV    = "fav";

    private LinearLayout statsContainer;
    private TextView tvWrongSub, tvFavSub;

    @Override
    protected void onResume() {
        super.onResume();
        if (statsContainer != null) renderStats();
        if (tvWrongSub != null) tvWrongSub.setText(Store.getWrongSet(this).size() + " 题待攻克");
        if (tvFavSub != null) tvFavSub.setText(Store.getFavSet(this).size() + " 题已收藏");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("中内蓝本");

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 28));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader(), lpMatch(0));

        statsContainer = new LinearLayout(this);
        statsContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(statsContainer, lpMatch(12));
        renderStats();

        // ---------- 开始练习 ----------
        page.addView(UI.sectionTitle(this, "开始练习"), lpMatch(18));
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setWeightSum(2);
        page.addView(row1, lpMatch(10));
        TextView[] sub1 = new TextView[1];
        row1.addView(featureCard("随", UI.ACCENT, "随机刷题", "全部题目 · 随机顺序", sub1,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(MainActivity.this, QuizActivity.class);
                        i.putExtra(EXTRA_MODE, MODE_RANDOM);
                        startActivity(i);
                    }
                }), lpWeight(1, 0));

        TextView[] sub2 = new TextView[1];
        row1.addView(featureCard("背", UI.BLUE, "背题模式", "看题看答案 · 快速记忆", sub2,
                new View.OnClickListener() {
                    public void onClick(View v) { openReviewPicker(); }
                }), lpWeight(1, 10));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setWeightSum(2);
        page.addView(row2, lpMatch(10));
        final TextView[] sub3 = new TextView[1];
        row2.addView(featureCard("错", UI.WRONG, "错题本", "0 题待攻克", sub3,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        if (Store.getWrongSet(MainActivity.this).isEmpty()) {
                            toast("暂无错题，继续保持！"); return;
                        }
                        Intent i = new Intent(MainActivity.this, QuizActivity.class);
                        i.putExtra(EXTRA_MODE, MODE_WRONG);
                        startActivity(i);
                    }
                }), lpWeight(1, 0));
        tvWrongSub = sub3[0];

        final TextView[] sub4 = new TextView[1];
        row2.addView(featureCard("藏", UI.GOLD, "我的收藏", "0 题已收藏", sub4,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        if (Store.getFavSet(MainActivity.this).isEmpty()) {
                            toast("暂无收藏题目"); return;
                        }
                        Intent i = new Intent(MainActivity.this, QuizActivity.class);
                        i.putExtra(EXTRA_MODE, MODE_FAV);
                        startActivity(i);
                    }
                }), lpWeight(1, 10));
        tvFavSub = sub4[0];

        // ---------- 章节题库（按大类 → 病种细化） ----------
        page.addView(UI.sectionTitle(this, "章节题库"), lpMatch(18));
        LinearLayout chapterEntry = new LinearLayout(this);
        chapterEntry.setOrientation(LinearLayout.HORIZONTAL);
        chapterEntry.setGravity(Gravity.CENTER_VERTICAL);
        chapterEntry.setPadding(UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16));
        chapterEntry.setBackground(UI.pressable(
                UI.gradient(UI.PRIMARY, UI.ACCENT, 14, this),
                UI.gradient(UI.PRIMARY_DARK, UI.ACCENT_DEEP, 14, this)));
        chapterEntry.setClickable(true);
        chapterEntry.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ChapterListActivity.class));
            }
        });
        chapterEntry.addView(UI.circleBadge(this, "章", Color.rgb(0x2E,0x8B,0x57), Color.WHITE, 40));
        LinearLayout entryText = new LinearLayout(this);
        entryText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams etp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        etp.leftMargin = UI.dp(this, 12);
        TextView et = new TextView(this);
        et.setText("按病种刷题");
        et.setTextColor(Color.WHITE);
        et.setTextSize(16);
        et.setTypeface(Typeface.DEFAULT_BOLD);
        entryText.addView(et);
        TextView es = new TextView(this);
        int dc = 0;
        for (String[] sec : QuestionBank.SECTIONS) dc += sec.length - 1;
        es.setText(QuestionBank.CHAPTERS.length + " 大类 · " + dc + " 病种 · 逐病精练");
        es.setTextColor(Color.rgb(0xCF, 0xE8, 0xDA));
        es.setTextSize(11);
        es.setPadding(0, UI.dp(this, 3), 0, 0);
        entryText.addView(es);
        chapterEntry.addView(entryText, etp);
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(Color.WHITE);
        arrow.setTextSize(24);
        chapterEntry.addView(arrow);
        page.addView(chapterEntry, lpMatch(0));

        // ---------- 底部操作 ----------
        TextView btnUpdate = UI.outlineButton(this, "检 查 更 新", UI.PRIMARY, 12, 14);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在检查更新…");
                UpdateManager.checkUpdate(MainActivity.this, true);
            }
        });
        page.addView(btnUpdate, lpMatch(20));

        TextView btnReset = new TextView(this);
        btnReset.setText("清空学习记录");
        btnReset.setTextColor(UI.TEXT_FAINT);
        btnReset.setTextSize(12);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setPadding(0, UI.dp(this, 10), 0, UI.dp(this, 4));
        btnReset.setClickable(true);
        btnReset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Store.clearAll(MainActivity.this);
                renderStats();
                if (tvWrongSub != null) tvWrongSub.setText("0 题待攻克");
                if (tvFavSub != null) tvFavSub.setText("0 题已收藏");
                toast("学习记录已清空");
            }
        });
        page.addView(btnReset, lpMatch(2));

        setContentView(root);
        UpdateManager.checkUpdate(this, false);
    }

    /** 渐变头部横幅 */
    private LinearLayout buildHeader() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT_DEEP, 18, this));
        h.setPadding(UI.dp(this, 20), UI.dp(this, 22), UI.dp(this, 20), UI.dp(this, 20));

        TextView name = new TextView(this);
        name.setText("中内蓝本");
        name.setTextColor(Color.WHITE);
        name.setTextSize(27);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        h.addView(name);

        TextView sub = new TextView(this);
        sub.setText("中医内科学 · 章节精练题库");
        sub.setTextColor(Color.rgb(0xCF, 0xE8, 0xDA));
        sub.setTextSize(13);
        sub.setPadding(0, UI.dp(this, 4), 0, 0);
        h.addView(sub);

        TextView meta = new TextView(this);
        meta.setText("v" + BuildConfig.VERSION_NAME + "   共 " + QuestionBank.size() + " 题 · "
                + QuestionBank.CHAPTERS.length + " 大类 · 按病种精练");
        meta.setTextColor(Color.rgb(0xB6, 0xDC, 0xC8));
        meta.setTextSize(11);
        meta.setPadding(0, UI.dp(this, 12), 0, 0);
        h.addView(meta);
        return h;
    }

    /** 统计卡片 */
    private void renderStats() {
        statsContainer.removeAllViews();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackground(UI.rounded(UI.CARD, 14, this));
        card.setPadding(UI.dp(this, 4), UI.dp(this, 14), UI.dp(this, 4), UI.dp(this, 14));
        statsContainer.addView(card, lpMatch(0));

        card.addView(statCell("已做", String.valueOf(Store.doneQuestionCount(this)), UI.PRIMARY), lpWeight(1, 0));
        card.addView(statCell("正确率", Store.accuracy(this) + "%", UI.ACCENT), lpWeight(1, 0));
        card.addView(statCell("答对", String.valueOf(Store.correctCount(this)), UI.CORRECT), lpWeight(1, 0));
        card.addView(statCell("作答", String.valueOf(Store.answerCount(this)), UI.BLUE), lpWeight(1, 0));
    }

    private LinearLayout statCell(String label, String value, int color) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(color);
        v.setTextSize(19);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        cell.addView(v);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(UI.TEXT_FAINT);
        l.setTextSize(11);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, UI.dp(this, 2), 0, 0);
        cell.addView(l);
        return cell;
    }

    /** 功能入口卡片：圆形徽章 + 标题 + 副标题 */
    private LinearLayout featureCard(String badge, int badgeColor, String title, String subtitle,
                                     TextView[] outSub, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 10), UI.dp(this, 14));
        card.setBackground(UI.pressable(
                UI.rounded(UI.CARD, 14, this),
                UI.rounded(UI.MINT, 14, this)));
        card.setClickable(true);
        card.setOnClickListener(click);

        card.addView(UI.circleBadge(this, badge, badgeColor, Color.WHITE, 40));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = UI.dp(this, 10);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(UI.TEXT_DARK);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(t);

        TextView s = new TextView(this);
        s.setText(subtitle);
        s.setTextColor(UI.TEXT_FAINT);
        s.setTextSize(10.5f);
        s.setPadding(0, UI.dp(this, 3), 0, 0);
        text.addView(s);
        if (outSub != null && outSub.length > 0) outSub[0] = s;

        card.addView(text, tp);
        return card;
    }

    /** 章节卡片 */
    private LinearLayout chapterCard(String chapter, int count, int no, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 12), UI.dp(this, 11), UI.dp(this, 14), UI.dp(this, 11));
        card.setBackground(UI.pressable(
                UI.rounded(UI.CARD, 12, this),
                UI.rounded(UI.MINT, 12, this)));
        card.setClickable(true);
        card.setOnClickListener(click);

        card.addView(UI.circleBadge(this, String.valueOf(no), UI.MINT, UI.PRIMARY, 34));

        TextView name = new TextView(this);
        name.setText(chapter);
        name.setTextColor(UI.TEXT_DARK);
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        np.leftMargin = UI.dp(this, 12);
        card.addView(name, np);

        TextView cnt = new TextView(this);
        cnt.setText(count + " 题");
        cnt.setTextColor(UI.TEXT_FAINT);
        cnt.setTextSize(12);
        card.addView(cnt);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(UI.TEXT_FAINT);
        arrow.setTextSize(22);
        arrow.setPadding(UI.dp(this, 8), 0, 0, 0);
        card.addView(arrow);
        return card;
    }

    /** 背题范围选择 */
    private void openReviewPicker() {
        int n = QuestionBank.CHAPTERS.length;
        // 0=全部, 1..n=大类, n+1=按病种, n+2=收藏, n+3=错题
        final String[] names = new String[n + 4];
        names[0] = "全部题目（" + QuestionBank.size() + " 题）";
        for (int i = 0; i < n; i++) {
            names[i + 1] = QuestionBank.CHAPTERS[i] + "（"
                    + QuestionBank.getByChapter(QuestionBank.CHAPTERS[i]).size() + " 题）";
        }
        names[n + 1] = "按具体病种背题";
        names[n + 2] = "我的收藏（" + Store.getFavSet(this).size() + " 题）";
        names[n + 3] = "错题本（" + Store.getWrongSet(this).size() + " 题）";

        new AlertDialog.Builder(this)
                .setTitle("选择背题范围")
                .setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int n = QuestionBank.CHAPTERS.length;
                        if (which == n + 1) {
                            startActivity(new Intent(MainActivity.this, ChapterListActivity.class));
                            return;
                        }
                        Intent i = new Intent(MainActivity.this, ReviewActivity.class);
                        if (which == 0) {
                            i.putExtra(EXTRA_MODE, MODE_ALL);
                        } else if (which <= n) {
                            i.putExtra(EXTRA_MODE, MODE_CHAPTER);
                            i.putExtra(EXTRA_CHAPTER, QuestionBank.CHAPTERS[which - 1]);
                        } else if (which == n + 2) {
                            i.putExtra(EXTRA_MODE, MODE_FAV);
                        } else {
                            i.putExtra(EXTRA_MODE, MODE_WRONG);
                        }
                        startActivity(i);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private LinearLayout.LayoutParams lpMatch(int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = UI.dp(this, topMargin);
        return p;
    }

    private LinearLayout.LayoutParams lpWeight(float weight, int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        p.topMargin = UI.dp(this, topMargin);
        return p;
    }
}
