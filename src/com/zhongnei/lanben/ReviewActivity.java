package com.zhongnei.lanben;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 背题模式：直接展示答案与解析，支持八种题型、题号跳转和收藏。
 * 文本渲染要点：正文统一用 UI.body()（自动换行、不限行数、不拦截滚动手势），
 * 保证长题干与长参考答案完整展示。
 */
public class ReviewActivity extends Activity {
    private static final String[] LABELS = {"A", "B", "C", "D", "E"};

    private List<Question> questions = new ArrayList<>();
    private int index;
    private String mode, chapter, disease;

    private ScrollView scrollView;
    private ProgressBar progressBar;
    private TextView tvProgress, tvChapter, tvStem, tvFav, tvTypeBadge, tip;
    private TextView tvAnswerTitle, tvAnswer, tvAnalysis;
    private LinearLayout optionsBox, answerCard, analysisCard;
    private final LinearLayout[] optRows = new LinearLayout[5];
    private final TextView[] optBadges = new TextView[5];
    private final TextView[] optTexts = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra(MainActivity.EXTRA_MODE);
        chapter = getIntent().getStringExtra(MainActivity.EXTRA_CHAPTER);
        disease = getIntent().getStringExtra(MainActivity.EXTRA_DISEASE);
        buildQuestionList();
        if (questions.isEmpty()) {
            toast("该范围暂无题目");
            finish();
            return;
        }
        if (savedInstanceState != null) index = savedInstanceState.getInt("index", 0);
        index = Math.max(0, Math.min(index, questions.size() - 1));

        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(UI.BG);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 28));
        scrollView.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        page.addView(buildControls(), UI.match(this, 12));
        page.addView(buildMetaRow(), UI.match(this, 14));
        page.addView(buildStemCard(), UI.match(this, 8));

        tip = new TextView(this);
        tip.setTextColor(UI.TEXT_FAINT);
        tip.setTextSize(12);
        tip.setPadding(UI.dp(this, 4), UI.dp(this, 12), UI.dp(this, 4), UI.dp(this, 6));
        page.addView(tip);

        optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(optionsBox);
        for (int i = 0; i < 5; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            row.setPadding(UI.dp(this, 12), UI.dp(this, 13), UI.dp(this, 14), UI.dp(this, 13));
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

        // 答案卡片
        answerCard = new LinearLayout(this);
        answerCard.setOrientation(LinearLayout.VERTICAL);
        answerCard.setBackground(UI.stroked(UI.CORRECT_BG, UI.CORRECT, 1, 16, this));
        answerCard.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 16));
        tvAnswerTitle = new TextView(this);
        tvAnswerTitle.setTextColor(UI.CORRECT);
        tvAnswerTitle.setTextSize(13);
        tvAnswerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        answerCard.addView(tvAnswerTitle);
        tvAnswer = UI.body(this, 15, UI.TEXT_DARK);
        tvAnswer.setPadding(0, UI.dp(this, 8), 0, 0);
        answerCard.addView(tvAnswer);
        page.addView(answerCard, UI.match(this, 14));

        // 解析卡片
        analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setBackground(UI.stroked(UI.GOLD_BG, UI.GOLD, 1, 16, this));
        analysisCard.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 16));
        TextView analysisTitle = new TextView(this);
        analysisTitle.setText("详细解析");
        analysisTitle.setTextColor(UI.GOLD);
        analysisTitle.setTextSize(13);
        analysisTitle.setTypeface(Typeface.DEFAULT_BOLD);
        analysisCard.addView(analysisTitle);
        tvAnalysis = UI.body(this, 14.5f, Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        analysisCard.addView(tvAnalysis);
        page.addView(analysisCard, UI.match(this, 12));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.BG);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buildBottomBar());

        setContentView(root);
        loadQuestion();
    }

    /** 底部固定操作栏：上一题/下一题位置恒定，不随题目长度变化 */
    private LinearLayout buildBottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(UI.CARD);
        bar.setElevation(UI.dp(this, 10));
        bar.setPadding(UI.dp(this, 14), UI.dp(this, 10), UI.dp(this, 14), UI.dp(this, 12));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        TextView prev = UI.outlineButton(this, "← 上一题", UI.PRIMARY, 14, 15);
        prev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index > 0) { index--; loadQuestion(); }
                else toast("已经是第一题");
            }
        });
        nav.addView(prev, UI.weight(this, 1, 0));
        TextView next = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, Color.WHITE, 14, 15);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index < questions.size() - 1) { index++; loadQuestion(); }
                else toast("已完成本组背题");
            }
        });
        nav.addView(next, UI.weight(this, 1, 10));
        bar.addView(nav);
        return bar;
    }

    private LinearLayout buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UI.dp(this, 18), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        header.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 20, this));
        header.setElevation(UI.dp(this, 3));
        header.addView(UI.circleBadge(this, "背", 0x33FFFFFF, Color.WHITE, 46));
        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        tp.leftMargin = UI.dp(this, 14);
        TextView title = new TextView(this);
        title.setText("背题模式");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(title);
        TextView sub = new TextView(this);
        sub.setText(modeTitle() + " · 答案与解析同步展示");
        sub.setTextColor(Color.rgb(0xD5, 0xEC, 0xDE));
        sub.setTextSize(12);
        sub.setPadding(0, UI.dp(this, 4), 0, 0);
        text.addView(sub);
        header.addView(text, tp);
        TextView back = new TextView(this);
        back.setText("退出");
        back.setTextColor(Color.WHITE);
        back.setTextSize(13);
        back.setGravity(Gravity.CENTER);
        back.setPadding(UI.dp(this, 12), UI.dp(this, 8), UI.dp(this, 4), UI.dp(this, 8));
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        header.addView(back);
        return header;
    }

    private LinearLayout buildControls() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(card, 16);
        card.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 12), UI.dp(this, 14));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(14.5f);
        tvProgress.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView numbers = UI.button(this, "选题号", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 9, 12.5f);
        numbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        row.addView(numbers);
        tvFav = new TextView(this);
        tvFav.setTextSize(23);
        tvFav.setTextColor(UI.GOLD);
        tvFav.setGravity(Gravity.CENTER);
        tvFav.setPadding(UI.dp(this, 12), 0, UI.dp(this, 2), 0);
        tvFav.setClickable(true);
        tvFav.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Question q = questions.get(index);
                Store.toggleFav(ReviewActivity.this, q.id);
                boolean fav = Store.isFav(ReviewActivity.this, q.id);
                tvFav.setText(fav ? "★" : "☆");
                toast(fav ? "已加入收藏" : "已取消收藏");
            }
        });
        row.addView(tvFav);
        card.addView(row);
        progressBar = UI.horizontalProgress(this);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UI.dp(this, 6));
        pp.topMargin = UI.dp(this, 12);
        card.addView(progressBar, pp);
        return card;
    }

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

    private LinearLayout buildStemCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.TOP);
        UI.styleCard(card, 18);
        card.setPadding(UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        card.addView(UI.circleBadge(this, "Q", UI.PRIMARY, Color.WHITE, 32));
        tvStem = UI.body(this, 16.5f, UI.TEXT_DARK);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        sp.leftMargin = UI.dp(this, 13);
        card.addView(tvStem, sp);
        return card;
    }

    private void buildQuestionList() {
        if (MainActivity.MODE_DISEASE.equals(mode)) {
            questions = new ArrayList<>(QuestionBank.getByDisease(disease));
        } else if (MainActivity.MODE_CHAPTER.equals(mode)) {
            questions = new ArrayList<>(QuestionBank.getByChapter(chapter));
        } else if (MainActivity.MODE_WRONG.equals(mode)) {
            Set<String> ids = Store.getWrongSet(this);
            for (Question q : QuestionBank.getAll()) {
                if (ids.contains(String.valueOf(q.id))) questions.add(q);
            }
        } else if (MainActivity.MODE_FAV.equals(mode)) {
            Set<String> ids = Store.getFavSet(this);
            for (Question q : QuestionBank.getAll()) {
                if (ids.contains(String.valueOf(q.id))) questions.add(q);
            }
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
        Question q = questions.get(index);
        tvProgress.setText("第 " + (index + 1) + " / " + questions.size() + " 题");
        progressBar.setProgress((index + 1) * 100 / questions.size());
        tvTypeBadge.setText(q.typeName());
        tvChapter.setText(q.chapter + " / " + q.disease + " · " + star(q.difficulty));
        tvStem.setText(q.stem);
        tvFav.setText(Store.isFav(this, q.id) ? "★" : "☆");
        for (int i = 0; i < 5; i++) optRows[i].setVisibility(View.GONE);

        if (Question.SINGLE.equals(q.type) || Question.MULTI.equals(q.type)) {
            optionsBox.setVisibility(View.VISIBLE);
            tip.setText("绿色标记为正确答案，可结合解析理解记忆");
            boolean single = Question.SINGLE.equals(q.type);
            for (int i = 0; i < q.options.length && i < 5; i++) {
                boolean correct = single ? i == q.answer : contains(q.answers, i);
                renderOption(i, LABELS[i], q.options[i], correct);
            }
            tvAnswerTitle.setText("正确答案");
            tvAnswer.setText(objectiveAnswer(q));
            answerCard.setVisibility(View.VISIBLE);
        } else if (Question.JUDGE.equals(q.type)) {
            optionsBox.setVisibility(View.VISIBLE);
            tip.setText("绿色标记为正确答案");
            int answer = "√".equals(q.judgeAnswer) ? 0 : 1;
            renderOption(0, "√", "正确", answer == 0);
            renderOption(1, "×", "错误", answer == 1);
            tvAnswerTitle.setText("正确答案");
            tvAnswer.setText(q.judgeAnswer + "（" + (answer == 0 ? "正确" : "错误") + "）");
            answerCard.setVisibility(View.VISIBLE);
        } else {
            optionsBox.setVisibility(View.GONE);
            tip.setText("先尝试回忆，再对照下面的参考答案");
            tvAnswerTitle.setText(Question.BLANK.equals(q.type) ? "填空答案" : "参考答案");
            if (Question.BLANK.equals(q.type)) {
                StringBuilder ref = new StringBuilder();
                for (int i = 0; i < q.blanks.length; i++) {
                    if (i > 0) ref.append("\n");
                    ref.append("空 ").append(i + 1).append("：").append(q.blanks[i]);
                }
                tvAnswer.setText(ref.toString());
            } else {
                tvAnswer.setText(q.reference.isEmpty() ? "本题未提供参考答案。" : q.reference);
            }
            answerCard.setVisibility(View.VISIBLE);
        }
        tvAnalysis.setText(q.analysis.isEmpty() ? "本题未提供额外解析，请重点理解上述答案。" : q.analysis);
        analysisCard.setVisibility(View.VISIBLE);
        scrollView.scrollTo(0, 0);
    }

    private void renderOption(int i, String label, String text, boolean correct) {
        optRows[i].setVisibility(View.VISIBLE);
        optBadges[i].setText(label);
        optTexts[i].setText(text);
        int bg = correct ? UI.CORRECT_BG : UI.CARD;
        int stroke = correct ? UI.CORRECT : UI.DIVIDER;
        int badgeBg = correct ? UI.CORRECT : UI.MINT;
        int badgeFg = correct ? Color.WHITE : UI.TEXT_SUB;
        int textColor = correct ? UI.CORRECT : UI.TEXT_BODY;
        optRows[i].setBackground(UI.stroked(bg, stroke, 1, 14, this));
        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(badgeBg);
        optBadges[i].setBackground(badge);
        optBadges[i].setTextColor(badgeFg);
        optTexts[i].setTextColor(textColor);
    }

    private String objectiveAnswer(Question q) {
        if (Question.SINGLE.equals(q.type)) {
            return LABELS[q.answer] + ". " + q.options[q.answer];
        }
        StringBuilder out = new StringBuilder();
        for (int a : q.answers) {
            if (a < 0 || a >= q.options.length) continue;
            if (out.length() > 0) out.append("\n");
            out.append(LABELS[a]).append(". ").append(q.options[a]);
        }
        return out.toString();
    }

    private boolean contains(int[] values, int target) {
        for (int value : values) if (value == target) return true;
        return false;
    }

    private void openNumberPicker() {
        Sheet.numbers(this, "选择题号", "共 " + questions.size() + " 题 · 点击直接跳转",
                questions.size(), index, null, null, new Sheet.OnPick() {
                    public void onPick(int which) {
                        index = which;
                        loadQuestion();
                    }
                });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("index", index);
    }

    private String star(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.max(0, Math.min(n, 5)); i++) s.append("★");
        return s.toString();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
