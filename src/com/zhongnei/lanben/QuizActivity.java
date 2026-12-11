package com.zhongnei.lanben;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 答题界面：支持八种题型
 * 单选(4选1)/多选(5选多)/判断(√×)/填空/名词解释/简答/问答/病案分析
 * 记录用户作答，回看已答题时可还原所选答案与对错状态。
 */
public class QuizActivity extends Activity {

    private List<Question> questions = new ArrayList<>();
    private int index = 0;
    private boolean[] doneFlags;
    private boolean[] correctFlags;
    private int correctInSession = 0;

    // 用户作答记录（用于回看已答题时还原所选）
    private int[] selSingle;        // 单选所选索引，-1 未选
    private int[] selMultiMask;     // 多选位掩码
    private String[] selJudge;      // 判断所选

    // 交互状态
    private int singleSelected = -1;
    private boolean[] multiSelected;
    private String judgeSelected = "";
    private boolean subjectiveRevealed = false;
    private boolean answered;

    private TextView tvProgress, tvChapter, tvStem, tvResult, tvAnalysis, tvTypeBadge, tip;
    private ScrollView scrollView;
    private ProgressBar progressBar;
    private LinearLayout optionsBox;
    private LinearLayout[] optRows = new LinearLayout[5];
    private TextView[] optBadges = new TextView[5];
    private TextView[] optTexts = new TextView[5];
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
        restoreQuestionOrder(savedInstanceState);
        if (questions.isEmpty()) { toast("该范围暂无题目"); finish(); return; }

