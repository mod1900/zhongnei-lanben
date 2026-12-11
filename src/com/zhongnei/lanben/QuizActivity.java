package com.zhongnei.lanben;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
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
 *
 * 文本渲染要点：正文统一用 UI.body()（自动换行、不限行数、不拦截滚动手势），
 * 保证长题干、长选项与长解析完整展示。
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
    private TextView tvSlotHint;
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
        scrollView.setClipToPadding(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 18));
        scrollView.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildTopBar());
        page.addView(buildMetaRow(), UI.match(this, 14));
        page.addView(buildStemCard(), UI.match(this, 8));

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
            row.setGravity(Gravity.TOP);
            row.setPadding(UI.dp(this, 12), UI.dp(this, 13), UI.dp(this, 14), UI.dp(this, 13));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onOptionClick(idx); }
            });
            optBadges[i] = UI.circleBadge(this, LABELS[i], UI.MINT, UI.PRIMARY, 30);
            row.addView(optBadges[i]);
            optTexts[i] = UI.body(this, 15, UI.TEXT_BODY);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.leftMargin = UI.dp(this, 12);
            row.addView(optTexts[i], tp);
            optRows[i] = row;
            optionsBox.addView(row, UI.match(this, 8));
        }

        // 结果横幅
        tvResult = new TextView(this);
        tvResult.setTextSize(14.5f);
        tvResult.setTypeface(Typeface.DEFAULT_BOLD);
        tvResult.setGravity(Gravity.CENTER);
        tvResult.setLineSpacing(UI.dp(this, 3), 1.1f);
        tvResult.setPadding(UI.dp(this, 14), UI.dp(this, 13), UI.dp(this, 14), UI.dp(this, 13));
        tvResult.setVisibility(View.GONE);
        page.addView(tvResult, UI.match(this, 14));

        // 解析卡片
        analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setBackground(UI.stroked(UI.GOLD_BG, UI.GOLD, 1, 16, this));
        analysisCard.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 16));
        analysisCard.setVisibility(View.GONE);
        TextView anaTitle = new TextView(this);
        anaTitle.setText("详细解析 / 参考答案");
        anaTitle.setTextColor(UI.GOLD);
        anaTitle.setTextSize(13);
        anaTitle.setTypeface(Typeface.DEFAULT_BOLD);
        analysisCard.addView(anaTitle);
        tvAnalysis = UI.body(this, 14.5f, Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        analysisCard.addView(tvAnalysis);
        page.addView(analysisCard, UI.match(this, 12));

        // 主观题自评 / 提交 / 查看参考答案 / 上下题 全部放入底部固定操作栏
        setContentView(buildRoot());
        loadQuestion();
    }

    /** 根布局：上方滚动内容区 + 下方固定操作栏（按键位置恒定，不随题目长度变化） */
    private LinearLayout buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.BG);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buildBottomBar());
        return root;
    }

    /** 底部固定操作栏：操作槽（固定高度）+ 上一题/下一题 */
    private LinearLayout buildBottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(UI.CARD);
        bar.setElevation(UI.dp(this, 10));
        bar.setPadding(UI.dp(this, 14), UI.dp(this, 10), UI.dp(this, 14), UI.dp(this, 12));

        // 操作槽：固定高度，按键显隐时下方导航键位置也不会跳动
        FrameLayout slot = new FrameLayout(this);
        bar.addView(slot, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UI.dp(this, 50)));
        FrameLayout.LayoutParams full = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);

        btnSubmit = UI.button(this, "提交答案", UI.ACCENT, UI.ACCENT_DEEP, Color.WHITE, 14, 16);
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onSubmit(); }
        });
        slot.addView(btnSubmit, full);

        btnReveal = UI.button(this, "查看参考答案", UI.BLUE, Color.rgb(0x20, 0x58, 0x92), Color.WHITE, 14, 16);
        btnReveal.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { revealSubjective(); }
        });
        btnReveal.setVisibility(View.GONE);
        slot.addView(btnReveal, full);

        selfEvalBox = new LinearLayout(this);
        selfEvalBox.setOrientation(LinearLayout.HORIZONTAL);
        selfEvalBox.setWeightSum(2);
        btnMastered = UI.button(this, "✓ 已掌握", UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, 14, 15);
        btnMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(true); }
        });
        selfEvalBox.addView(btnMastered, UI.weight(this, 1, 0));
        btnNotMastered = UI.button(this, "✗ 未掌握", UI.WRONG_BG, UI.WRONG, UI.WRONG, 14, 15);
        btnNotMastered.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selfEval(false); }
        });
        selfEvalBox.addView(btnNotMastered, UI.weight(this, 1, 10));
        selfEvalBox.setVisibility(View.GONE);
        slot.addView(selfEvalBox, full);

        tvSlotHint = new TextView(this);
        tvSlotHint.setTextColor(UI.TEXT_FAINT);
        tvSlotHint.setTextSize(13);
        tvSlotHint.setGravity(Gravity.CENTER);
        tvSlotHint.setVisibility(View.GONE);
        slot.addView(tvSlotHint, full);

        // 上一题 / 下一题（固定在操作栏第二行）
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        btnPrev = UI.button(this, "← 上一题", UI.CARD, UI.MINT, UI.PRIMARY, 14, 15);
        btnPrev.setBackground(UI.pressable(
                UI.stroked(Color.WHITE, UI.DIVIDER, 1, 14, this),
                UI.stroked(UI.MINT, UI.ACCENT, 1, 14, this)));
        btnPrev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index > 0) { saveCurrentSelection(); index--; loadQuestion(); }
                else toast("已经是第一题");
            }
        });
        nav.addView(btnPrev, UI.weight(this, 1, 0));
        btnNext = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, Color.WHITE, 14, 15);
        btnNext.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { nextQuestion(); }
        });
        nav.addView(btnNext, UI.weight(this, 1, 10));
        bar.addView(nav, UI.match(this, 10));
        return bar;
    }

    /** 统一控制操作槽：同一时刻只显示一个操作按键，全部隐藏时显示提示文字 */
    private void showSlotAction(View action, String hint) {
        btnSubmit.setVisibility(action == btnSubmit ? View.VISIBLE : View.GONE);
        btnReveal.setVisibility(action == btnReveal ? View.VISIBLE : View.GONE);
        selfEvalBox.setVisibility(action == selfEvalBox ? View.VISIBLE : View.GONE);
        if (action == null && hint != null) {
            tvSlotHint.setText(hint);
            tvSlotHint.setVisibility(View.VISIBLE);
        } else {
            tvSlotHint.setVisibility(View.GONE);
        }
    }

    /** 顶部栏：返回 + 进度 + 选题号 + 收藏 */
    private LinearLayout buildTopBar() {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(top, 16);
        top.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 14));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(26);
        back.setTextColor(UI.PRIMARY);
        back.setPadding(UI.dp(this, 2), 0, UI.dp(this, 10), 0);
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        row.addView(back);
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(14.5f);
        tvProgress.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        btnNumbers = UI.button(this, "选题号", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 9, 12.5f);
        btnNumbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        row.addView(btnNumbers);
        btnFav = new TextView(this);
        btnFav.setText("☆");
        btnFav.setTextSize(23);
        btnFav.setTextColor(UI.GOLD);
        btnFav.setGravity(Gravity.CENTER);
        btnFav.setPadding(UI.dp(this, 12), 0, UI.dp(this, 2), 0);
        btnFav.setClickable(true);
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
        tvTypeBadge = UI.badge(this, "", UI.BLUE_BG, UI.BLUE, 11.5f);
        meta.addView(tvTypeBadge);
        tvChapter = new TextView(this);
        tvChapter.setTextColor(UI.TEXT_SUB);
        tvChapter.setTextSize(12.5f);
        tvChapter.setPadding(UI.dp(this, 10), 0, 0, 0);
        meta.addView(tvChapter, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return meta;
    }

    /** 题干卡片 */
    private LinearLayout buildStemCard() {
        LinearLayout stemCard = new LinearLayout(this);
        stemCard.setOrientation(LinearLayout.HORIZONTAL);
        stemCard.setGravity(Gravity.TOP);
        UI.styleCard(stemCard, 18);
        stemCard.setPadding(UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        stemCard.addView(UI.circleBadge(this, "Q", UI.PRIMARY, Color.WHITE, 32));
        tvStem = UI.body(this, 16.5f, UI.TEXT_DARK);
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
        showSlotAction(null, null);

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
            if (!answered) showSlotAction(btnReveal, null);
        }

        if (answered) {
            if (isObjective(q)) {
                revealAnswer(correctFlags[index], q);
            } else {
                showReference(q);
                tvResult.setText(correctFlags[index] ? "✓ 已标记掌握" : "✗ 已标记未掌握（已进入错题本）");
                tvResult.setTextColor(correctFlags[index] ? UI.CORRECT : UI.WRONG);
                tvResult.setBackground(UI.rounded(correctFlags[index] ? UI.CORRECT_BG : UI.WRONG_BG, 14, this));
            }
        }
        scrollView.scrollTo(0, 0);
    }

    private void renderOptions(int n, Question q) {
        optionsBox.setVisibility(View.VISIBLE);
        int count = Math.min(n, 5);
        for (int i = 0; i < 5; i++) {
            if (i < count) {
                optRows[i].setVisibility(View.VISIBLE);
                optBadges[i].setText(LABELS[i]);
                optTexts[i].setText(q.options[i]);
                styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
            } else {
                optRows[i].setVisibility(View.GONE);
            }
        }
        showSlotAction(answered ? null : btnSubmit, null);
        // 回显已选状态
        if (!answered) {
            if (Question.SINGLE.equals(q.type) && singleSelected >= 0 && singleSelected < count) {
                styleOption(singleSelected, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
            } else if (Question.MULTI.equals(q.type)) {
                for (int i = 0; i < count; i++) if (multiSelected[i])
                    styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
            }
        }
    }

    private void renderJudge() {
        optionsBox.setVisibility(View.VISIBLE);
        optRows[0].setVisibility(View.VISIBLE);
        optBadges[0].setText("√");
        optTexts[0].setText("正确");
        styleOption(0, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
        optRows[1].setVisibility(View.VISIBLE);
        optBadges[1].setText("×");
        optTexts[1].setText("错误");
        styleOption(1, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
        for (int i = 2; i < 5; i++) optRows[i].setVisibility(View.GONE);
        showSlotAction(answered ? null : btnSubmit, null);
        if (!answered && !judgeSelected.isEmpty()) {
            int idx = judgeSelected.equals("√") ? 0 : 1;
            styleOption(idx, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
        }
    }

    private void onOptionClick(int idx) {
        if (answered) return;
        Question q = questions.get(index);
        int count = Math.min(q.options.length, 5);
        if (Question.SINGLE.equals(q.type)) {
            if (idx >= count) return;
            singleSelected = idx;
            for (int i = 0; i < count; i++) {
                if (i == idx) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
            }
        } else if (Question.MULTI.equals(q.type)) {
            if (idx >= count) return;
            multiSelected[idx] = !multiSelected[idx];
            for (int i = 0; i < count; i++) {
                if (multiSelected[i]) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            judgeSelected = (idx == 0) ? "√" : "×";
            for (int i = 0; i < 2; i++) {
                if (i == idx) styleOption(i, UI.MINT, UI.ACCENT, UI.ACCENT, Color.WHITE, UI.PRIMARY);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
            }
        }
    }

    private void styleOption(int i, int bg, int stroke, int badgeBg, int badgeFg, int textColor) {
        optRows[i].setBackground(UI.pressable(
                UI.stroked(bg, stroke, 1, 14, this),
                UI.stroked(UI.MINT, UI.ACCENT, 1, 14, this)));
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
        showSlotAction(null, correct ? "✓ 已作答 · 上滑查看解析" : "✗ 已作答 · 上滑查看解析");
        int count = Math.min(q.options.length, 5);
        if (Question.SINGLE.equals(q.type)) {
            for (int i = 0; i < count; i++) {
                if (i == q.answer) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (!correct && i == singleSelected) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
            }
        } else if (Question.MULTI.equals(q.type)) {
            Set<Integer> ans = new HashSet<>();
            for (int a : q.answers) ans.add(a);
            for (int i = 0; i < count; i++) {
                if (ans.contains(i)) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (multiSelected[i] && !correct) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
            }
        } else if (Question.JUDGE.equals(q.type)) {
            int ai = q.judgeAnswer.equals("√") ? 0 : 1;
            int ui = judgeSelected.equals("√") ? 0 : (judgeSelected.equals("×") ? 1 : -1);
            for (int i = 0; i < 2; i++) {
                if (i == ai) styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, Color.WHITE, UI.CORRECT);
                else if (!correct && i == ui) styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, Color.WHITE, UI.WRONG);
                else styleOption(i, UI.CARD, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
            }
        }
        tvResult.setVisibility(View.VISIBLE);
        if (correct) {
            tvResult.setText("✓ 回答正确");
            tvResult.setTextColor(UI.CORRECT);
            tvResult.setBackground(UI.rounded(UI.CORRECT_BG, 14, this));
        } else {
            tvResult.setText("✗ 回答错误 · 正确答案：" + answerText(q));
            tvResult.setTextColor(UI.WRONG);
            tvResult.setBackground(UI.rounded(UI.WRONG_BG, 14, this));
        }
        tvAnalysis.setText(q.analysis.isEmpty() ? "（本题无解析）" : q.analysis);
        analysisCard.setVisibility(View.VISIBLE);
    }

    private String answerText(Question q) {
        if (Question.SINGLE.equals(q.type)) return LABELS[q.answer];
        if (Question.MULTI.equals(q.type)) {
            StringBuilder s = new StringBuilder();
            for (int a : q.answers) if (a >= 0 && a < LABELS.length) s.append(LABELS[a]);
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
        StringBuilder sb = new StringBuilder();
        if (Question.BLANK.equals(q.type)) {
            sb.append("参考答案：\n");
            for (int i = 0; i < q.blanks.length; i++)
                sb.append("  空").append(i + 1).append("：").append(q.blanks[i]).append("\n");
        } else {
            sb.append(q.reference);
        }
        if (q.analysis != null && !q.analysis.isEmpty()) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("【解析】").append(q.analysis);
        }
        tvAnalysis.setText(sb.toString());
        analysisCard.setVisibility(View.VISIBLE);
        tvResult.setVisibility(View.VISIBLE);
        tvResult.setText("对照参考答案，评估掌握情况");
        tvResult.setTextColor(UI.BLUE);
        tvResult.setBackground(UI.rounded(UI.BLUE_BG, 14, this));
        showSlotAction(answered ? null : selfEvalBox, answered ? "已自评 · 上滑查看参考答案" : null);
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
        showSlotAction(null, mastered ? "✓ 已标记掌握" : "✗ 已标记未掌握");
        tvResult.setText(mastered ? "✓ 已标记掌握" : "✗ 已标记未掌握（将进入错题本）");
        tvResult.setTextColor(mastered ? UI.CORRECT : UI.WRONG);
        tvResult.setBackground(UI.rounded(mastered ? UI.CORRECT_BG : UI.WRONG_BG, 14, this));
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
        Sheet.numbers(this, "选择题号", "共 " + questions.size() + " 题 · 点击直接跳转",
                questions.size(), index, doneFlags, correctFlags, new Sheet.OnPick() {
                    public void onPick(int which) {
                        saveCurrentSelection();
                        index = which;
                        loadQuestion();
                    }
                });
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
        for (int i = 0; i < Math.max(0, Math.min(n, 5)); i++) s.append("★");
        return s.toString();
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
