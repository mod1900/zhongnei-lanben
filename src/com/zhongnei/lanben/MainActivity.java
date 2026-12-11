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

/** 主界面：中内蓝本 —— 中医内科学刷题 */
public class MainActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CHAPTER = "chapter";
    public static final String EXTRA_DISEASE = "disease";
    public static final String MODE_CHAPTER = "chapter";
    public static final String MODE_DISEASE = "disease";  // 按具体病种练习
    public static final String MODE_RANDOM = "random";    // 答题：全部题目随机
    public static final String MODE_ALL    = "all";       // 背题：全部题目顺序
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
        root.setClipToPadding(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 32));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        page.addView(buildStats(), UI.match(this, 14));

        // ---------- 开始练习 ----------
        page.addView(UI.sectionTitle(this, "开始练习"), UI.match(this, 22));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setWeightSum(2);
        page.addView(row1, UI.match(this, 12));
        final TextView[] sub2 = new TextView[1];
        row1.addView(featureCard("随", UI.ACCENT, "随机刷题", "全部题目 · 随机顺序", null,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(MainActivity.this, QuizActivity.class);
                        i.putExtra(EXTRA_MODE, MODE_RANDOM);
                        startActivity(i);
                    }
                }), UI.weight(this, 1, 0));
        row1.addView(featureCard("背", UI.BLUE, "背题模式", "看题看答案 · 快速记忆", sub2,
                new View.OnClickListener() {
                    public void onClick(View v) { openReviewPicker(); }
                }), UI.weight(this, 1, 10));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setWeightSum(2);
        page.addView(row2, UI.match(this, 10));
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
                }), UI.weight(this, 1, 0));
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
                }), UI.weight(this, 1, 10));
        tvFavSub = sub4[0];

        // ---------- 章节题库入口 ----------
        page.addView(UI.sectionTitle(this, "章节题库"), UI.match(this, 22));
        page.addView(buildChapterEntry(), UI.match(this, 12));

        // ---------- 底部操作 ----------
        TextView btnUpdate = UI.outlineButton(this, "检 查 更 新", UI.PRIMARY, 14, 14);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在检查更新…");
                UpdateManager.checkUpdate(MainActivity.this, true);
            }
        });
        page.addView(btnUpdate, UI.match(this, 24));

        TextView btnReset = new TextView(this);
        btnReset.setText("清空学习记录");
        btnReset.setTextColor(UI.TEXT_FAINT);
        btnReset.setTextSize(12);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setPadding(0, UI.dp(this, 14), 0, 0);
        btnReset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Sheet.confirm(MainActivity.this, "清空学习记录",
                        "将清除全部答题记录、错题本与收藏，此操作不可恢复。",
                        "确认清空", "取消", new Runnable() {
                            public void run() {
                                Store.clearAll(MainActivity.this);
                                refreshStats();
                                toast("学习记录已清空");
                            }
                        });
            }
        });
        page.addView(btnReset, UI.match(this, 2));

        setContentView(root);
        refreshStats();
        UpdateManager.checkUpdate(this, false);
    }

    /** 渐变头部横幅：品牌名 + 副标题 + 版本与题数 */
    private LinearLayout buildHeader() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 22, this));
        h.setPadding(UI.dp(this, 22), UI.dp(this, 24), UI.dp(this, 22), UI.dp(this, 22));
        h.setElevation(UI.dp(this, 3));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText("中内蓝本");
        name.setTextColor(Color.WHITE);
        name.setTextSize(27);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(UI.badge(this, "v" + BuildConfig.VERSION_NAME, 0x33FFFFFF, Color.WHITE, 12));
        h.addView(top);

        TextView sub = new TextView(this);
        sub.setText("中医内科学 · 章节精练题库");
        sub.setTextColor(Color.rgb(0xD3, 0xEC, 0xE0));
        sub.setTextSize(13.5f);
        sub.setPadding(0, UI.dp(this, 6), 0, 0);
        h.addView(sub);

        int dc = 0;
        for (String[] sec : QuestionBank.SECTIONS) dc += sec.length - 1;
        TextView meta = new TextView(this);
        meta.setText(QuestionBank.CHAPTERS.length + " 大类 · " + dc + " 病种 · "
                + QuestionBank.size() + " 题 · 八种题型");
        meta.setTextColor(Color.rgb(0xBC, 0xDF, 0xCD));
        meta.setTextSize(11.5f);
        meta.setPadding(0, UI.dp(this, 12), 0, 0);
        h.addView(meta);
        return h;
    }

    /** 统计卡片 */
    private LinearLayout buildStats() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        UI.styleCard(card, 18);
        card.setPadding(UI.dp(this, 4), UI.dp(this, 16), UI.dp(this, 4), UI.dp(this, 16));

        tvDone = statValue(UI.PRIMARY);
        tvAccuracy = statValue(UI.ACCENT);
        tvCorrect = statValue(UI.CORRECT);
        tvAnswer = statValue(UI.BLUE);
        card.addView(statCell("已做题", tvDone), UI.weight(this, 1, 0));
        card.addView(statCell("正确率", tvAccuracy), UI.weight(this, 1, 0));
        card.addView(statCell("答对", tvCorrect), UI.weight(this, 1, 0));
        card.addView(statCell("作答", tvAnswer), UI.weight(this, 1, 0));
        return card;
    }

    private TextView statValue(int color) {
        TextView v = new TextView(this);
        v.setTextColor(color);
        v.setTextSize(20);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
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
        l.setTextSize(11.5f);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, UI.dp(this, 5), 0, 0);
        cell.addView(l);
        return cell;
    }

    /** 功能入口卡片：彩色徽章 + 标题 + 副标题 */
    private LinearLayout featureCard(String badge, int badgeColor, String title, String subtitle,
                                     TextView[] outSub, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UI.dp(this, 13), UI.dp(this, 16), UI.dp(this, 10), UI.dp(this, 16));
        card.setBackground(UI.pressable(UI.rounded(UI.CARD, 18, this), UI.rounded(UI.MINT, 18, this)));
        card.setElevation(UI.dp(this, 1.5f));
        card.setClickable(true);
        card.setOnClickListener(click);

        card.addView(UI.circleBadge(this, badge, badgeColor, Color.WHITE, 42));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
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
        s.setTextSize(11);
        s.setPadding(0, UI.dp(this, 4), 0, 0);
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
        card.setPadding(UI.dp(this, 16), UI.dp(this, 19), UI.dp(this, 16), UI.dp(this, 19));
        card.setBackground(UI.pressable(
                UI.gradient(UI.PRIMARY, UI.ACCENT, 18, this),
                UI.gradient(UI.PRIMARY_DARK, UI.ACCENT_DEEP, 18, this)));
        card.setElevation(UI.dp(this, 2.5f));
        card.setClickable(true);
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
        es.setTextColor(Color.rgb(0xD3, 0xEC, 0xE0));
        es.setTextSize(11.5f);
        es.setPadding(0, UI.dp(this, 4), 0, 0);
        text.addView(es);
        card.addView(text, tp);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(Color.WHITE);
        arrow.setTextSize(26);
        card.addView(arrow);
        return card;
    }

    /** 背题范围选择（底部面板） */
    private void openReviewPicker() {
        final List<Sheet.Item> items = new ArrayList<>();
        items.add(new Sheet.Item("全", UI.PRIMARY, "全部题目", "顺序背题 · 覆盖全部题型",
                QuestionBank.size() + " 题"));
        for (String ch : QuestionBank.CHAPTERS) {
            items.add(new Sheet.Item(null, 0, ch, null,
                    QuestionBank.chapterCount(ch) + " 题"));
        }
        items.add(new Sheet.Item("病", UI.ACCENT, "按具体病种背题", "逐个病种突破",
                QuestionBank.SECTIONS.length + " 大类"));
        items.add(new Sheet.Item("藏", UI.GOLD, "我的收藏", null,
                Store.getFavSet(this).size() + " 题"));
        items.add(new Sheet.Item("错", UI.WRONG, "错题本", null,
                Store.getWrongSet(this).size() + " 题"));

        final int n = QuestionBank.CHAPTERS.length;
        Sheet.list(this, "选择背题范围", "答案与解析同步展示，可随时选题号跳转", items,
                new Sheet.OnPick() {
                    public void onPick(int which) {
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
                });
    }

    private void toast(String s) { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); }
}
