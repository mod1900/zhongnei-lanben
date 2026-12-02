package com.zhongnei.lanben;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 答题界面：支持八种题型
 * 单选(4选1)/多选(5选多)/判断(√×)/填空/名词解释/简答/问答/病案分析
 */
public class QuizActivity extends Activity {

    private List<Question> questions = new ArrayList<>();
    private int index = 0;
    private boolean[] doneFlags;
    private boolean[] correctFlags;
    private int correctInSession = 0;

    // 交互状态
    private int singleSelected = -1;          // 单选当前选中
    private boolean[] multiSelected;          // 多选勾选
    private String judgeSelected = "";        // 判断选择 √/×
    private boolean subjectiveRevealed = false; // 主观题是否已看答案

    private TextView tvProgress, tvChapter, tvStem, tvResult, tvAnalysis, tvTypeBadge, tip;
    private LinearLayout optionsBox;         // 选项容器
    private TextView[] optButtons = new TextView[5];
    private TextView btnSubmit, btnReveal, btnNext, btnPrev, btnFav, btnNumbers;
    private TextView btnMastered, btnNotMastered;
    private LinearLayout analysisCard, selfEvalBox;

    private String mode, chapter, disease;
    private AlertDialog numberDialog;
    private static final String[] LABELS = {"A", "B", "C", "D", "E"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra(MainActivity.EXTRA_MODE);
        chapter = getIntent().getStringExtra(MainActivity.EXTRA_CHAPTER);
        disease = getIntent().getStringExtra(MainActivity.EXTRA_DISEASE);
        buildQuestionList();
        doneFlags = new boolean[questions.size()];
        correctFlags = new boolean[questions.size()];
        setTitle(modeTitle());

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(UI.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 26));
        root.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // 顶部
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 12));
        top.setBackground(UI.rounded(UI.CARD, 14, this));
        page.addView(top, lpMatch(0));
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(15);
        tvProgress.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        top.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        btnNumbers = UI.button(this, "选题号", UI.MINT, UI.ACCENT, UI.PRIMARY, 10, 13);
        btnNumbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        top.addView(btnNumbers, new LinearLayout.LayoutParams(UI.dp(this, 66),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        btnFav = UI.button(this, "☆", UI.MINT, UI.GOLD_BG, UI.GOLD, 10, 15);
        btnFav.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Question q = questions.get(index);
                Store.toggleFav(QuizActivity.this, q.id);
                boolean f = Store.isFav(QuizActivity.this, q.id);
                btnFav.setText(f ? "★" : "☆");
                toast(f ? "已加入收藏" : "已取消收藏");
            }
        });
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(UI.dp(this, 42),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        fp.leftMargin = UI.dp(this, 6);
        top.addView(btnFav, fp);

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
        TextView noBadge = UI.circleBadge(this, "Q", UI.PRIMARY, Color.WHITE, 34);
        stemCard.addView(noBadge);
        LinearLayout stemRight = new LinearLayout(this);
        stemRight.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sr = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        sr.leftMargin = UI.dp(this, 12);
        stemCard.addView(stemRight, sr);
        tvTypeBadge = new TextView(this);
        tvTypeBadge.setTextSize(11);
        tvTypeBadge.setTextColor(UI.BLUE);
        tvTypeBadge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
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

        // 选项容器（单选/多选/判断共用）
        optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(optionsBox, lpMatch(0));
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            TextView b = UI.outlineButton(this, "", UI.TEXT_DARK, 12, 15);
            b.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            b.setPadding(UI.dp(this, 14), UI.dp(this, 13), UI.dp(this, 10), UI.dp(this, 13));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onOptionClick(idx); }
            });
            optButtons[i] = b;
            optionsBox.addView(b, lpMatch(8));
        }

        // 结果
        tvResult = new TextView(this);
        tvResult.setTextSize(15);
        tvResult.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tvResult.setPadding(UI.dp(this, 4), UI.dp(this, 14), UI.dp(this, 4), UI.dp(this, 2));
        page.addView(tvResult, lpMatch(0));

        // 解析卡片
        analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setBackground(UI.rounded(UI.GOLD_BG, 12, this));
        analysisCard.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 14));
        page.addView(analysisCard, lpMatch(8));
        TextView anaTitle = new TextView(this);
        anaTitle.setText("▍详细解析 / 参考答案");
        anaTitle.setTextColor(UI.GOLD);
        anaTitle.setTextSize(14);
        anaTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        analysisCard.addView(anaTitle);
        tvAnalysis = new TextView(this);
        tvAnalysis.setTextColor(Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setTextSize(14);
        tvAnalysis.setLineSpacing(UI.dp(this, 3), 1.16f);
        tvAnalysis.setTextIsSelectable(true);
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        analysisCard.addView(tvAnalysis);

        // 主观题自评
        selfEvalBox = new LinearLayout(this);
        selfEvalBox.setOrientation(LinearLayout.HORIZONTAL);
        selfEvalBox.setWeightSum(2);
        page.addView(selfEvalBox, lpMatch(10));
        btnMastered = UI.button(this, "✓ 已掌握", UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, 12, 15);
        btnMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(true); }
        });
        selfEvalBox.addView(btnMastered, lpWeight(1, 0));
        btnNotMastered = UI.button(this, "✗ 未掌握", UI.WRONG_BG, UI.WRONG, UI.WRONG, 12, 15);
        btnNotMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(false); }
        });
        LinearLayout.LayoutParams nm = lpWeight(1, 0);
        nm.leftMargin = UI.dp(this, 9);
        selfEvalBox.addView(btnNotMastered, nm);
        selfEvalBox.setVisibility(View.GONE);

        // 提交 / 查看参考答案
        LinearLayout actionBox = new LinearLayout(this);
        actionBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(actionBox, lpMatch(18));
        btnSubmit = UI.button(this, "提交答案", UI.ACCENT, UI.ACCENT_DEEP, Color.WHITE, 12, 16);
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onSubmit(); }
        });
        actionBox.addView(btnSubmit, lpMatch(0));
        btnReveal = UI.button(this, "查看参考答案", UI.BLUE, UI.BLUE, Color.WHITE, 12, 16);
        btnReveal.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { revealSubjective(); }
        });
        actionBox.addView(btnReveal, lpMatch(8));
        btnReveal.setVisibility(View.GONE);

        // 上一题 / 下一题
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        page.addView(nav, lpMatch(9));
        btnPrev = UI.button(this, "← 上一题", UI.CARD, UI.MINT, UI.PRIMARY, 12, 15);
        btnPrev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index > 0) { index--; loadQuestion(); }
                else toast("已经是第一题");
            }
        });
        nav.addView(btnPrev, lpWeight(1, 0));
        btnNext = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, Color.WHITE, 12, 15);
        btnNext.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { nextQuestion(); }
        });
        LinearLayout.LayoutParams np = lpWeight(1, 0);
        np.leftMargin = UI.dp(this, 9);
        nav.addView(btnNext, np);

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
            Collections.shuffle(questions, new Random());
        } else if (MainActivity.MODE_FAV.equals(mode)) {
            Set<String> ids = Store.getFavSet(this);
            for (Question q : QuestionBank.getAll()) if (ids.contains(String.valueOf(q.id))) questions.add(q);
        } else {
            questions = new ArrayList<>(QuestionBank.getAll());
            Collections.shuffle(questions, new Random());
        }
    }

    private String modeTitle() {
        if (MainActivity.MODE_DISEASE.equals(mode)) return disease + " · " + questions.size() + "题";
        if (MainActivity.MODE_CHAPTER.equals(mode)) return chapter + " · " + questions.size() + "题";
        if (MainActivity.MODE_WRONG.equals(mode)) return "错题本 · " + questions.size() + "题";
        if (MainActivity.MODE_FAV.equals(mode)) return "我的收藏 · " + questions.size() + "题";
        return "随机练习 · " + questions.size() + " 题";
    }

    private boolean isObjective(Question q) {
        return Question.SINGLE.equals(q.type) || Question.MULTI.equals(q.type) || Question.JUDGE.equals(q.type);
    }

    private void loadQuestion() {
        if (questions.isEmpty()) return;
        Question q = questions.get(index);
        singleSelected = -1;
        multiSelected = new boolean[5];
        judgeSelected = "";
        subjectiveRevealed = false;
        answered = doneFlags[index];

        tvProgress.setText("第 " + (index+1) + " / " + questions.size() + " 题    本次答对 " + correctInSession);
        tvTypeBadge.setText("【" + q.typeName() + "】");
        tvChapter.setText(q.chapter + " / " + q.disease + "   ·   难度 " + star(q.difficulty));
        tvStem.setText(q.stem);
        btnFav.setText(Store.isFav(this, q.id) ? "★" : "☆");
        tvResult.setText("");
        tvAnalysis.setText("");
        analysisCard.setVisibility(View.GONE);
        selfEvalBox.setVisibility(View.GONE);
        btnSubmit.setVisibility(View.GONE);
        btnReveal.setVisibility(View.GONE);
        actionBoxVisibility(true);

        if (Question.SINGLE.equals(q.type)) {
            tip.setText("请选择正确答案（单选）");
            renderOptions(q.options.length, q);
        } else if (Question.MULTI.equals(q.type)) {
            tip.setText("请选择正确答案（多选，可勾选多个）");
            renderOptions(q.options.length, q);
        } else if (Question.JUDGE.equals(q.type)) {
            tip.setText("请判断正误");
            renderJudge(q);
        } else {
            // 填空/主观题：隐藏选项，显示"查看参考答案"
            optionsBox.setVisibility(View.GONE);
            tip.setText(Question.BLANK.equals(q.type) ? "请在心中作答，再对照参考答案" : "先自行思考作答，再对照参考答案");
            btnSubmit.setVisibility(View.GONE);
            btnReveal.setVisibility(View.VISIBLE);
        }

        if (answered) {
            if (isObjective(q)) {
                revealAnswer(correctFlags[index], q);
            } else {
                showReference(q);
            }
        }
    }

    private void actionBoxVisibility(boolean show) {
        // 提交与查看按钮各自控制，这里保留占位
    }

    private void renderOptions(int n, Question q) {
        optionsBox.setVisibility(View.VISIBLE);
        for (int i = 0; i < 5; i++) {
            if (i < n) {
                optButtons[i].setText(LABELS[i] + ".  " + q.options[i]);
                optButtons[i].setVisibility(View.VISIBLE);
                styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
            } else {
                optButtons[i].setVisibility(View.GONE);
            }
        }
        btnSubmit.setVisibility(View.VISIBLE);
    }

    private void renderJudge(final Question q) {
        optionsBox.setVisibility(View.VISIBLE);
        // 只显示两个按钮
        optButtons[0].setText("√  正确");
        optButtons[0].setVisibility(View.VISIBLE);
        styleOption(0, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
        optButtons[1].setText("×  错误");
        optButtons[1].setVisibility(View.VISIBLE);
        styleOption(1, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
        for (int i = 2; i < 5; i++) optButtons[i].setVisibility(View.GONE);
        btnSubmit.setVisibility(View.VISIBLE);
    }

    private void onOptionClick(int idx) {
        if (answered) return;
        Question q = questions.get(index);
        if (Question.SINGLE.equals(q.type)) {
            singleSelected = idx;
            for (int i = 0; i < q.options.length; i++) {
                if (i == idx) styleOption(i, UI.MINT, UI.ACCENT, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
            }
        } else if (Question.MULTI.equals(q.type)) {
            multiSelected[idx] = !multiSelected[idx];
            for (int i = 0; i < q.options.length; i++) {
                if (multiSelected[i]) styleOption(i, UI.MINT, UI.ACCENT, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            judgeSelected = (idx == 0) ? "√" : "×";
            for (int i = 0; i < 2; i++) {
                if ((i == 0 && idx == 0) || (i == 1 && idx == 1)) styleOption(i, UI.MINT, UI.ACCENT, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_DARK);
            }
        }
    }

    private void styleOption(int i, int bg, int stroke, int textColor) {
        optButtons[i].setBackground(UI.pressable(
                UI.stroked(bg, stroke, 1, 12, this),
                UI.stroked(UI.MINT, UI.ACCENT, 1, 12, this)));
        optButtons[i].setTextColor(textColor);
    }

    private void onSubmit() {
        if (answered) return;
        Question q = questions.get(index);
        boolean correct = false;
        if (Question.SINGLE.equals(q.type)) {
            if (singleSelected < 0) { toast("请先选择一个答案"); return; }
            correct = (singleSelected == q.answer);
        } else if (Question.MULTI.equals(q.type)) {
            int chosen = 0;
            for (int i=0;i<5;i++) if (multiSelected[i]) chosen++;
            if (chosen == 0) { toast("请至少选择一项"); return; }
            Set<Integer> sel = new HashSet<>();
            for (int i=0;i<5;i++) if (multiSelected[i]) sel.add(i);
            Set<Integer> ans = new HashSet<>();
            for (int a : q.answers) ans.add(a);
            correct = sel.equals(ans);
        } else if (Question.JUDGE.equals(q.type)) {
            if (judgeSelected.isEmpty()) { toast("请选择正确或错误"); return; }
            correct = judgeSelected.equals(q.judgeAnswer);
        }
        answered = true;
        doneFlags[index] = true;
        correctFlags[index] = correct;
        Store.record(this, q.id, correct);
        if (correct) correctInSession++;
        revealAnswer(correct, q);
    }

    /** 客观题判分后展示 */
    private void revealAnswer(boolean correct, Question q) {
        btnSubmit.setVisibility(View.GONE);
        if (Question.SINGLE.equals(q.type)) {
            for (int i = 0; i < q.options.length; i++) {
                if (i == q.answer) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT);
                else if (!correct && i == singleSelected) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_FAINT);
            }
        } else if (Question.MULTI.equals(q.type)) {
            Set<Integer> ans = new HashSet<>();
            for (int a : q.answers) ans.add(a);
            for (int i = 0; i < q.options.length; i++) {
                if (ans.contains(i)) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT);
                else if (multiSelected[i] && !correct) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_FAINT);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            int ai = q.judgeAnswer.equals("√") ? 0 : 1;
            for (int i = 0; i < 2; i++) {
                if (i == ai) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT);
                else if (!correct && ((i==0&&judgeSelected.equals("√"))||(i==1&&judgeSelected.equals("×"))))
                    styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.TEXT_FAINT);
            }
        }
        if (correct) {
            tvResult.setText("✓ 回答正确");
            tvResult.setTextColor(UI.CORRECT);
        } else {
            tvResult.setText("✗ 回答错误 · 正确答案：" + answerText(q));
            tvResult.setTextColor(UI.WRONG);
        }
        tvAnalysis.setText(q.analysis.isEmpty() ? "（本题无解析）" : q.analysis);
        analysisCard.setVisibility(View.VISIBLE);
    }

    private String answerText(Question q) {
        if (Question.SINGLE.equals(q.type)) return LABELS[q.answer];
        if (Question.MULTI.equals(q.type)) {
            StringBuilder s = new StringBuilder();
            for (int a : q.answers) s.append(LABELS[a]);
            return s.toString();
        }
        if (Question.JUDGE.equals(q.type)) return q.judgeAnswer;
        return "";
    }

    /** 主观题：查看参考答案 */
    private void revealSubjective() {
        if (subjectiveRevealed) return;
        subjectiveRevealed = true;
        showReference(questions.get(index));
    }

    private void showReference(Question q) {
        btnReveal.setVisibility(View.GONE);
        StringBuilder sb = new StringBuilder();
        if (Question.BLANK.equals(q.type)) {
            sb.append("参考答案：\n");
            for (int i=0;i<q.blanks.length;i++) sb.append("  空").append(i+1).append("：").append(q.blanks[i]).append("\n");
        } else {
            sb.append(q.reference);
        }
        if (q.analysis != null && !q.analysis.isEmpty()) {
            sb.append("\n\n【解析】").append(q.analysis);
        }
        tvAnalysis.setText(sb.toString());
        analysisCard.setVisibility(View.VISIBLE);
        tvResult.setText("对照参考答案，评估掌握情况");
        tvResult.setTextColor(UI.BLUE);
        selfEvalBox.setVisibility(View.VISIBLE);
    }

    /** 主观题自评 */
    private void selfEval(boolean mastered) {
        if (answered) return;
        answered = true;
        doneFlags[index] = true;
        correctFlags[index] = mastered;
        Question q = questions.get(index);
        Store.record(this, q.id, mastered);
        if (mastered) correctInSession++;
        selfEvalBox.setVisibility(View.GONE);
        tvResult.setText(mastered ? "✓ 已标记掌握" : "✗ 已标记未掌握（将进入错题本）");
        tvResult.setTextColor(mastered ? UI.CORRECT : UI.WRONG);
    }

    private void nextQuestion() {
        if (index < questions.size()-1) { index++; loadQuestion(); }
        else {
            toast("本组练习完成！本次答对 " + correctInSession + "/" + questions.size() + " 题");
            finish();
        }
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
        public View getView(final int p, View cv, android.view.ViewGroup parent) {
            TextView t = new TextView(QuizActivity.this);
            t.setText(String.valueOf(p+1));
            t.setTextSize(15);
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            int bg, tc;
            if (p == index) { bg = UI.PRIMARY; tc = Color.WHITE; }
            else if (doneFlags[p]) { bg = correctFlags[p]?UI.CORRECT_BG:UI.WRONG_BG; tc = correctFlags[p]?UI.CORRECT:UI.WRONG; }
            else { bg = UI.MINT; tc = UI.PRIMARY; }
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(bg);
            t.setBackground(gd);
            t.setTextColor(tc);
            int px = UI.dp(QuizActivity.this, 46);
            t.setWidth(px); t.setHeight(px);
            t.setClickable(true);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    index = p; loadQuestion();
                    if (numberDialog != null) numberDialog.dismiss();
                }
            });
            return t;
        }
    }

    private boolean answered;

    private String star(int n) {
        StringBuilder s = new StringBuilder();
        for (int i=0;i<n;i++) s.append("★");
        return s.toString();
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
