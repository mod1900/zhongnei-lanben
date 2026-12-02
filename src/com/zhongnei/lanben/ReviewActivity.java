package com.zhongnei.lanben;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 背题模式：直接展示题目 + 正确答案/参考答案 + 解析，无需作答，快速浏览记忆。
 * 支持全部八种题型、章节/全部/收藏/错题范围，支持翻页与题号跳转。
 */
public class ReviewActivity extends Activity {

    private List<Question> questions = new ArrayList<>();
    private int index = 0;
    private TextView tvProgress, tvChapter, tvStem, tvFav, tvAnswer, tvAnalysis, tvTypeBadge, tip;
    private TextView[] optButtons = new TextView[5];
    private LinearLayout optionsBox;
    private AlertDialog numberDialog;

    private String mode;
    private String chapter;
    private String disease;
    private static final String[] LABELS = {"A", "B", "C", "D", "E"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra(MainActivity.EXTRA_MODE);
        chapter = getIntent().getStringExtra(MainActivity.EXTRA_CHAPTER);
        disease = getIntent().getStringExtra(MainActivity.EXTRA_DISEASE);
        buildQuestionList();
        setTitle("背题模式 · " + modeTitle());

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 26));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // 顶部标识
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 12));
        banner.setBackground(UI.gradient(UI.ACCENT_DEEP, UI.ACCENT, 14, this));
        page.addView(banner, lpMatch(0));
        TextView bIcon = new TextView(this);
        bIcon.setText("背");
        bIcon.setTextColor(Color.WHITE);
        bIcon.setTextSize(16);
        bIcon.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(Color.rgb(0x1A, 0x5C, 0x45));
        iconBg.setStroke(UI.dp(this, 1), Color.WHITE);
        bIcon.setBackground(iconBg);
        bIcon.setGravity(Gravity.CENTER);
        bIcon.setWidth(UI.dp(this, 30));
        bIcon.setHeight(UI.dp(this, 30));
        banner.addView(bIcon);
        TextView bText = new TextView(this);
        bText.setText("  背题模式 · 直接查看题目与答案要点");
        bText.setTextColor(Color.WHITE);
        bText.setTextSize(13);
        banner.addView(bText);

        // 顶部：进度 + 选题号 + 收藏
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 14), UI.dp(this, 14));
        top.setBackground(UI.rounded(UI.CARD, 14, this));
        page.addView(top, lpMatch(11));
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(15);
        tvProgress.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView btnNumbers = UI.button(this, "选题号", UI.MINT, UI.ACCENT, UI.PRIMARY, 10, 13);
        btnNumbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        top.addView(btnNumbers, new LinearLayout.LayoutParams(UI.dp(this, 66),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        tvFav = UI.button(this, "☆", UI.MINT, UI.GOLD_BG, UI.GOLD, 10, 15);
        tvFav.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Question q = questions.get(index);
                Store.toggleFav(ReviewActivity.this, q.id);
                boolean f = Store.isFav(ReviewActivity.this, q.id);
                tvFav.setText(f ? "★" : "☆");
                toast(f ? "已加入收藏" : "已取消收藏");
            }
        });
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(UI.dp(this, 42),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        fp.leftMargin = UI.dp(this, 6);
        top.addView(tvFav, fp);

        tvChapter = new TextView(this);
        tvChapter.setTextColor(UI.TEXT_SUB);
        tvChapter.setTextSize(12);
        tvChapter.setPadding(UI.dp(this, 4), UI.dp(this, 10), UI.dp(this, 4), UI.dp(this, 8));
        page.addView(tvChapter, lpMatch(0));

        // 题干卡片
        LinearLayout stemCard = new LinearLayout(this);
        stemCard.setOrientation(LinearLayout.HORIZONTAL);
        stemCard.setBackground(UI.rounded(UI.CARD, 14, this));
        stemCard.setPadding(UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16));
        page.addView(stemCard, lpMatch(0));
        LinearLayout stemRight = new LinearLayout(this);
        stemRight.setOrientation(LinearLayout.VERTICAL);
        stemCard.addView(stemRight, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        tvTypeBadge = new TextView(this);
        tvTypeBadge.setTextSize(11);
        tvTypeBadge.setTextColor(UI.BLUE);
        tvTypeBadge.setTypeface(Typeface.DEFAULT_BOLD);
        stemRight.addView(tvTypeBadge);
        tvStem = new TextView(this);
        tvStem.setTextColor(UI.TEXT_DARK);
        tvStem.setTextSize(16);
        tvStem.setLineSpacing(UI.dp(this, 4), 1.12f);
        tvStem.setTextIsSelectable(true);
        stemRight.addView(tvStem, lpMatch(0));

        tip = new TextView(this);
        tip.setTextColor(UI.TEXT_FAINT);
        tip.setTextSize(12);
        tip.setPadding(UI.dp(this, 4), UI.dp(this, 12), UI.dp(this, 4), UI.dp(this, 6));
        page.addView(tip, lpMatch(0));

        // 选项（答案高亮）
        optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(optionsBox, lpMatch(0));
        for (int i = 0; i < 5; i++) {
            TextView b = new TextView(this);
            b.setTextSize(15);
            b.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            b.setPadding(UI.dp(this, 14), UI.dp(this, 13), UI.dp(this, 10), UI.dp(this, 13));
            optButtons[i] = b;
            optionsBox.addView(b, lpMatch(8));
        }

        // 答案 + 解析卡片
        LinearLayout anaCard = new LinearLayout(this);
        anaCard.setOrientation(LinearLayout.VERTICAL);
        anaCard.setBackground(UI.rounded(UI.GOLD_BG, 12, this));
        anaCard.setPadding(UI.dp(this, 14), UI.dp(this, 13), UI.dp(this, 14), UI.dp(this, 14));
        page.addView(anaCard, lpMatch(12));
        tvAnswer = new TextView(this);
        tvAnswer.setTextSize(15);
        tvAnswer.setTypeface(Typeface.DEFAULT_BOLD);
        anaCard.addView(tvAnswer);
        TextView anaTitle = new TextView(this);
        anaTitle.setText("▍详细解析");
        anaTitle.setTextColor(UI.GOLD);
        anaTitle.setTextSize(14);
        anaTitle.setTypeface(Typeface.DEFAULT_BOLD);
        anaTitle.setPadding(0, UI.dp(this, 10), 0, 0);
        anaCard.addView(anaTitle);
        tvAnalysis = new TextView(this);
        tvAnalysis.setTextColor(Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setTextSize(14);
        tvAnalysis.setLineSpacing(UI.dp(this, 3), 1.16f);
        tvAnalysis.setTextIsSelectable(true);
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        anaCard.addView(tvAnalysis);

        // 上一题 / 下一题
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        page.addView(nav, lpMatch(16));
        TextView prev = UI.button(this, "← 上一题", UI.CARD, UI.MINT, UI.PRIMARY, 12, 15);
        prev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index > 0) { index--; loadQuestion(); }
                else toast("已经是第一题");
            }
        });
        nav.addView(prev, lpWeight(1, 0));
        TextView next = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, Color.WHITE, 12, 15);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index < questions.size() - 1) { index++; loadQuestion(); }
                else toast("已是最后一题，背题完成！");
            }
        });
        LinearLayout.LayoutParams np = lpWeight(1, 0);
        np.leftMargin = UI.dp(this, 9);
        nav.addView(next, np);

        loadQuestion();
        setContentView(root);
    }

    private void buildQuestionList() {
        if (MainActivity.MODE_DISEASE.equals(mode)) {
            questions = new ArrayList<>(QuestionBank.getByDisease(disease));
        } else if (MainActivity.MODE_CHAPTER.equals(mode)) {
            questions = new ArrayList<>(QuestionBank.getByChapter(chapter));
        } else if (MainActivity.MODE_WRONG.equals(mode)) {
            Set<String> ids = Store.getWrongSet(this);
            for (Question q : QuestionBank.getAll()) if (ids.contains(String.valueOf(q.id))) questions.add(q);
        } else if (MainActivity.MODE_FAV.equals(mode)) {
            Set<String> ids = Store.getFavSet(this);
            for (Question q : QuestionBank.getAll()) if (ids.contains(String.valueOf(q.id))) questions.add(q);
        } else {
            questions = new ArrayList<>(QuestionBank.getAll());
        }
    }

    private String modeTitle() {
        if (MainActivity.MODE_DISEASE.equals(mode)) return disease;
        if (MainActivity.MODE_CHAPTER.equals(mode)) return chapter;
        if (MainActivity.MODE_WRONG.equals(mode)) return "错题本";
        if (MainActivity.MODE_FAV.equals(mode)) return "我的收藏";
        return "全部题目";
    }

    private void loadQuestion() {
        if (questions.isEmpty()) return;
        Question q = questions.get(index);
        tvProgress.setText("第 " + (index + 1) + " / " + questions.size() + " 题");
        tvTypeBadge.setText("【" + q.typeName() + "】");
        tvChapter.setText(q.chapter + " / " + q.disease + "   ·   难度 " + star(q.difficulty));
        tvStem.setText(q.stem);
        tvFav.setText(Store.isFav(this, q.id) ? "★" : "☆");

        String t = q.type;
        if (Question.SINGLE.equals(t) || Question.MULTI.equals(t)) {
            optionsBox.setVisibility(View.VISIBLE);
            tip.setText("正确答案已高亮");
            int n = q.options.length;
            java.util.Set<Integer> ans = new java.util.HashSet<>();
            if (Question.SINGLE.equals(t)) ans.add(q.answer);
            else for (int a : q.answers) ans.add(a);
            for (int i = 0; i < 5; i++) {
                if (i < n) {
                    optButtons[i].setVisibility(View.VISIBLE);
                    if (ans.contains(i)) {
                        optButtons[i].setBackground(UI.stroked(UI.CORRECT_BG, UI.CORRECT, 1, 12, this));
                        optButtons[i].setTextColor(UI.CORRECT);
                        optButtons[i].setText(LABELS[i] + ".  " + q.options[i] + "   ✓");
                    } else {
                        optButtons[i].setBackground(UI.stroked(UI.CARD, UI.DIVIDER, 1, 12, this));
                        optButtons[i].setTextColor(UI.TEXT_SUB);
                        optButtons[i].setText(LABELS[i] + ".  " + q.options[i]);
                    }
                } else {
                    optButtons[i].setVisibility(View.GONE);
                }
            }
            StringBuilder a = new StringBuilder("正确答案：");
            for (int x : ans) a.append(LABELS[x]);
            a.append("  ").append(Question.SINGLE.equals(t) ? q.options[q.answer] : "");
            tvAnswer.setText(a.toString());
            tvAnswer.setTextColor(UI.CORRECT);
            tvAnalysis.setText(q.analysis.isEmpty() ? "（本题无解析）" : q.analysis);
        } else if (Question.JUDGE.equals(t)) {
            optionsBox.setVisibility(View.VISIBLE);
            tip.setText("正确答案已高亮");
            int ai = q.judgeAnswer.equals("√") ? 0 : 1;
            for (int i = 0; i < 2; i++) {
                optButtons[i].setVisibility(View.VISIBLE);
                String label = (i == 0) ? "√  正确" : "×  错误";
                if (i == ai) {
                    optButtons[i].setBackground(UI.stroked(UI.CORRECT_BG, UI.CORRECT, 1, 12, this));
                    optButtons[i].setTextColor(UI.CORRECT);
                    optButtons[i].setText(label + "   ✓");
                } else {
                    optButtons[i].setBackground(UI.stroked(UI.CARD, UI.DIVIDER, 1, 12, this));
                    optButtons[i].setTextColor(UI.TEXT_SUB);
                    optButtons[i].setText(label);
                }
            }
            for (int i = 2; i < 5; i++) optButtons[i].setVisibility(View.GONE);
            tvAnswer.setText("正确答案：" + q.judgeAnswer);
            tvAnswer.setTextColor(UI.CORRECT);
            tvAnalysis.setText(q.analysis.isEmpty() ? "（本题无解析）" : q.analysis);
        } else {
            // 填空/主观题：隐藏选项，展示参考答案
            optionsBox.setVisibility(View.GONE);
            tip.setText("参考答案如下");
            StringBuilder ref = new StringBuilder();
            if (Question.BLANK.equals(t)) {
                ref.append("参考答案：\n");
                for (int i = 0; i < q.blanks.length; i++)
                    ref.append("  空").append(i+1).append("：").append(q.blanks[i]).append("\n");
            } else {
                ref.append(q.reference);
            }
            tvAnswer.setText(ref.toString());
            tvAnswer.setTextColor(UI.CORRECT);
            tvAnalysis.setText(q.analysis.isEmpty() ? "" : q.analysis);
        }
    }

    private String star(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append("★");
        return s.toString();
    }

    private void openNumberPicker() {
        GridView grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setVerticalSpacing(UI.dp(this, 8));
        grid.setHorizontalSpacing(UI.dp(this, 8));
        grid.setPadding(UI.dp(this, 12), UI.dp(this, 8), UI.dp(this, 12), UI.dp(this, 8));
        grid.setAdapter(new NumberAdapter());
        numberDialog = new AlertDialog.Builder(this)
                .setTitle("选择题号（点击跳转）")
                .setView(grid)
                .setNegativeButton("关闭", null)
                .show();
    }

    private class NumberAdapter extends BaseAdapter {
        public int getCount() { return questions.size(); }
        public Object getItem(int p) { return questions.get(p); }
        public long getItemId(int p) { return p; }
        public View getView(final int p, View cv, ViewGroup parent) {
            TextView t = new TextView(ReviewActivity.this);
            t.setText(String.valueOf(p + 1));
            t.setTextSize(15);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            int bg = (p == index) ? UI.PRIMARY : UI.MINT;
            int tc = (p == index) ? Color.WHITE : UI.PRIMARY;
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(bg);
            t.setBackground(gd);
            t.setTextColor(tc);
            int px = UI.dp(ReviewActivity.this, 46);
            t.setWidth(px);
            t.setHeight(px);
            t.setClickable(true);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    index = p;
                    loadQuestion();
                    if (numberDialog != null) numberDialog.dismiss();
                }
            });
            return t;
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    private LinearLayout.LayoutParams lpMatch(int tm) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = UI.dp(this, tm);
        return p;
    }
    private LinearLayout.LayoutParams lpWeight(float w, int tm) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, w);
        p.topMargin = UI.dp(this, tm);
        return p;
    }
}
