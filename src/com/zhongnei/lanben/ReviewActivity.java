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
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 背题模式：直接展示答案与解析，支持八种题型、题号跳转和收藏。 */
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
    private AlertDialog numberDialog;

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
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(UI.dp(this, 14), UI.dp(this, 12), UI.dp(this, 14), UI.dp(this, 28));
        scrollView.addView(page, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        page.addView(buildControls(), lpMatch(12));
        page.addView(buildMetaRow(), lpMatch(12));
        page.addView(buildStemCard(), lpMatch(8));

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
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UI.dp(this, 12), UI.dp(this, 13), UI.dp(this, 12), UI.dp(this, 13));
            optBadges[i] = UI.circleBadge(this, LABELS[i], UI.MINT, UI.PRIMARY, 30);
            row.addView(optBadges[i]);
            optTexts[i] = new TextView(this);
            optTexts[i].setTextSize(15);
            optTexts[i].setLineSpacing(UI.dp(this, 2), 1.05f);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.leftMargin = UI.dp(this, 12);
            row.addView(optTexts[i], tp);
            optRows[i] = row;
            optionsBox.addView(row, lpMatch(8));
        }

        answerCard = new LinearLayout(this);
        answerCard.setOrientation(LinearLayout.VERTICAL);
        answerCard.setBackground(UI.stroked(UI.CORRECT_BG, UI.CORRECT, 1, 14, this));
        answerCard.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 16));
        tvAnswerTitle = new TextView(this);
        tvAnswerTitle.setTextColor(UI.CORRECT);
        tvAnswerTitle.setTextSize(13);
        tvAnswerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        answerCard.addView(tvAnswerTitle);
        tvAnswer = new TextView(this);
        tvAnswer.setTextColor(UI.TEXT_DARK);
        tvAnswer.setTextSize(15);
        tvAnswer.setLineSpacing(UI.dp(this, 4), 1.12f);
        tvAnswer.setTextIsSelectable(true);
        tvAnswer.setPadding(0, UI.dp(this, 8), 0, 0);
        answerCard.addView(tvAnswer);
        page.addView(answerCard, lpMatch(12));

        analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setBackground(UI.stroked(UI.GOLD_BG, UI.GOLD, 1, 14, this));
        analysisCard.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 16));
        TextView analysisTitle = new TextView(this);
        analysisTitle.setText("详细解析");
        analysisTitle.setTextColor(UI.GOLD);
        analysisTitle.setTextSize(13);
        analysisTitle.setTypeface(Typeface.DEFAULT_BOLD);
        analysisCard.addView(analysisTitle);
        tvAnalysis = new TextView(this);
        tvAnalysis.setTextColor(Color.rgb(0x4A, 0x3C, 0x20));
        tvAnalysis.setTextSize(14);
        tvAnalysis.setLineSpacing(UI.dp(this, 4), 1.16f);
        tvAnalysis.setTextIsSelectable(true);
        tvAnalysis.setPadding(0, UI.dp(this, 8), 0, 0);
        analysisCard.addView(tvAnalysis);
        page.addView(analysisCard, lpMatch(10));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(2);
        TextView prev = UI.outlineButton(this, "← 上一题", UI.PRIMARY, 12, 15);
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
                else toast("已完成本组背题");
            }
        });
        nav.addView(next, lpWeight(1, 10));
        page.addView(nav, lpMatch(16));

        setContentView(scrollView);
        loadQuestion();
    }

    private LinearLayout buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UI.dp(this, 18), UI.dp(this, 18), UI.dp(this, 18), UI.dp(this, 18));
        header.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 18, this));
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
        title.setTextSize(21);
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
        back.setPadding(UI.dp(this, 10), UI.dp(this, 8), UI.dp(this, 2), UI.dp(this, 8));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        header.addView(back);
        return header;
    }

    private LinearLayout buildControls() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(card, 14);
        card.setPadding(UI.dp(this, 12), UI.dp(this, 10), UI.dp(this, 12), UI.dp(this, 12));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        tvProgress = new TextView(this);
        tvProgress.setTextColor(UI.PRIMARY);
        tvProgress.setTextSize(14);
        tvProgress.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tvProgress, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView numbers = UI.button(this, "选题号", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 8, 12);
        numbers.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNumberPicker(); }
        });
        row.addView(numbers);
        tvFav = new TextView(this);
        tvFav.setTextSize(24);
        tvFav.setTextColor(UI.GOLD);
        tvFav.setGravity(Gravity.CENTER);
        tvFav.setPadding(UI.dp(this, 10), 0, UI.dp(this, 2), 0);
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
        pp.topMargin = UI.dp(this, 10);
        card.addView(progressBar, pp);
        return card;
    }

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

    private LinearLayout buildStemCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        UI.styleCard(card, 16);
        card.setPadding(UI.dp(this, 16), UI.dp(this, 18), UI.dp(this, 16), UI.dp(this, 18));
        card.addView(UI.circleBadge(this, "Q", UI.PRIMARY, Color.WHITE, 34));
        tvStem = new TextView(this);
        tvStem.setTextColor(UI.TEXT_DARK);
        tvStem.setTextSize(16);
        tvStem.setLineSpacing(UI.dp(this, 4), 1.14f);
        tvStem.setTextIsSelectable(true);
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
            for (int i = 0; i < q.options.length; i++) {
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
        int badgeFg = correct ? Color.WHITE : UI.TEXT_FAINT;
        int textColor = correct ? UI.CORRECT : UI.TEXT_SUB;
        optRows[i].setBackground(UI.stroked(bg, stroke, 1, 12, this));
        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(badgeBg);
        optBadges[i].setBackground(badge);
        optBadges[i].setTextColor(badgeFg);
        optTexts[i].setTextColor(textColor);
    }

    private String objectiveAnswer(Question q) {
        StringBuilder out = new StringBuilder();
        if (Question.SINGLE.equals(q.type)) {
            return LABELS[q.answer] + ". " + q.options[q.answer];
        }
        for (int a : q.answers) {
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
        GridView grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(UI.dp(this, 8));
        grid.setHorizontalSpacing(UI.dp(this, 8));
        grid.setPadding(UI.dp(this, 12), UI.dp(this, 8), UI.dp(this, 12), UI.dp(this, 12));
        grid.setAdapter(new NumberAdapter());
        numberDialog = new AlertDialog.Builder(this)
                .setTitle("选择题号")
                .setView(grid)
                .setNegativeButton("关闭", null)
                .show();
    }

    private class NumberAdapter extends BaseAdapter {
        public int getCount() { return questions.size(); }
        public Object getItem(int p) { return questions.get(p); }
        public long getItemId(int p) { return p; }
        public View getView(final int p, View convertView, ViewGroup parent) {
            TextView t;
            if (convertView instanceof TextView) {
                t = (TextView) convertView;
            } else {
                t = new TextView(ReviewActivity.this);
                t.setTextSize(14);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setGravity(Gravity.CENTER);
                t.setLayoutParams(new AbsListView.LayoutParams(
                        AbsListView.LayoutParams.MATCH_PARENT, UI.dp(ReviewActivity.this, 42)));
                t.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        index = (Integer) v.getTag();
                        loadQuestion();
                        if (numberDialog != null) numberDialog.dismiss();
                    }
                });
            }
            t.setTag(p);
            t.setText(String.valueOf(p + 1));
            boolean current = p == index;
            t.setTextColor(current ? Color.WHITE : UI.PRIMARY);
            t.setBackground(UI.rounded(current ? UI.PRIMARY : UI.MINT, 9, ReviewActivity.this));
            return t;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("index", index);
    }

    @Override
    protected void onDestroy() {
        if (numberDialog != null) numberDialog.dismiss();
        super.onDestroy();
    }

    private String star(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.max(0, Math.min(n, 5)); i++) s.append("★");
        return s.toString();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    private LinearLayout.LayoutParams lpMatch(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = UI.dp(this, top);
        return p;
    }
    private LinearLayout.LayoutParams lpWeight(float weight, int leftMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        p.leftMargin = UI.dp(this, leftMargin);
        return p;
    }
}
