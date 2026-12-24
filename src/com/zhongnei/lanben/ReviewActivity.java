package com.zhongnei.lanben;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.zhongnei.lanben.Sheet;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class ReviewActivity extends Activity {
    private static final String[] LABELS = {"A", "B", "C", "D", "E"};
    private static final String[] STAR = {"", "★", "★★", "★★★", "★★★★", "★★★★★"};
    private LinearLayout analysisCard;
    private Question analysisQuestion;
    private LinearLayout answerCard;
    private String chapter;
    private String disease;
    private int index;
    private String mode;
    private LinearLayout optionsBox;
    private ProgressBar progressBar;
    private String questionType;
    private ScrollView scrollView;
    private Switch swDetail;
    private TextView tip;
    private TextView tvAnalysis;
    private TextView tvAnalysisTitle;
    private TextView tvAnswer;
    private TextView tvAnswerTitle;
    private TextView tvChapter;
    private TextView tvFav;
    private TextView tvSlash;
    private TextView tvProgress;
    private TextView tvStem;
    private TextView tvTypeBadge;
    private List<Question> questions = new ArrayList();
    private String analysisBrief = "";
    private final RowLayout[] optRows = new RowLayout[5];
    private final TextView[] optBadges = new TextView[5];
    private final TextView[] optTexts = new TextView[5];
    private final Drawable[][] rowBgCache = (Drawable[][]) Array.newInstance((Class<?>) Drawable.class, 5, 2);
    private final GradientDrawable[][] badgeCache = (GradientDrawable[][]) Array.newInstance((Class<?>) GradientDrawable.class, 5, 2);

    static int access$108(ReviewActivity reviewActivity) {
        int i = reviewActivity.index;
        reviewActivity.index = i + 1;
        return i;
    }

    static int access$110(ReviewActivity reviewActivity) {
        int i = reviewActivity.index;
        reviewActivity.index = i - 1;
        return i;
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mode = getIntent().getStringExtra(MainActivity.EXTRA_MODE);
        this.chapter = getIntent().getStringExtra("chapter");
        this.disease = getIntent().getStringExtra("disease");
        this.questionType = getIntent().getStringExtra(MainActivity.EXTRA_TYPE);
        buildQuestionList();
        restoreQuestionOrder(bundle);
        if (this.questions.isEmpty()) {
            toast("该范围暂无题目");
            finish();
            return;
        }
        if (bundle != null) {
            this.index = bundle.getInt("index", 0);
        } else {
            this.index = getIntent().getIntExtra(MainActivity.EXTRA_START, 0);
        }
        this.index = Math.max(0, Math.min(this.index, this.questions.size() - 1));
        ScrollView scrollView = new ScrollView(this);
        this.scrollView = scrollView;
        scrollView.setBackgroundColor(UI.BG);
        this.scrollView.setFillViewport(true);
        this.scrollView.setClipToPadding(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        float f = 12.0f;
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f), UI.dp(this, 28.0f));
        this.scrollView.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(buildHeader());
        linearLayout.addView(buildControls(), UI.match(this, 12));
        linearLayout.addView(buildMetaRow(), UI.match(this, 14));
        linearLayout.addView(buildStemCard(), UI.match(this, 8));
        TextView textView = new TextView(this);
        this.tip = textView;
        textView.setTextColor(UI.TEXT_FAINT);
        this.tip.setTextSize(12.0f);
        this.tip.setPadding(UI.dp(this, 4.0f), UI.dp(this, 12.0f), UI.dp(this, 4.0f), UI.dp(this, 6.0f));
        linearLayout.addView(this.tip);
        LinearLayout linearLayout2 = new LinearLayout(this);
        this.optionsBox = linearLayout2;
        linearLayout2.setOrientation(1);
        linearLayout.addView(this.optionsBox);
        int i = 0;
        while (i < 5) {
            RowLayout rowLayoutRow = UI.row(this);
            rowLayoutRow.setPadding(UI.dp(this, 13.0f), UI.dp(this, 15.0f), UI.dp(this, 12.0f), UI.dp(this, 15.0f));
            this.optBadges[i] = UI.circleBadge(this, LABELS[i], UI.SURFACE_MUTED, UI.PRIMARY, 28.0f);
            rowLayoutRow.addFixed(this.optBadges[i], 0, 0);
            this.optTexts[i] = UI.body(this, 15.0f, UI.TEXT_BODY);
            rowLayoutRow.addFlex(this.optTexts[i], 1.0f, 12, 0);
            this.optRows[i] = rowLayoutRow;
            this.optionsBox.addView(rowLayoutRow, UI.match(this, 8));
            i++;
            f = 12.0f;
        }
        LinearLayout linearLayout3 = new LinearLayout(this);
        this.answerCard = linearLayout3;
        linearLayout3.setOrientation(1);
        this.answerCard.setBackground(UI.stroked(UI.CORRECT_BG, UI.CORRECT, 1, 16.0f, this));
        this.answerCard.setPadding(UI.dp(this, 16.0f), UI.dp(this, 14.0f), UI.dp(this, 16.0f), UI.dp(this, 16.0f));
        TextView textView2 = new TextView(this);
        this.tvAnswerTitle = textView2;
        textView2.setTextColor(UI.CORRECT);
        this.tvAnswerTitle.setTextSize(13.0f);
        this.tvAnswerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        this.answerCard.addView(this.tvAnswerTitle);
        FitTextView fitTextViewBody = UI.body(this, 15.0f, UI.TEXT_DARK);
        this.tvAnswer = fitTextViewBody;
        fitTextViewBody.setPadding(0, UI.dp(this, 8.0f), 0, 0);
        this.answerCard.addView(this.tvAnswer);
        linearLayout.addView(this.answerCard, UI.match(this, 14));
        LinearLayout linearLayout4 = new LinearLayout(this);
        this.analysisCard = linearLayout4;
        linearLayout4.setOrientation(1);
        this.analysisCard.setBackground(UI.stroked(UI.GOLD_BG, UI.GOLD, 1, 16.0f, this));
        this.analysisCard.setPadding(UI.dp(this, 16.0f), UI.dp(this, 14.0f), UI.dp(this, 16.0f), UI.dp(this, 16.0f));
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        linearLayout5.setGravity(16);
        TextView textView3 = new TextView(this);
        this.tvAnalysisTitle = textView3;
        textView3.setText("精简解析");
        this.tvAnalysisTitle.setTextColor(UI.GOLD);
        this.tvAnalysisTitle.setTextSize(13.0f);
        this.tvAnalysisTitle.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout5.addView(this.tvAnalysisTitle, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r5 = new Switch(this);
        this.swDetail = r5;
        r5.setText("详细答案");
        this.swDetail.setTextSize(12.5f);
        this.swDetail.setTextColor(UI.TEXT_SUB);
        this.swDetail.setChecked(DetailedAnalysis.isEnabled(this));
        this.swDetail.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DetailedAnalysis.setEnabled(ReviewActivity.this, z);
                ReviewActivity.this.renderAnalysis();
            }
        });
        linearLayout5.addView(this.swDetail);
        this.analysisCard.addView(linearLayout5);
        FitTextView fitTextViewBody2 = UI.body(this, 14.5f, Color.rgb(74, 60, 32));
        this.tvAnalysis = fitTextViewBody2;
        fitTextViewBody2.setPadding(0, UI.dp(this, 8.0f), 0, 0);
        this.analysisCard.addView(this.tvAnalysis);
        linearLayout.addView(this.analysisCard, UI.match(this, 12));
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(1);
        linearLayout6.setBackgroundColor(UI.BG);
        linearLayout6.addView(this.scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout6.addView(buildBottomBar());
        setContentView(linearLayout6);
        loadQuestion();
    }

    private LinearLayout buildBottomBar() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-1);
        linearLayout.setElevation(UI.dp(this, 10.0f));
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 10.0f), UI.dp(this, 14.0f), UI.dp(this, 12.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setWeightSum(2.0f);
        TextView textViewOutlineButton = UI.outlineButton(this, "← 上一题", UI.PRIMARY, 14.0f, 15.0f);
        textViewOutlineButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (ReviewActivity.this.index > 0) {
                    ReviewActivity.access$110(ReviewActivity.this);
                    ReviewActivity.this.loadQuestion();
                } else {
                    ReviewActivity.this.toast("已经是第一题");
                }
            }
        });
        linearLayout2.addView(textViewOutlineButton, UI.weight(this, 1.0f, 0));
        TextView textViewButton = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, -1, 14.0f, 15.0f);
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (ReviewActivity.this.index < ReviewActivity.this.questions.size() - 1) {
                    ReviewActivity.access$108(ReviewActivity.this);
                    ReviewActivity.this.loadQuestion();
                } else {
                    ReviewActivity.this.toast("已完成本组背题");
                }
            }
        });
        linearLayout2.addView(textViewButton, UI.weight(this, 1.0f, 10));
        linearLayout.addView(linearLayout2);
        return linearLayout;
    }

    private LinearLayout buildHeader() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(UI.dp(this, 18.0f), UI.dp(this, 18.0f), UI.dp(this, 16.0f), UI.dp(this, 18.0f));
        linearLayout.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 20.0f, this));
        linearLayout.setElevation(UI.dp(this, 3.0f));
        linearLayout.addView(UI.softTile(this, "背", 872415231, -1, 46.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = UI.dp(this, 14.0f);
        FitTextView fitTextViewBody = UI.body(this, 20.0f, -1);
        fitTextViewBody.setText("背题模式");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 12.0f, Color.rgb(213, 236, 222));
        fitTextViewBody2.setText(modeTitle() + " · 答案与解析同步展示");
        fitTextViewBody2.setPadding(0, UI.dp(this, 4.0f), 0, 0);
        linearLayout2.addView(fitTextViewBody2);
        linearLayout.addView(linearLayout2, layoutParams);
        TextView textView = new TextView(this);
        textView.setText("退出");
        textView.setTextColor(-1);
        textView.setTextSize(13.0f);
        textView.setGravity(17);
        textView.setPadding(UI.dp(this, 12.0f), UI.dp(this, 8.0f), UI.dp(this, 4.0f), UI.dp(this, 8.0f));
        textView.setClickable(true);
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ReviewActivity.this.finish();
            }
        });
        linearLayout.addView(textView);
        return linearLayout;
    }

    private LinearLayout buildControls() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        UI.styleCard(linearLayout, 16.0f);
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        FitTextView fitTextViewBody = UI.body(this, 14.5f, UI.PRIMARY);
        this.tvProgress = fitTextViewBody;
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(this.tvProgress, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textViewButton = UI.button(this, "选题号", UI.MINT, UI.MINT_DEEP, UI.PRIMARY, 9.0f, 12.5f);
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ReviewActivity.this.openNumberPicker();
            }
        });
        linearLayout2.addView(textViewButton);
        TextView textView = new TextView(this);
        this.tvFav = textView;
        textView.setTextSize(23.0f);
        this.tvFav.setTextColor(UI.GOLD);
        this.tvFav.setGravity(17);
        this.tvFav.setPadding(UI.dp(this, 12.0f), 0, UI.dp(this, 2.0f), 0);
        this.tvFav.setClickable(true);
        this.tvFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Question question = (Question) ReviewActivity.this.questions.get(ReviewActivity.this.index);
                Store.toggleFav(ReviewActivity.this, question.id);
                boolean zIsFav = Store.isFav(ReviewActivity.this, question.id);
                ReviewActivity.this.tvFav.setText(zIsFav ? "★" : "☆");
                ReviewActivity.this.toast(zIsFav ? "已加入收藏" : "已取消收藏");
            }
        });
        linearLayout2.addView(this.tvFav);
        TextView textViewSlash = new TextView(this);
        this.tvSlash = textViewSlash;
        textViewSlash.setText("斩");
        textViewSlash.setTextSize(12.5f);
        textViewSlash.setTypeface(Typeface.DEFAULT_BOLD);
        textViewSlash.setGravity(17);
        textViewSlash.setPadding(UI.dp(this, 11.0f), UI.dp(this, 5.0f), UI.dp(this, 11.0f), UI.dp(this, 5.0f));
        textViewSlash.setMinHeight(UI.dp(this, 34.0f));
        textViewSlash.setMinWidth(UI.dp(this, 44.0f));
        textViewSlash.setClickable(true);
        textViewSlash.setFocusable(true);
        textViewSlash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Question question = (Question) ReviewActivity.this.questions.get(ReviewActivity.this.index);
                Store.toggleMastered(ReviewActivity.this, question.id);
                boolean zIsMastered = Store.isMastered(ReviewActivity.this, question.id);
                ReviewActivity.this.renderSlash(zIsMastered);
                ReviewActivity.this.toast(zIsMastered ? "已斩：标记为已掌握" : "已取消斩题标记");
            }
        });
        LinearLayout.LayoutParams slashLp = new LinearLayout.LayoutParams(-2, -2);
        slashLp.leftMargin = UI.dp(this, 4.0f);
        linearLayout2.addView(textViewSlash, slashLp);
        linearLayout.addView(linearLayout2);
        this.progressBar = UI.horizontalProgress(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, UI.dp(this, 6.0f));
        layoutParams.topMargin = UI.dp(this, 12.0f);
        linearLayout.addView(this.progressBar, layoutParams);
        return linearLayout;
    }

    private RowLayout buildMetaRow() {
        RowLayout rowLayoutRow = UI.row(this);
        TextView textViewBadge = UI.badge(this, "", UI.BLUE_BG, UI.BLUE, 11.5f);
        this.tvTypeBadge = textViewBadge;
        rowLayoutRow.addFixed(textViewBadge, 0, 0);
        FitTextView fitTextViewBody = UI.body(this, 12.5f, UI.TEXT_SUB);
        this.tvChapter = fitTextViewBody;
        rowLayoutRow.addFlex(fitTextViewBody, 1.0f, 10, 0);
        return rowLayoutRow;
    }

    private RowLayout buildStemCard() {
        RowLayout rowLayoutRow = UI.row(this);
        UI.styleCard(rowLayoutRow, 18.0f);
        rowLayoutRow.setPadding(UI.dp(this, 16.0f), UI.dp(this, 18.0f), UI.dp(this, 16.0f), UI.dp(this, 18.0f));
        rowLayoutRow.addFixed(UI.softTile(this, "Q", UI.tint(UI.ACCENT, 0.14f), UI.PRIMARY_SOFT, 32.0f), 0, 0);
        FitTextView fitTextViewBody = UI.body(this, 16.5f, UI.TEXT_DARK);
        this.tvStem = fitTextViewBody;
        rowLayoutRow.addFlex(fitTextViewBody, 1.0f, 13, 0);
        return rowLayoutRow;
    }

    /** 背题页顶栏「斩」按钮：未斩为浅绿胶囊，已斩为强调色实心。 */
    private void renderSlash(boolean mastered) {
        if (this.tvSlash == null) {
            return;
        }
        if (mastered) {
            this.tvSlash.setText("已斩");
            this.tvSlash.setTextColor(-1);
            this.tvSlash.setBackground(UI.rounded(UI.ACCENT, 99.0f, this));
        } else {
            this.tvSlash.setText("斩");
            this.tvSlash.setTextColor(UI.PRIMARY);
            this.tvSlash.setBackground(UI.pressable(UI.rounded(UI.MINT, 99.0f, this),
                    UI.rounded(UI.MINT_DEEP, 99.0f, this)));
        }
    }

    private void buildQuestionList() {
        if (MainActivity.MODE_CUSTOM.equals(this.mode)) {
            int[] ids = getIntent().getIntArrayExtra(MainActivity.EXTRA_IDS);
            this.questions = new ArrayList(QuestionBank.collectOrdered(ids));
            if (getIntent().getBooleanExtra(MainActivity.EXTRA_SHUFFLE, false)) {
                Collections.shuffle(this.questions, new Random());
            }
            return;
        }
        if ("disease".equals(this.mode)) {
            this.questions = new ArrayList(QuestionBank.getByDisease(this.disease));
            return;
        }
        if ("chapter".equals(this.mode)) {
            this.questions = new ArrayList(QuestionBank.getByChapter(this.chapter));
            return;
        }
        if (MainActivity.MODE_TYPE.equals(this.mode)) {
            this.questions = new ArrayList(QuestionBank.getByType(this.questionType));
            return;
        }
        if (MainActivity.MODE_WRONG.equals(this.mode)) {
            this.questions = QuestionBank.collectByIds(Store.getWrongSet(this));
        } else if (MainActivity.MODE_FAV.equals(this.mode)) {
            this.questions = QuestionBank.collectByIds(Store.getFavSet(this));
        } else {
            this.questions = new ArrayList(QuestionBank.getAll());
        }
    }

    private String modeTitle() {
        if ("disease".equals(this.mode)) {
            return this.disease;
        }
        if ("chapter".equals(this.mode)) {
            return this.chapter;
        }
        if (MainActivity.MODE_TYPE.equals(this.mode)) {
            return Question.labelOf(Question.codeOf(this.questionType));
        }
        return MainActivity.MODE_WRONG.equals(this.mode) ? "错题本" : MainActivity.MODE_FAV.equals(this.mode) ? "我的收藏" : MainActivity.MODE_CUSTOM.equals(this.mode) ? "筛选刷题" : "全部题目";
    }

    private void restoreQuestionOrder(Bundle bundle) {
        int[] intArray;
        if (bundle == null || (intArray = bundle.getIntArray("question_ids")) == null || intArray.length == 0) {
            return;
        }
        ArrayList arrayList = new ArrayList(intArray.length);
        for (int i : intArray) {
            Question questionById = QuestionBank.byId(i);
            if (questionById == null) {
                return;
            }
            arrayList.add(questionById);
        }
        this.questions = arrayList;
    }

    public void loadQuestion() {
        Question question = this.questions.get(this.index);
        this.tvProgress.setText("第 " + (this.index + 1) + " / " + this.questions.size() + " 题");
        this.progressBar.setProgress(((this.index + 1) * 100) / this.questions.size());
        this.tvTypeBadge.setText(question.typeLabel);
        this.tvChapter.setText(question.chapter + " / " + question.disease + " · " + STAR[question.difficulty < 0 ? 0 : question.difficulty > 5 ? 5 : question.difficulty]);
        this.tvStem.setText(question.stem);
        this.tvFav.setText(Store.isFav(this, question.id) ? "★" : "☆");
        renderSlash(Store.isMastered(this, question.id));
        for (int i = 0; i < 5; i++) {
            this.optRows[i].setVisibility(8);
        }
        if (question.typeCode == 0 || question.typeCode == 1) {
            this.optionsBox.setVisibility(0);
            this.tip.setText("绿色标记为正确答案，可结合解析理解记忆");
            boolean z = question.typeCode == 0;
            int i2 = 0;
            while (i2 < question.options.length && i2 < 5) {
                renderOption(i2, LABELS[i2], question.options[i2], z ? i2 == question.answer : contains(question.answers, i2));
                i2++;
            }
            this.tvAnswerTitle.setText("正确答案");
            this.tvAnswer.setText(objectiveAnswer(question));
            this.answerCard.setVisibility(0);
        } else if (question.typeCode == 2) {
            this.optionsBox.setVisibility(0);
            this.tip.setText("绿色标记为正确答案");
            boolean z2 = !"√".equals(question.judgeAnswer);
            renderOption(0, "√", "正确", !z2);
            renderOption(1, "×", "错误", z2);
            this.tvAnswerTitle.setText("正确答案");
            this.tvAnswer.setText(question.judgeAnswer + "（" + (z2 ? "错误" : "正确") + "）");
            this.answerCard.setVisibility(0);
        } else {
            this.optionsBox.setVisibility(8);
            this.tip.setText("先尝试回忆，再对照下面的参考答案");
            this.tvAnswerTitle.setText(question.typeCode == 3 ? "填空答案" : "参考答案");
            if (question.typeCode == 3) {
                StringBuilder sb = new StringBuilder();
                int i3 = 0;
                while (i3 < question.blanks.length) {
                    if (i3 > 0) {
                        sb.append("\n");
                    }
                    int i4 = i3 + 1;
                    sb.append("空 ").append(i4).append("：").append(question.blanks[i3]);
                    i3 = i4;
                }
                this.tvAnswer.setText(sb.toString());
            } else {
                this.tvAnswer.setText(question.reference.isEmpty() ? "本题未提供参考答案。" : question.reference);
            }
            this.answerCard.setVisibility(0);
        }
        showAnalysis(question, question.analysis.isEmpty() ? "本题未提供额外解析，请重点理解上述答案。" : question.analysis);
        this.scrollView.scrollTo(0, 0);
    }

    private void showAnalysis(Question question, String str) {
        this.analysisQuestion = question;
        this.analysisBrief = str;
        renderAnalysis();
        this.analysisCard.setVisibility(0);
    }

    public void renderAnalysis() {
        String str;
        if (this.analysisQuestion == null) {
            return;
        }
        boolean zIsEnabled = DetailedAnalysis.isEnabled(this);
        this.tvAnalysisTitle.setText(zIsEnabled ? "详细解析" : "精简解析");
        if (!zIsEnabled) {
            this.tvAnalysis.setText(this.analysisBrief);
            return;
        }
        String str2 = DetailedAnalysis.get(this.analysisQuestion.id);
        if (str2 != null) {
            this.tvAnalysis.setText(str2);
            return;
        }
        TextView textView = this.tvAnalysis;
        if (DetailedAnalysis.isLoading()) {
            str = "正在加载详细解析…";
        } else {
            str = "详细解析暂不可用，已保留精简解析：\n\n" + this.analysisBrief;
        }
        textView.setText(str);
        if (DetailedAnalysis.hasFailed()) {
            return;
        }
        DetailedAnalysis.preload(this, new Runnable() {
            @Override
            public void run() {
                if (!ReviewActivity.this.isFinishing() && !ReviewActivity.this.isDestroyed()) {
                    ReviewActivity.this.renderAnalysis();
                }
            }
        });
    }

    private void renderOption(int i, String str, String str2, boolean z) {
        this.optRows[i].setVisibility(0);
        this.optBadges[i].setText(str);
        this.optTexts[i].setText(str2);
        Drawable[] drawableArr = this.rowBgCache[i];
        if (drawableArr[z ? 1 : 0] == null) {
            drawableArr[z ? 1 : 0] = UI.stroked(z ? UI.CORRECT_BG : -1, z ? UI.CORRECT : UI.DIVIDER, 1, 14.0f, this);
        }
        if (this.badgeCache[i][z ? 1 : 0] == null) {
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setShape(1);
            gradientDrawable.setColor(z ? UI.CORRECT : UI.MINT);
            this.badgeCache[i][z ? 1 : 0] = gradientDrawable;
        }
        this.optRows[i].setBackground(this.rowBgCache[i][z ? 1 : 0]);
        this.optBadges[i].setBackground(this.badgeCache[i][z ? 1 : 0]);
        this.optBadges[i].setTextColor(z ? -1 : UI.TEXT_SUB);
        this.optTexts[i].setTextColor(z ? UI.CORRECT : UI.TEXT_BODY);
    }

    private String objectiveAnswer(Question question) {
        if (question.typeCode == 0) {
            int i = question.answer;
            if (i < 0 || i >= question.options.length || i >= LABELS.length) {
                return "—";
            }
            return LABELS[i] + ". " + question.options[i];
        }
        StringBuilder sb = new StringBuilder();
        for (int i : question.answers) {
            if (i >= 0 && i < question.options.length) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(LABELS[i]).append(". ").append(question.options[i]);
            }
        }
        return sb.toString();
    }

    private boolean contains(int[] iArr, int i) {
        for (int i2 : iArr) {
            if (i2 == i) {
                return true;
            }
        }
        return false;
    }

    private int[] questionTypeCodes() {
        int[] iArr = new int[this.questions.size()];
        for (int i = 0; i < this.questions.size(); i++) {
            iArr[i] = this.questions.get(i).typeCode;
        }
        return iArr;
    }

    public void openNumberPicker() {
        Sheet.numbers(this, "选择题号", "共 " + this.questions.size() + " 题 · 数字下方为题型 · 点击直接跳转", this.questions.size(), this.index, null, null, questionTypeCodes(), new Sheet.OnPick() {
            @Override
            public void onPick(int i) {
                ReviewActivity.this.index = i;
                ReviewActivity.this.loadQuestion();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putInt("index", this.index);
        int[] iArr = new int[this.questions.size()];
        for (int i = 0; i < this.questions.size(); i++) {
            iArr[i] = this.questions.get(i).id;
        }
        bundle.putIntArray("question_ids", iArr);
    }

    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }
}
