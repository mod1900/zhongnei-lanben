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

    private TextView tvDone, tvAccuracy, tvCorrect, tvAnswer;
    private TextView tvWrongSub, tvFavSub;

    @Override
    protected void onResume() {
        super.onResume();
        refreshStats();
    }

    private void refreshStats() {
        if (tvDone != null) tvDone.setText(String.valueOf(Store.doneQuestionCount(this)));
        if (tvAccuracy != null) tvAccuracy.setText(Store.accuracy(this) + "%");
        if (tvCorrect != null) tvCorrect.setText(String.valueOf(Store.correctCount(this)));
        if (tvAnswer != null) tvAnswer.setText(String.valueOf(Store.answerCount(this)));
        if (tvWrongSub != null) tvWrongSub.setText(Store.getWrongSet(this).size() + " 题待攻克");
        if (tvFavSub != null) tvFavSub.setText(Store.getFavSet(this).size() + " 题已收藏");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        root.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 28));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        page.addView(buildStats(), lpMatch(14));

        // ---------- 开始练习 ----------
        page.addView(UI.sectionTitle(this, "开始练习"), lpMatch(20));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setWeightSum(2);
        page.addView(row1, lpMatch(12));
        TextView[] sub1 = new TextView[1];
        row1.addView(featureCard("随", UI.ACCENT, "随机刷题", "全部题目 · 随机顺序", sub1,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(MainActivity.this, QuizActivity.class);
                        i.putExtra(EXTRA_MODE, MODE_RANDOM);
                        startActivity(i);
                    }
                }), lpWeight(1));
        TextView[] sub2 = new TextView[1];
        row1.addView(featureCard("背", UI.BLUE, "背题模式", "看题看答案 · 快速记忆", sub2,
                new View.OnClickListener() {
                    public void onClick(View v) { openReviewPicker(); }
                }), lpWeight(1, 12));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setWeightSum(2);
        page.addView(row2, lpMatch(12));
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
                }), lpWeight(1));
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
                }), lpWeight(1, 12));
        tvFavSub = sub4[0];

        // ---------- 章节题库入口 ----------
        page.addView(UI.sectionTitle(this, "章节题库"), lpMatch(20));
        page.addView(buildChapterEntry(), lpMatch(12));

        // ---------- 底部操作 ----------
        TextView btnUpdate = UI.outlineButton(this, "检 查 更 新", UI.PRIMARY, 12, 14);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在检查更新…");
                UpdateManager.checkUpdate(MainActivity.this, true);
            }
        });
        page.addView(btnUpdate, lpMatch(22));

        TextView btnReset = new TextView(this);
        btnReset.setText("清空学习记录");
        btnReset.setTextColor(UI.TEXT_FAINT);
        btnReset.setTextSize(12);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setPadding(0, UI.dp(this, 12), 0, 0);
        btnReset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("清空学习记录")
                        .setMessage("将清除全部答题记录、错题本与收藏，确定吗？")
                        .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                Store.clearAll(MainActivity.this);
                                refreshStats();
                                toast("学习记录已清空");
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        page.addView(btnReset, lpMatch(2));

        setContentView(root);
        refreshStats();
        UpdateManager.checkUpdate(this, false);
    }

    /** 渐变头部横幅：品牌名 + 副标题 + 版本与题数 */
    private LinearLayout buildHeader() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 20, this));
        h.setPadding(UI.dp(this, 22), UI.dp(this, 24), UI.dp(this, 22), UI.dp(this, 22));
        h.setElevation(UI.dp(this, 4));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText("中内蓝本");
        name.setTextColor(Color.WHITE);
        name.setTextSize(28);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(UI.badge(this, "v" + BuildConfig.VERSION_NAME, 0x33FFFFFF, Color.WHITE, 12));
        h.addView(top);

        TextView sub = new TextView(this);
        sub.setText("中医内科学 · 章节精练题库");
        sub.setTextColor(Color.rgb(0xCF, 0xE8, 0xDA));
        sub.setTextSize(13);
        sub.setPadding(0, UI.dp(this, 6), 0, 0);
        h.addView(sub);

        int dc = 0;
        for (String[] sec : QuestionBank.SECTIONS) dc += sec.length - 1;
        TextView meta = new TextView(this);
        meta.setText(QuestionBank.CHAPTERS.length + " 大类 · " + dc + " 病种 · "
                + QuestionBank.size() + " 题 · 八种题型");
        meta.setTextColor(Color.rgb(0xB6, 0xDC, 0xC8));
        meta.setTextSize(11.5f);
        meta.setPadding(0, UI.dp(this, 12), 0, 0);
        h.addView(meta);
        return h;
    }

    /** 统计卡片 */
    private LinearLayout buildStats() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        UI.styleCard(card, 16);
        card.setPadding(UI.dp(this, 4), UI.dp(this, 16), UI.dp(this, 4), UI.dp(this, 16));

        tvDone = statValue(UI.PRIMARY);
        tvAccuracy = statValue(UI.ACCENT);
        tvCorrect = statValue(UI.CORRECT);
        tvAnswer = statValue(UI.BLUE);
        card.addView(statCell("已做题", tvDone), lpWeight(1));
        card.addView(statCell("正确率", tvAccuracy), lpWeight(1));
        card.addView(statCell("答对", tvCorrect), lpWeight(1));
        card.addView(statCell("作答", tvAnswer), lpWeight(1));
        return card;
    }

    private TextView statValue(int color) {
        TextView v = new TextView(this);
        v.setTextColor(color);
        v.setTextSize(20);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private LinearLayout statCell(String label, TextView value) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.addView(value);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(UI.TEXT_FAINT);
        l.setTextSize(11);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, UI.dp(this, 4), 0, 0);
        cell.addView(l);
        return cell;
    }

    /** 功能入口卡片：彩色徽章 + 标题 + 副标题 */
    private LinearLayout featureCard(String badge, int badgeColor, String title, String subtitle,
                                     TextView[] outSub, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 13), UI.dp(this, 15), UI.dp(this, 10), UI.dp(this, 15));
        card.setBackground(UI.pressable(UI.rounded(UI.CARD, 16, this), UI.rounded(UI.MINT, 16, this)));
        card.setElevation(UI.dp(this, 2));
        card.setOnClickListener(click);

        card.addView(UI.circleBadge(this, badge, badgeColor, Color.WHITE, 42));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = UI.dp(this, 11);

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

    /** 章节题库入口大卡 */
    private LinearLayout buildChapterEntry() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        card.setBackground(UI.pressable(
                UI.gradient(UI.PRIMARY, UI.ACCENT, 16, this),
                UI.gradient(UI.PRIMARY_DARK, UI.ACCENT_DEEP, 16, this)));
        card.setElevation(UI.dp(this, 3));
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ChapterListActivity.class));
            }
        });
        card.addView(UI.circleBadge(this, "章", 0x33FFFFFF, Color.WHITE, 44));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        tp.leftMargin = UI.dp(this, 13);
        TextView et = new TextView(this);
        et.setText("按病种刷题");
        et.setTextColor(Color.WHITE);
        et.setTextSize(17);
        et.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(et);
        TextView es = new TextView(this);
        es.setText("逐病精练 · 题数与解析一目了然");
        es.setTextColor(Color.rgb(0xCF, 0xE8, 0xDA));
        es.setTextSize(11);
        es.setPadding(0, UI.dp(this, 3), 0, 0);
        text.addView(es);
        card.addView(text, tp);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(Color.WHITE);
        arrow.setTextSize(26);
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
                    + QuestionBank.chapterCount(QuestionBank.CHAPTERS[i]) + " 题）";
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
    private LinearLayout.LayoutParams lpWeight(float weight) { return lpWeight(weight, 0); }
    private LinearLayout.LayoutParams lpWeight(float weight, int leftMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        p.leftMargin = UI.dp(this, leftMargin);
        return p;
    }
}