        int n = questions.size();
        doneFlags = new boolean[n];
        correctFlags = new boolean[n];
        selSingle = new int[n];
        selMultiMask = new int[n];
        selJudge = new String[n];
        java.util.Arrays.fill(selSingle, -1);
        java.util.Arrays.fill(selJudge, "");
        restoreSessionState(savedInstanceState);

        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(UI.BG);
        scrollView.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 26));
        scrollView.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildTopBar());
        page.addView(buildMetaRow(), lpMatch(10));
        page.addView(buildStemCard(), lpMatch(8));

        tip = new TextView(this);
        tip.setTextColor(UI.TEXT_FAINT);
        tip.setTextSize(12);
        tip.setPadding(UI.dp(this, 4), UI.dp(this, 12), UI.dp(this, 4), UI.dp(this, 6));
        page.addView(tip);

        // 选项容器
        optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(optionsBox);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UI.dp(this, 12), UI.dp(this, 13), UI.dp(this, 12), UI.dp(this, 13));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onOptionClick(idx); }
            });
            optBadges[i] = UI.circleBadge(this, LABELS[i], UI.MINT, UI.PRIMARY, 30);
            row.addView(optBadges[i]);
            optTexts[i] = new TextView(this);
            optTexts[i].setTextSize(15);
            optTexts[i].setTextColor(UI.TEXT_DARK);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.leftMargin = UI.dp(this, 12);
            row.addView(optTexts[i], tp);
            optRows[i] = row;
            optionsBox.addView(row, lpMatch(8));
        }

        // 结果横幅
        tvResult = new TextView(this);
        tvResult.setTextSize(15);
        tvResult.setTypeface(Typeface.DEFAULT_BOLD);
        tvResult.setGravity(Gravity.CENTER);
        tvResult.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12));
        tvResult.setVisibility(View.GONE);
        page.addView(tvResult, lpMatch(12));

        // 解析卡片
        analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setBackground(UI.stroked(UI.GOLD_BG, UI.GOLD, 1, 12, this));
        analysisCard.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 14));
        analysisCard.setVisibility(View.GONE);
        TextView anaTitle = new TextView(this);
        anaTitle.setText("详细解析 / 参考答案");
        anaTitle.setTextColor(UI.GOLD);
        anaTitle.setTextSize(14);
        anaTitle.setTypeface(Typeface.DEFAULT_BOLD);
        analysisCard.addView(anaTitle);
        tvAnalysis = new TextView(this);
        tvAnalysis.setTextColor(Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setTextSize(14);
        tvAnalysis.setLineSpacing(UI.dp(this, 3), 1.16f);
        tvAnalysis.setTextIsSelectable(true);
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        analysisCard.addView(tvAnalysis);
        page.addView(analysisCard, lpMatch(10));

        // 主观题自评
        selfEvalBox = new LinearLayout(this);
        selfEvalBox.setOrientation(LinearLayout.HORIZONTAL);
        selfEvalBox.setWeightSum(2);
        btnMastered = UI.button(this, "✓ 已掌握", UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, 12, 15);
        btnMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(true); }
        });
        selfEvalBox.addView(btnMastered, lpWeight(1));
        btnNotMastered = UI.button(this, "✗ 未掌握", UI.WRONG_BG, UI.WRONG, UI.WRONG, 12, 15);
        btnNotMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(false); }
        });
        selfEvalBox.addView(btnNotMastered, lpWeight(1, 10));
        selfEvalBox.setVisibility(View.GONE);
        page.addView(selfEvalBox, lpMatch(12));

        // 提交 / 查看参考答案
        btnSubmit = UI.button(this, "提交答案", UI.ACCENT, UI.ACCENT_DEEP, Color.WHITE, 12, 16);
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onSubmit(); }
        });
        page.addView(btnSubmit, lpMatch(18));
        btnReveal = UI.button(this, "查看参考答案", UI.BLUE, UI.BLUE, Color.WHITE, 12, 16);
        btnReveal.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { revealSubjective(); }
        });
        btnReveal.setVisibility(View.GONE);
        page.addView(btnReveal, lpMatch(10));

        // 上一题 / 下一题
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        btnPrev = UI.button(this, "← 上一题", UI.CARD, UI.MINT, UI.PRIMARY, 12, 15);
        btnPrev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index > 0) { saveCurrentSelection(); index--; loadQuestion(); }
                else toast("已经是第一题");
            }
        });
        nav.addView(btnPrev, lpWeight(1));
        btnNext = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, Color.WHITE, 12, 15);
        btnNext.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { nextQuestion(); }
        });
        nav.addView(btnNext, lpWeight(1, 10));
        page.addView(nav, lpMatch(12));

        setContentView(scrollView);
        loadQuestion();
    }

    /** 顶部栏：返回 + 进度 + 选题号 + 收藏 */
    private LinearLayout buildTopBar() {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(top, 14);
        top.setPadding(UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 12));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(26);
        back.setTextColor(UI.PRIMARY);
        back.setPadding(UI.dp(this, 2), 0, UI.dp(this, 10), 0);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        row.addView(back);
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(14);
        tvProgress.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        btnNumbers = UI.button(this, "选题号", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 8, 12);
        btnNumbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        row.addView(btnNumbers);
        btnFav = new TextView(this);
        btnFav.setText("☆");
        btnFav.setTextSize(24);
        btnFav.setTextColor(UI.GOLD);
        btnFav.setGravity(Gravity.CENTER);
        btnFav.setPadding(UI.dp(this, 10), 0, UI.dp(this, 2), 0);
        btnFav.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Question q = questions.get(index);
                Store.toggleFav(QuizActivity.this, q.id);
                boolean f = Store.isFav(QuizActivity.this, q.id);
                btnFav.setText(f ? "★" : "☆");
                toast(f ? "已加入收藏" : "已取消收藏");
            }
        });
        row.addView(btnFav);
        top.addView(row);

        progressBar = UI.horizontalProgress(this);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UI.dp(this, 6));
        pp.topMargin = UI.dp(this, 12);
        top.addView(progressBar, pp);
        return top;
    }

    /** 元信息行：题型徽章 + 章节病种 */
    private LinearLayout buildMetaRow() {
        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        tvTypeBadge = UI.badge(this, "", UI.BLUE_BG, UI.BLUE, 11);
        meta.addView(tvTypeBadge);
        tvChapter = new TextView(this);
        tvChapter.setTextColor(UI.TEXT_SUB);
        tvChapter.setTextSize(12);
        tvChapter.setPadding(UI.dp(this, 10), 0, 0, 0);
        meta.addView(tvChapter, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return meta;
    }

    /** 题干卡片 */
    private LinearLayout buildStemCard() {
        LinearLayout stemCard = new LinearLayout(this);
        stemCard.setOrientation(LinearLayout.HORIZONTAL);
        UI.styleCard(stemCard, 16);
        stemCard.setPadding(UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        TextView noBadge = UI.circleBadge(this, "Q", UI.PRIMARY, Color.WHITE, 34);
        stemCard.addView(noBadge);
        tvStem = new TextView(this);
        tvStem.setTextColor(UI.TEXT_DARK);
        tvStem.setTextSize(16);
        tvStem.setLineSpacing(UI.dp(this, 4), 1.14f);
        tvStem.setTextIsSelectable(true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        sp.leftMargin = UI.dp(this, 13);
        stemCard.addView(tvStem, sp);
        return stemCard;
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

    private void restoreQuestionOrder(Bundle state) {
        if (state == null) return;
        int[] ids = state.getIntArray("question_ids");
        if (ids == null || ids.length == 0) return;
        java.util.HashMap<Integer, Question> byId = new java.util.HashMap<>();
        for (Question q : QuestionBank.getAll()) byId.put(q.id, q);
        List<Question> restored = new ArrayList<>(ids.length);
        for (int id : ids) {
            Question q = byId.get(id);
            if (q == null) return;
            restored.add(q);
        }
        questions = restored;
    }

    private void restoreSessionState(Bundle state) {
        if (state == null) return;
        index = Math.max(0, Math.min(state.getInt("index", 0), questions.size() - 1));
        correctInSession = state.getInt("correct_in_session", 0);
        copy(state.getBooleanArray("done_flags"), doneFlags);
        copy(state.getBooleanArray("correct_flags"), correctFlags);
        copy(state.getIntArray("selected_single"), selSingle);
        copy(state.getIntArray("selected_multi"), selMultiMask);
        copy(state.getStringArray("selected_judge"), selJudge);
    }

    private void copy(boolean[] source, boolean[] target) {
        if (source != null && source.length == target.length) System.arraycopy(source, 0, target, 0, target.length);
    }
    private void copy(int[] source, int[] target) {
        if (source != null && source.length == target.length) System.arraycopy(source, 0, target, 0, target.length);
    }
    private void copy(String[] source, String[] target) {
        if (source != null && source.length == target.length) System.arraycopy(source, 0, target, 0, target.length);
    }

    private boolean isObjective(Question q) {
        return Question.SINGLE.equals(q.type) || Question.MULTI.equals(q.type) || Question.JUDGE.equals(q.type);
    }

    private void loadQuestion() {
        if (questions.isEmpty()) return;
        Question q = questions.get(index);
        singleSelected = selSingle[index];
        multiSelected = maskToBool(selMultiMask[index]);
        judgeSelected = selJudge[index];
        subjectiveRevealed = false;
        answered = doneFlags[index];

        int total = questions.size();
        tvProgress.setText((index + 1) + " / " + total + "  ·  答对 " + correctInSession);
        progressBar.setProgress((index + 1) * 100 / total);
        tvTypeBadge.setText(q.typeName());
        tvChapter.setText(q.chapter + " / " + q.disease + " · " + star(q.difficulty));
        tvStem.setText(q.stem);
        btnFav.setText(Store.isFav(this, q.id) ? "★" : "☆");
        tvResult.setVisibility(View.GONE);
        tvAnalysis.setText("");
        analysisCard.setVisibility(View.GONE);
        selfEvalBox.setVisibility(View.GONE);
        btnSubmit.setVisibility(View.GONE);
        btnReveal.setVisibility(View.GONE);

        if (Question.SINGLE.equals(q.type)) {
            tip.setText("请选择正确答案（单选）");
            renderOptions(q.options.length, q);
        } else if (Question.MULTI.equals(q.type)) {
            tip.setText("请选择正确答案（多选，可勾选多个）");
            renderOptions(q.options.length, q);
        } else if (Question.JUDGE.equals(q.type)) {
            tip.setText("请判断正误");
            renderJudge();
        } else {
            optionsBox.setVisibility(View.GONE);
            tip.setText(Question.BLANK.equals(q.type) ? "请在心中作答，再对照参考答案" : "先自行思考作答，再对照参考答案");
            btnReveal.setVisibility(answered ? View.GONE : View.VISIBLE);
        }

        if (answered) {
            if (isObjective(q)) {
                revealAnswer(correctFlags[index], q);
            } else {
                showReference(q);
                selfEvalBox.setVisibility(View.GONE);
                tvResult.setText(correctFlags[index] ? "✓ 已标记掌握" : "✗ 已标记未掌握（已进入错题本）");
                tvResult.setTextColor(correctFlags[index] ? UI.CORRECT : UI.WRONG);
                tvResult.setBackground(UI.rounded(correctFlags[index] ? UI.CORRECT_BG : UI.WRONG_BG, 12, this));
            }
        } else if (!isObjective(q)) {
            // 未作答主观题显示查看按钮
            btnReveal.setVisibility(View.VISIBLE);
        }
        scrollView.scrollTo(0, 0);
    }

    private void renderOptions(int n, Question q) {
        optionsBox.setVisibility(View.VISIBLE);
        for (int i = 0; i < 5; i++) {
            if (i < n) {
                optRows[i].setVisibility(View.VISIBLE);
                optBadges[i].setText(LABELS[i]);
                optTexts[i].setText(q.options[i]);
                styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
            } else {
                optRows[i].setVisibility(View.GONE);
            }
        }
        btnSubmit.setVisibility(answered ? View.GONE : View.VISIBLE);
        // 回显已选状态
        if (!answered) {
            if (Question.SINGLE.equals(q.type) && singleSelected >= 0) {
                styleOption(singleSelected, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
            } else if (Question.MULTI.equals(q.type)) {
                for (int i = 0; i < n; i++) if (multiSelected[i])
                    styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
            }
        }
    }

    private void renderJudge() {
        optionsBox.setVisibility(View.VISIBLE);
        optRows[0].setVisibility(View.VISIBLE);
        optBadges[0].setText("√");
        optTexts[0].setText("正确");
        styleOption(0, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
        optRows[1].setVisibility(View.VISIBLE);
        optBadges[1].setText("×");
        optTexts[1].setText("错误");
        styleOption(1, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
        for (int i = 2; i < 5; i++) optRows[i].setVisibility(View.GONE);
        btnSubmit.setVisibility(answered ? View.GONE : View.VISIBLE);
        if (!answered && !judgeSelected.isEmpty()) {
            int idx = judgeSelected.equals("√") ? 0 : 1;
            styleOption(idx, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
        }
    }

    private void onOptionClick(int idx) {
        if (answered) return;
        Question q = questions.get(index);
        if (Question.SINGLE.equals(q.type)) {
            singleSelected = idx;
            for (int i = 0; i < q.options.length; i++) {
                if (i == idx) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
            }
        } else if (Question.MULTI.equals(q.type)) {
            multiSelected[idx] = !multiSelected[idx];
            for (int i = 0; i < q.options.length; i++) {
                if (multiSelected[i]) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            judgeSelected = (idx == 0) ? "√" : "×";
            for (int i = 0; i < 2; i++) {
                if (i == idx) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_DARK);
            }
        }
    }

    private void styleOption(int i, int bg, int stroke, int badgeBg, int badgeFg, int textColor) {
        optRows[i].setBackground(UI.pressable(
                UI.stroked(bg, stroke, 1, 12, this),
                UI.stroked(UI.MINT, UI.ACCENT, 1, 12, this)));
        optBadges[i].setBackground(circle(badgeBg));
        optBadges[i].setTextColor(badgeFg);
        optTexts[i].setTextColor(textColor);
    }

    private GradientDrawable circle(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        return gd;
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
            for (int i = 0; i < 5; i++) if (multiSelected[i]) chosen++;
            if (chosen == 0) { toast("请至少选择一项"); return; }
            Set<Integer> sel = new HashSet<>();
            for (int i = 0; i < 5; i++) if (multiSelected[i]) sel.add(i);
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
        selSingle[index] = singleSelected;
        selMultiMask[index] = boolToMask(multiSelected);
        selJudge[index] = judgeSelected;
        Store.record(this, q.id, correct);
        if (correct) correctInSession++;
        revealAnswer(correct, q);
        tvProgress.setText((index + 1) + " / " + questions.size() + "  ·  答对 " + correctInSession);
    }

    /** 客观题判分后展示（含回看时还原用户所选） */
    private void revealAnswer(boolean correct, Question q) {
        btnSubmit.setVisibility(View.GONE);
        if (Question.SINGLE.equals(q.type)) {
            for (int i = 0; i < q.options.length; i++) {
                if (i == q.answer) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (!correct && i == singleSelected) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_FAINT, UI.TEXT_FAINT);
            }
        } else if (Question.MULTI.equals(q.type)) {
            Set<Integer> ans = new HashSet<>();
            for (int a : q.answers) ans.add(a);
            for (int i = 0; i < q.options.length; i++) {
                if (ans.contains(i)) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (multiSelected[i] && !correct) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_FAINT, UI.TEXT_FAINT);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            int ai = q.judgeAnswer.equals("√") ? 0 : 1;
            int ui = judgeSelected.equals("√") ? 0 : (judgeSelected.equals("×") ? 1 : -1);
            for (int i = 0; i < 2; i++) {
                if (i == ai) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (!correct && i == ui) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_FAINT, UI.TEXT_FAINT);
            }
        }
        tvResult.setVisibility(View.VISIBLE);
        if (correct) {
            tvResult.setText("✓ 回答正确");
            tvResult.setTextColor(UI.CORRECT);
            tvResult.setBackground(UI.rounded(UI.CORRECT_BG, 12, this));
        } else {
            tvResult.setText("✗ 回答错误 · 正确答案：" + answerText(q));
            tvResult.setTextColor(UI.WRONG);
            tvResult.setBackground(UI.rounded(UI.WRONG_BG, 12, this));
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
            for (int i = 0; i < q.blanks.length; i++)
                sb.append("  空").append(i + 1).append("：").append(q.blanks[i]).append("\n");
        } else {
            sb.append(q.reference);
        }
        if (q.analysis != null && !q.analysis.isEmpty()) {
            sb.append("\n\n【解析】").append(q.analysis);
        }
        tvAnalysis.setText(sb.toString());
        analysisCard.setVisibility(View.VISIBLE);
        tvResult.setVisibility(View.VISIBLE);
        tvResult.setText("对照参考答案，评估掌握情况");
        tvResult.setTextColor(UI.BLUE);
        tvResult.setBackground(UI.rounded(UI.BLUE_BG, 12, this));
        if (!answered) selfEvalBox.setVisibility(View.VISIBLE);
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
        tvResult.setBackground(UI.rounded(mastered ? UI.CORRECT_BG : UI.WRONG_BG, 12, this));
        tvProgress.setText((index + 1) + " / " + questions.size() + "  ·  答对 " + correctInSession);
    }

    private void saveCurrentSelection() {
        if (questions.isEmpty() || doneFlags == null || index < 0 || index >= questions.size()) return;
        if (answered) return;
        selSingle[index] = singleSelected;
        selMultiMask[index] = boolToMask(multiSelected);
        selJudge[index] = judgeSelected;
    }

    private void nextQuestion() {
        if (index < questions.size() - 1) { saveCurrentSelection(); index++; loadQuestion(); }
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
            t.setText(String.valueOf(p + 1));
            t.setTextSize(15);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            int bg, tc;
            if (p == index) { bg = UI.PRIMARY; tc = Color.WHITE; }
            else if (doneFlags[p]) { bg = correctFlags[p] ? UI.CORRECT_BG : UI.WRONG_BG; tc = correctFlags[p] ? UI.CORRECT : UI.WRONG; }
            else { bg = UI.MINT; tc = UI.PRIMARY; }
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(bg);
            t.setBackground(gd);
            t.setTextColor(tc);
            int px = UI.dp(QuizActivity.this, 46);
            t.setWidth(px);
            t.setHeight(px);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    saveCurrentSelection();
                    index = p; loadQuestion();
                    if (numberDialog != null) numberDialog.dismiss();
                }
            });
            return t;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        saveCurrentSelection();
        super.onSaveInstanceState(outState);
        int[] ids = new int[questions.size()];
        for (int i = 0; i < questions.size(); i++) ids[i] = questions.get(i).id;
        outState.putIntArray("question_ids", ids);
        outState.putInt("index", index);
        outState.putInt("correct_in_session", correctInSession);
        outState.putBooleanArray("done_flags", doneFlags);
        outState.putBooleanArray("correct_flags", correctFlags);
        outState.putIntArray("selected_single", selSingle);
        outState.putIntArray("selected_multi", selMultiMask);
        outState.putStringArray("selected_judge", selJudge);
    }

    @Override
    protected void onDestroy() {
        if (numberDialog != null) numberDialog.dismiss();
        super.onDestroy();
    }

    private boolean[] maskToBool(int mask) {
        boolean[] b = new boolean[5];
        for (int i = 0; i < 5; i++) b[i] = (mask & (1 << i)) != 0;
        return b;
    }
    private int boolToMask(boolean[] b) {
        int m = 0;
        if (b != null) for (int i = 0; i < 5; i++) if (b[i]) m |= (1 << i);
        return m;
    }

    private String star(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append("★");
        return s.toString();
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    private LinearLayout.LayoutParams lpMatch(int tm) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = UI.dp(this, tm);
        return p;
    }
    private LinearLayout.LayoutParams lpWeight(float w) { return lpWeight(w, 0); }
    private LinearLayout.LayoutParams lpWeight(float w, int leftMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, w);
        p.leftMargin = UI.dp(this, leftMargin);
        return p;
    }
}
