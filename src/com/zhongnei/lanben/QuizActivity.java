package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.zhongnei.lanben.QuizSessionStore;
import com.zhongnei.lanben.Sheet;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class QuizActivity extends Activity {
    public static final String EXTRA_RESUME = "resume_session";
    public static final String EXTRA_SESSION_ID = "quiz_session_id";
    private static final String[] LABELS = {"A", "B", "C", "D", "E"};
    private static final String[] STAR = {"", "★", "★★", "★★★", "★★★★", "★★★★★"};
    private LinearLayout analysisCard;
    private Question analysisQuestion;
    private boolean answered;
    private TextView btnFav;
    private TextView btnSlash;
    private TextView btnMastered;
    private TextView btnNext;
    private TextView btnNotMastered;
    private TextView btnNumbers;
    private TextView btnPrev;
    private TextView btnReveal;
    private TextView btnSubmit;
    private String chapter;
    private boolean[] correctFlags;
    private String disease;
    private boolean[] doneFlags;
    private String mode;
    private boolean[] multiSelected;
    private LinearLayout optionsBox;
    private ProgressBar progressBar;
    private String questionType;
    private ScrollView scrollView;
    private String[] selJudge;
    private int[] selMultiMask;
    private int[] selSingle;
    private LinearLayout selfEvalBox;
    private Switch swDetail;
    private TextView tip;
    private TextView tvAnalysis;
    private TextView tvAnalysisTitle;
    private TextView tvChapter;
    private TextView tvProgress;
    private TextView tvSessionScore;
    private LinearLayout bodyBox;
    private TextView tvResult;
    private TextView tvSlotHint;
    private TextView tvStem;
    private TextView tvTypeBadge;
    private List<Question> questions = new ArrayList();
    private int index = 0;
    private int correctInSession = 0;
    private int singleSelected = -1;
    private String judgeSelected = "";
    private boolean subjectiveRevealed = false;
    private long lastNavigationAt = 0;
    private boolean sessionFinished = false;
    private String analysisBrief = "";
    private RowLayout[] optRows = new RowLayout[5];
    private TextView[] optBadges = new TextView[5];
    private TextView[] optTexts = new TextView[5];
    private final Drawable[][] rowBgCache = (Drawable[][]) Array.newInstance((Class<?>) Drawable.class, 5, 4);
    private final GradientDrawable[][] badgeCache = (GradientDrawable[][]) Array.newInstance((Class<?>) GradientDrawable.class, 5, 4);

    static int access$610(QuizActivity quizActivity) {
        int i = quizActivity.index;
        quizActivity.index = i - 1;
        return i;
    }

    public static Intent newSessionIntent(Context context, String str, String str2, String str3) {
        return newSessionIntent(context, str, str2, str3, null);
    }

    public static Intent newSessionIntent(Context context, String str, String str2, String str3, String str4) {
        Intent intent = new Intent(context, (Class<?>) QuizActivity.class);
        intent.putExtra(MainActivity.EXTRA_MODE, str);
        intent.putExtra("chapter", str2);
        intent.putExtra("disease", str3);
        intent.putExtra(MainActivity.EXTRA_TYPE, str4);
        intent.putExtra(EXTRA_SESSION_ID, UUID.randomUUID().toString());
        return intent;
    }

    @Override
    protected void onCreate(Bundle bundle) throws NumberFormatException {
        QuizSessionStore.Session sessionLoad;
        super.onCreate(bundle);
        this.mode = getIntent().getStringExtra(MainActivity.EXTRA_MODE);
        this.chapter = getIntent().getStringExtra("chapter");
        this.disease = getIntent().getStringExtra("disease");
        this.questionType = getIntent().getStringExtra(MainActivity.EXTRA_TYPE);
        String stringExtra = getIntent().getStringExtra(EXTRA_SESSION_ID);
        String string = (stringExtra == null || stringExtra.isEmpty()) ? UUID.randomUUID().toString() : stringExtra;
        boolean booleanExtra = getIntent().getBooleanExtra(EXTRA_RESUME, false);
        if (bundle == null) {
            sessionLoad = QuizSessionStore.load(this);
            if (sessionLoad == null || (!booleanExtra && !string.equals(sessionLoad.sessionId))) {
                if (booleanExtra) {
                    toast("上次答题进度已失效");
                    finish();
                    return;
                }
                sessionLoad = null;
            }
        } else {
            sessionLoad = null;
        }
        if (sessionLoad != null) {
            this.mode = sessionLoad.mode;
            this.chapter = sessionLoad.chapter;
            this.disease = sessionLoad.disease;
            this.questionType = sessionLoad.questionType;
            ArrayList arrayList = new ArrayList(sessionLoad.ids.length);
            for (int i : sessionLoad.ids) {
                Question questionById = QuestionBank.byId(i);
                if (questionById == null) {
                    QuizSessionStore.clear(this);
                    toast("上次答题进度已失效");
                    finish();
                    return;
                }
                arrayList.add(questionById);
            }
            this.questions = arrayList;
        } else {
            buildQuestionList();
        }
        restoreQuestionOrder(bundle);
        if (this.questions.isEmpty()) {
            toast("该范围暂无题目");
            finish();
            return;
        }
        if (bundle == null) {
            int start = getIntent().getIntExtra(MainActivity.EXTRA_START, 0);
            this.index = Math.max(0, Math.min(start, this.questions.size() - 1));
        }
        int size = this.questions.size();
        this.doneFlags = new boolean[size];
        this.correctFlags = new boolean[size];
        int[] iArr = new int[size];
        this.selSingle = iArr;
        this.selMultiMask = new int[size];
        this.selJudge = new String[size];
        Arrays.fill(iArr, -1);
        Arrays.fill(this.selJudge, "");
        restoreSessionState(bundle);
        if (sessionLoad != null) {
            restorePersistentSession(sessionLoad);
        }
        if (bundle == null && sessionLoad == null) {
            QuizSessionStore.saveOrder(this, string, this.mode, this.chapter, this.disease, this.questionType, questionIds());
        }
        ScrollView scrollView = new ScrollView(this);
        this.scrollView = scrollView;
        scrollView.setBackgroundColor(UI.BG);
        this.scrollView.setFillViewport(true);
        this.scrollView.setClipToPadding(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        float f = 12.0f;
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f), UI.dp(this, 18.0f));
        this.scrollView.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(buildTopBar());
        linearLayout.addView(buildMetaRow(), UI.match(this, 14));
        LinearLayout linearLayoutBody = new LinearLayout(this);
        linearLayoutBody.setOrientation(1);
        this.bodyBox = linearLayoutBody;
        linearLayout.addView(linearLayoutBody, UI.match(this, 8));
        linearLayoutBody.addView(buildStemCard());
        TextView textView = new TextView(this);
        this.tip = textView;
        textView.setTextColor(UI.TEXT_FAINT);
        this.tip.setTextSize(12.0f);
        this.tip.setPadding(UI.dp(this, 4.0f), UI.dp(this, 12.0f), UI.dp(this, 4.0f), UI.dp(this, 6.0f));
        linearLayoutBody.addView(this.tip);
        LinearLayout linearLayout2 = new LinearLayout(this);
        this.optionsBox = linearLayout2;
        linearLayout2.setOrientation(1);
        linearLayoutBody.addView(this.optionsBox);
        int i2 = 0;
        while (i2 < 5) {
            final int optionIndex = i2;
            RowLayout rowLayoutRow = UI.row(this);
            rowLayoutRow.setPadding(UI.dp(this, 13.0f), UI.dp(this, 15.0f), UI.dp(this, 12.0f), UI.dp(this, 15.0f));
            rowLayoutRow.setClickable(true);
            rowLayoutRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    QuizActivity.this.onOptionClick(optionIndex);
                }
            });
            this.optBadges[i2] = UI.circleBadge(this, LABELS[i2], UI.SURFACE_MUTED, UI.PRIMARY, 28.0f);
            rowLayoutRow.addFixed(this.optBadges[i2], 0, 0);
            this.optTexts[i2] = UI.body(this, 15.0f, UI.TEXT_BODY);
            rowLayoutRow.addFlex(this.optTexts[i2], 1.0f, 12, 0);
            this.optRows[i2] = rowLayoutRow;
            this.optionsBox.addView(rowLayoutRow, UI.match(this, 8));
            i2++;
            f = 12.0f;
        }
        TextView textView2 = new TextView(this);
        this.tvResult = textView2;
        textView2.setTextSize(14.5f);
        this.tvResult.setTypeface(Typeface.DEFAULT_BOLD);
        this.tvResult.setGravity(17);
        this.tvResult.setLineSpacing(UI.dp(this, 3.0f), 1.1f);
        this.tvResult.setPadding(UI.dp(this, 14.0f), UI.dp(this, 13.0f), UI.dp(this, 14.0f), UI.dp(this, 13.0f));
        this.tvResult.setVisibility(8);
        linearLayoutBody.addView(this.tvResult, UI.match(this, 14));
        LinearLayout linearLayout3 = new LinearLayout(this);
        this.analysisCard = linearLayout3;
        linearLayout3.setOrientation(1);
        this.analysisCard.setBackground(UI.stroked(UI.tint(UI.GOLD, 0.07f), UI.tint(UI.GOLD, 0.28f), 1, 18.0f, this));
        this.analysisCard.setPadding(UI.dp(this, 16.0f), UI.dp(this, 14.0f), UI.dp(this, 16.0f), UI.dp(this, 16.0f));
        this.analysisCard.setVisibility(8);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(16);
        TextView textView3 = new TextView(this);
        this.tvAnalysisTitle = textView3;
        textView3.setText("精简解析 / 参考答案");
        this.tvAnalysisTitle.setTextColor(UI.GOLD);
        this.tvAnalysisTitle.setTextSize(13.5f);
        this.tvAnalysisTitle.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout4.addView(this.tvAnalysisTitle, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r2 = new Switch(this);
        this.swDetail = r2;
        r2.setText("详细答案");
        this.swDetail.setTextSize(12.5f);
        this.swDetail.setTextColor(UI.TEXT_SUB);
        this.swDetail.setChecked(DetailedAnalysis.isEnabled(this));
        this.swDetail.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DetailedAnalysis.setEnabled(QuizActivity.this, z);
                QuizActivity.this.renderAnalysis();
            }
        });
        linearLayout4.addView(this.swDetail);
        this.analysisCard.addView(linearLayout4);
        View viewAnalysisRule = new View(this);
        viewAnalysisRule.setBackgroundColor(UI.tint(UI.GOLD, 0.22f));
        LinearLayout.LayoutParams layoutParamsRule = new LinearLayout.LayoutParams(-1, UI.dp(this, 1.0f));
        layoutParamsRule.topMargin = UI.dp(this, 10.0f);
        this.analysisCard.addView(viewAnalysisRule, layoutParamsRule);
        FitTextView fitTextViewBody = UI.body(this, 14.5f, Color.rgb(74, 60, 32));
        this.tvAnalysis = fitTextViewBody;
        fitTextViewBody.setPadding(0, UI.dp(this, 10.0f), 0, 0);
        this.analysisCard.addView(this.tvAnalysis);
        linearLayoutBody.addView(this.analysisCard, UI.match(this, 12));
        setContentView(buildRoot());
        loadQuestion();
    }

    private LinearLayout buildRoot() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(UI.BG);
        linearLayout.addView(this.scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout.addView(buildBottomBar());
        return linearLayout;
    }

    private LinearLayout buildBottomBar() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-1);
        linearLayout.setElevation(UI.dp(this, 8.0f));
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 10.0f), UI.dp(this, 14.0f), UI.dp(this, 12.0f));
        FrameLayout frameLayout = new FrameLayout(this);
        linearLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, UI.dp(this, 52.0f)));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -1);
        TextView textViewButton = UI.button(this, "提交答案", UI.ACCENT, UI.ACCENT_DEEP, -1, 14.0f, 16.0f);
        this.btnSubmit = textViewButton;
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.onSubmit();
            }
        });
        frameLayout.addView(this.btnSubmit, layoutParams);
        TextView textViewButton2 = UI.button(this, "查看参考答案", UI.BLUE, Color.rgb(32, 88, 146), -1, 14.0f, 16.0f);
        this.btnReveal = textViewButton2;
        textViewButton2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.revealSubjective();
            }
        });
        this.btnReveal.setVisibility(8);
        frameLayout.addView(this.btnReveal, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        this.selfEvalBox = linearLayout2;
        linearLayout2.setOrientation(0);
        this.selfEvalBox.setWeightSum(2.0f);
        TextView textViewButton3 = UI.button(this, "✓ 已掌握", UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, 14.0f, 15.0f);
        this.btnMastered = textViewButton3;
        textViewButton3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.selfEval(true);
            }
        });
        this.selfEvalBox.addView(this.btnMastered, UI.weight(this, 1.0f, 0));
        TextView textViewButton4 = UI.button(this, "✗ 未掌握", UI.WRONG_BG, UI.WRONG, UI.WRONG, 14.0f, 15.0f);
        this.btnNotMastered = textViewButton4;
        textViewButton4.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.selfEval(false);
            }
        });
        this.selfEvalBox.addView(this.btnNotMastered, UI.weight(this, 1.0f, 10));
        this.selfEvalBox.setVisibility(8);
        frameLayout.addView(this.selfEvalBox, layoutParams);
        TextView textView = new TextView(this);
        this.tvSlotHint = textView;
        textView.setTextColor(UI.TEXT_FAINT);
        this.tvSlotHint.setTextSize(13.0f);
        this.tvSlotHint.setGravity(17);
        this.tvSlotHint.setVisibility(8);
        frameLayout.addView(this.tvSlotHint, layoutParams);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setWeightSum(2.0f);
        TextView textViewButton5 = UI.button(this, "← 上一题", -1, UI.MINT, UI.PRIMARY, 14.0f, 15.0f);
        this.btnPrev = textViewButton5;
        textViewButton5.setBackground(UI.pressable(UI.stroked(-1, UI.DIVIDER, 1, 14.0f, this), UI.stroked(UI.MINT, UI.ACCENT, 1, 14.0f, this)));
        this.btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (QuizActivity.this.acceptNavigationClick()) {
                    if (QuizActivity.this.index > 0) {
                        QuizActivity.this.saveCurrentSelection();
                        QuizActivity.access$610(QuizActivity.this);
                        QuizActivity.this.loadQuestion();
                        return;
                    }
                    QuizActivity.this.toast("已经是第一题");
                }
            }
        });
        linearLayout3.addView(this.btnPrev, UI.weight(this, 1.0f, 0));
        TextView textViewButton6 = UI.button(this, "下一题 →", UI.PRIMARY, UI.PRIMARY_DARK, -1, 14.0f, 15.0f);
        this.btnNext = textViewButton6;
        textViewButton6.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.nextQuestion();
            }
        });
        linearLayout3.addView(this.btnNext, UI.weight(this, 1.0f, 10));
        linearLayout.addView(linearLayout3, UI.match(this, 10));
        return linearLayout;
    }

    private void showSlotAction(View view, String str) {
        TextView textView = this.btnSubmit;
        textView.setVisibility(view == textView ? 0 : 8);
        TextView textView2 = this.btnReveal;
        textView2.setVisibility(view == textView2 ? 0 : 8);
        LinearLayout linearLayout = this.selfEvalBox;
        linearLayout.setVisibility(view == linearLayout ? 0 : 8);
        if (view == null && str != null) {
            this.tvSlotHint.setText(str);
            this.tvSlotHint.setVisibility(0);
        } else {
            this.tvSlotHint.setVisibility(8);
        }
    }

    private LinearLayout buildTopBar() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        UI.styleCard(linearLayout, 18.0f);
        linearLayout.setPadding(UI.dp(this, 10.0f), UI.dp(this, 10.0f), UI.dp(this, 10.0f), UI.dp(this, 13.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this);
        textView.setText("‹");
        textView.setTextSize(26.0f);
        textView.setTextColor(UI.PRIMARY);
        textView.setGravity(17);
        textView.setPadding(UI.dp(this, 4.0f), 0, UI.dp(this, 4.0f), 0);
        textView.setMinWidth(UI.dp(this, 40.0f));
        textView.setMinHeight(UI.dp(this, 40.0f));
        textView.setClickable(true);
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.finish();
            }
        });
        linearLayout2.addView(textView);
        FitTextView fitTextViewBody = UI.body(this, 14.5f, UI.TEXT_DARK);
        this.tvProgress = fitTextViewBody;
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(this.tvProgress, new LinearLayout.LayoutParams(0, -2, 1.0f));
        FitTextView fitTextViewBody5 = UI.body(this, 11.5f, UI.CORRECT);
        fitTextViewBody5.setTypeface(Typeface.DEFAULT_BOLD);
        fitTextViewBody5.setGravity(17);
        fitTextViewBody5.setPadding(UI.dp(this, 9.0f), UI.dp(this, 4.0f), UI.dp(this, 9.0f), UI.dp(this, 4.0f));
        fitTextViewBody5.setBackground(UI.rounded(UI.CORRECT_BG, 99.0f, this));
        this.tvSessionScore = fitTextViewBody5;
        linearLayout2.addView(this.tvSessionScore);
        TextView textViewButton = UI.outlineButton(this, "题号", UI.PRIMARY, 99.0f, 12.0f);
        this.btnNumbers = textViewButton;
        textViewButton.setPadding(UI.dp(this, 12.0f), UI.dp(this, 7.0f), UI.dp(this, 12.0f), UI.dp(this, 7.0f));
        textViewButton.setMinHeight(0);
        LinearLayout.LayoutParams layoutParamsNumbers = new LinearLayout.LayoutParams(-2, -2);
        layoutParamsNumbers.leftMargin = UI.dp(this, 8.0f);
        textViewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                QuizActivity.this.openNumberPicker();
            }
        });
        linearLayout2.addView(textViewButton, layoutParamsNumbers);
        TextView textView2 = new TextView(this);
        this.btnFav = textView2;
        textView2.setText("☆");
        this.btnFav.setTextSize(22.0f);
        this.btnFav.setTextColor(UI.GOLD);
        this.btnFav.setGravity(17);
        this.btnFav.setPadding(UI.dp(this, 8.0f), 0, UI.dp(this, 2.0f), 0);
        this.btnFav.setClickable(true);
        this.btnFav.setMinWidth(UI.dp(this, 36.0f));
        this.btnFav.setMinHeight(UI.dp(this, 40.0f));
        this.btnFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Question question = (Question) QuizActivity.this.questions.get(QuizActivity.this.index);
                Store.toggleFav(QuizActivity.this, question.id);
                boolean zIsFav = Store.isFav(QuizActivity.this, question.id);
                QuizActivity.this.btnFav.setText(zIsFav ? "★" : "☆");
                QuizActivity.this.toast(zIsFav ? "已加入收藏" : "已取消收藏");
            }
        });
        linearLayout2.addView(this.btnFav);
        TextView textViewSlash = new TextView(this);
        this.btnSlash = textViewSlash;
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
                Question question = (Question) QuizActivity.this.questions.get(QuizActivity.this.index);
                Store.toggleMastered(QuizActivity.this, question.id);
                boolean zIsMastered = Store.isMastered(QuizActivity.this, question.id);
                QuizActivity.this.renderSlash(zIsMastered);
                QuizActivity.this.toast(zIsMastered ? "已斩：标记为已掌握" : "已取消斩题标记");
            }
        });
        LinearLayout.LayoutParams slashLp = new LinearLayout.LayoutParams(-2, -2);
        slashLp.leftMargin = UI.dp(this, 4.0f);
        linearLayout2.addView(textViewSlash, slashLp);
        linearLayout.addView(linearLayout2);
        this.progressBar = UI.horizontalProgress(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, UI.dp(this, 6.0f));
        layoutParams.topMargin = UI.dp(this, 11.0f);
        layoutParams.leftMargin = UI.dp(this, 4.0f);
        layoutParams.rightMargin = UI.dp(this, 4.0f);
        linearLayout.addView(this.progressBar, layoutParams);
        return linearLayout;
    }

    /** 切题动效：只对题干+选项区域做 160ms 淡入上移，顶栏与底部栏保持稳定。 */
    private void playSwitchAnimation() {
        LinearLayout linearLayout = this.bodyBox;
        if (linearLayout == null) {
            return;
        }
        linearLayout.animate().cancel();
        linearLayout.setAlpha(0.45f);
        linearLayout.setTranslationY(UI.dp(this, 6.0f));
        linearLayout.animate().alpha(1.0f).translationY(0.0f).setDuration(160L).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void updateProgressLine() {
        int size = this.questions.size();
        this.tvProgress.setText("第 " + (this.index + 1) + " / " + size + " 题");
        if (this.tvSessionScore != null) {
            this.tvSessionScore.setText("✓ " + this.correctInSession);
        }
    }

    /** 顶栏「斩」按钮：未斩为浅绿描边胶囊，已斩为强调色实心。 */
    private void renderSlash(boolean mastered) {
        if (this.btnSlash == null) {
            return;
        }
        if (mastered) {
            this.btnSlash.setText("已斩");
            this.btnSlash.setTextColor(-1);
            this.btnSlash.setBackground(UI.rounded(UI.ACCENT, 99.0f, this));
        } else {
            this.btnSlash.setText("斩");
            this.btnSlash.setTextColor(UI.PRIMARY);
            this.btnSlash.setBackground(UI.pressable(UI.rounded(UI.MINT, 99.0f, this),
                    UI.rounded(UI.MINT_DEEP, 99.0f, this)));
        }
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
            List<Question> listCollectByIds = QuestionBank.collectByIds(Store.getWrongSet(this));
            this.questions = listCollectByIds;
            Collections.shuffle(listCollectByIds, new Random());
        } else {
            if (MainActivity.MODE_FAV.equals(this.mode)) {
                this.questions = QuestionBank.collectByIds(Store.getFavSet(this));
                return;
            }
            ArrayList arrayList = new ArrayList(QuestionBank.getAll());
            this.questions = arrayList;
            Collections.shuffle(arrayList, new Random());
        }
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

    private void restoreSessionState(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        this.index = Math.max(0, Math.min(bundle.getInt("index", 0), this.questions.size() - 1));
        this.correctInSession = bundle.getInt("correct_in_session", 0);
        copy(bundle.getBooleanArray("done_flags"), this.doneFlags);
        copy(bundle.getBooleanArray("correct_flags"), this.correctFlags);
        copy(bundle.getIntArray("selected_single"), this.selSingle);
        copy(bundle.getIntArray("selected_multi"), this.selMultiMask);
        copy(bundle.getStringArray("selected_judge"), this.selJudge);
    }

    private void restorePersistentSession(QuizSessionStore.Session session) {
        this.index = Math.max(0, Math.min(session.index, this.questions.size() - 1));
        this.correctInSession = session.correctInSession;
        copy(session.done, this.doneFlags);
        copy(session.correct, this.correctFlags);
        copy(session.selSingle, this.selSingle);
        copy(session.selMulti, this.selMultiMask);
        copy(session.selJudge, this.selJudge);
    }

    private int[] questionIds() {
        int[] iArr = new int[this.questions.size()];
        for (int i = 0; i < this.questions.size(); i++) {
            iArr[i] = this.questions.get(i).id;
        }
        return iArr;
    }

    private void persistProgress() {
        boolean[] zArr;
        if (this.sessionFinished || this.questions.isEmpty() || (zArr = this.doneFlags) == null) {
            return;
        }
        QuizSessionStore.saveProgress(this, this.index, this.correctInSession, zArr, this.correctFlags, this.selSingle, this.selMultiMask, this.selJudge);
    }

    private void copy(boolean[] zArr, boolean[] zArr2) {
        if (zArr == null || zArr.length != zArr2.length) {
            return;
        }
        System.arraycopy(zArr, 0, zArr2, 0, zArr2.length);
    }

    private void copy(int[] iArr, int[] iArr2) {
        if (iArr == null || iArr.length != iArr2.length) {
            return;
        }
        System.arraycopy(iArr, 0, iArr2, 0, iArr2.length);
    }

    private void copy(String[] strArr, String[] strArr2) {
        if (strArr == null || strArr.length != strArr2.length) {
            return;
        }
        System.arraycopy(strArr, 0, strArr2, 0, strArr2.length);
    }

    public void loadQuestion() {
        int i;
        if (this.questions.isEmpty()) {
            return;
        }
        Question question = this.questions.get(this.index);
        int[] iArr = this.selSingle;
        int i2 = this.index;
        this.singleSelected = iArr[i2];
        this.multiSelected = maskToBool(this.selMultiMask[i2]);
        String[] strArr = this.selJudge;
        int i3 = this.index;
        this.judgeSelected = strArr[i3];
        this.subjectiveRevealed = false;
        this.answered = this.doneFlags[i3];
        int size = this.questions.size();
        updateProgressLine();
        this.progressBar.setProgress(((this.index + 1) * 100) / size);
        this.tvTypeBadge.setText(question.typeLabel);
        TextView textView = this.tvChapter;
        StringBuilder sbAppend = new StringBuilder().append(question.chapter).append(" / ").append(question.disease).append(" · ");
        String[] strArr2 = STAR;
        if (question.difficulty < 0) {
            i = 0;
        } else {
            i = 5;
            if (question.difficulty <= 5) {
                i = question.difficulty;
            }
        }
        textView.setText(sbAppend.append(strArr2[i]).toString());
        this.tvStem.setText(question.stem);
        this.btnFav.setText(Store.isFav(this, question.id) ? "★" : "☆");
        renderSlash(Store.isMastered(this, question.id));
        this.tvResult.setVisibility(8);
        this.tvAnalysis.setText("");
        this.analysisQuestion = null;
        this.analysisBrief = "";
        this.analysisCard.setVisibility(8);
        showSlotAction(null, null);
        setOptionsEnabled(!this.answered);
        switch (question.typeCode) {
            case Question.T_SINGLE:
                this.tip.setText("请选择正确答案（单选）");
                renderOptions(question.options.length, question);
                break;
            case 1:
                this.tip.setText("请选择正确答案（多选，可勾选多个）");
                renderOptions(question.options.length, question);
                break;
            case 2:
                this.tip.setText("请判断正误");
                renderJudge();
                break;
            default:
                this.optionsBox.setVisibility(8);
                this.tip.setText(question.typeCode == 3 ? "请在心中作答，再对照参考答案" : "先自行思考作答，再对照参考答案");
                if (!this.answered) {
                    showSlotAction(this.btnReveal, null);
                    break;
                }
                break;
        }
        if (this.answered) {
            if (question.objective) {
                revealAnswer(this.correctFlags[this.index], question);
            } else {
                showReference(question);
                this.tvResult.setText(this.correctFlags[this.index] ? "✓ 已标记掌握" : "✗ 已标记未掌握（已进入错题本）");
                this.tvResult.setTextColor(this.correctFlags[this.index] ? UI.CORRECT : UI.WRONG);
                this.tvResult.setBackground(UI.rounded(this.correctFlags[this.index] ? UI.CORRECT_BG : UI.WRONG_BG, 14.0f, this));
            }
        }
        this.scrollView.scrollTo(0, 0);
        playSwitchAnimation();
        // Navigation only changes the position. Full selection arrays are persisted when they
        // actually change or when the activity pauses, avoiding repeated O(n) encoding per flip.
        QuizSessionStore.savePosition(this, this.index, this.correctInSession);
    }

    private void renderOptions(int i, Question question) {
        int i2;
        this.optionsBox.setVisibility(0);
        int iMin = Math.min(i, 5);
        for (int i3 = 0; i3 < 5; i3++) {
            if (i3 < iMin) {
                this.optRows[i3].setVisibility(0);
                this.optBadges[i3].setText(LABELS[i3]);
                this.optTexts[i3].setText(question.options[i3]);
                styleOption(i3, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
            } else {
                this.optRows[i3].setVisibility(8);
            }
        }
        showSlotAction(this.answered ? null : this.btnSubmit, null);
        if (!this.answered) {
            if (question.typeCode == 0 && (i2 = this.singleSelected) >= 0 && i2 < iMin) {
                styleOption(i2, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
            } else if (question.typeCode == 1) {
                for (int i4 = 0; i4 < iMin; i4++) {
                    if (this.multiSelected[i4]) {
                        styleOption(i4, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
                    }
                }
            }
        }
    }

    private void renderJudge() {
        this.optionsBox.setVisibility(0);
        this.optRows[0].setVisibility(0);
        this.optBadges[0].setText("√");
        this.optTexts[0].setText("正确");
        styleOption(0, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
        this.optRows[1].setVisibility(0);
        this.optBadges[1].setText("×");
        this.optTexts[1].setText("错误");
        styleOption(1, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
        for (int i = 2; i < 5; i++) {
            this.optRows[i].setVisibility(8);
        }
        showSlotAction(this.answered ? null : this.btnSubmit, null);
        if (!this.answered && !this.judgeSelected.isEmpty()) {
            styleOption(!this.judgeSelected.equals("√") ? 1 : 0, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
        }
    }

    public void onOptionClick(int i) {
        if (this.answered) {
            return;
        }
        Question question = this.questions.get(this.index);
        int iMin = Math.min(question.options.length, 5);
        int i2 = 0;
        if (question.typeCode == 0) {
            if (i >= iMin) {
                return;
            }
            this.singleSelected = i;
            while (i2 < iMin) {
                if (i2 == i) {
                    styleOption(i2, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
                } else {
                    styleOption(i2, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
                }
                i2++;
            }
        } else if (question.typeCode == 1) {
            if (i >= iMin) {
                return;
            }
            this.multiSelected[i] = !this.multiSelected[i];
            while (i2 < iMin) {
                if (this.multiSelected[i2]) {
                    styleOption(i2, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
                } else {
                    styleOption(i2, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
                }
                i2++;
            }
        } else if (question.typeCode == 2) {
            this.judgeSelected = i == 0 ? "√" : "×";
            while (i2 < 2) {
                if (i2 == i) {
                    styleOption(i2, UI.MINT, UI.ACCENT, UI.ACCENT, -1, UI.PRIMARY);
                } else {
                    styleOption(i2, -1, UI.DIVIDER, UI.MINT, UI.PRIMARY, UI.TEXT_BODY);
                }
                i2++;
            }
        }
        saveCurrentSelection();
        persistProgress();
    }

    private void styleOption(int i, int i2, int i3, int i4, int i5, int i6) {
        char c = 2;
        char c2 = i2 == -1 ? (char) 0 : i2 == UI.MINT ? (char) 1 : i2 == UI.CORRECT_BG ? (char) 2 : (char) 3;
        if (this.rowBgCache[i][c2] == null) {
            this.rowBgCache[i][c2] = UI.pressable(UI.stroked(i2, i3, 1, 14.0f, this), UI.stroked(c2 == 1 ? UI.MINT_DEEP : c2 == 0 ? UI.MINT : i2, c2 == 0 ? UI.DIVIDER : i3, 1, 14.0f, this));
        }
        this.optRows[i].setBackground(this.rowBgCache[i][c2]);
        if (i4 == UI.MINT) {
            c = 0;
        } else if (i4 == UI.ACCENT) {
            c = 1;
        } else if (i4 != UI.CORRECT) {
            c = 3;
        }
        GradientDrawable[] gradientDrawableArr = this.badgeCache[i];
        if (gradientDrawableArr[c] == null) {
            gradientDrawableArr[c] = circle(i4);
        }
        this.optBadges[i].setBackground(this.badgeCache[i][c]);
        this.optBadges[i].setTextColor(i5);
        this.optTexts[i].setTextColor(i6);
    }

    private GradientDrawable circle(int i) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(i);
        return gradientDrawable;
    }

    private void setOptionsEnabled(boolean z) {
        for (RowLayout rowLayout : this.optRows) {
            if (rowLayout != null) {
                rowLayout.setPressed(false);
                rowLayout.setEnabled(z);
            }
        }
    }

    public void onSubmit() {
        if (this.answered) {
            return;
        }
        Question question = this.questions.get(this.index);
        boolean zEquals = false;
        if (question.typeCode == 0) {
            int i = this.singleSelected;
            if (i < 0) {
                toast("请先选择一个答案");
                return;
            } else if (i == question.answer) {
                zEquals = true;
            }
        } else if (question.typeCode == 1) {
            int iBoolToMask = boolToMask(this.multiSelected);
            if (iBoolToMask == 0) {
                toast("请至少选择一项");
                return;
            } else if (iBoolToMask == question.answersMask) {
                zEquals = true;
            }
        } else if (question.typeCode == 2) {
            if (this.judgeSelected.isEmpty()) {
                toast("请选择正确或错误");
                return;
            }
            zEquals = this.judgeSelected.equals(question.judgeAnswer);
        }
        this.answered = true;
        boolean[] zArr = this.doneFlags;
        int i2 = this.index;
        zArr[i2] = true;
        this.correctFlags[i2] = zEquals;
        this.selSingle[i2] = this.singleSelected;
        this.selMultiMask[i2] = boolToMask(this.multiSelected);
        this.selJudge[this.index] = this.judgeSelected;
        Store.record(this, question.id, zEquals);
        if (zEquals) {
            this.correctInSession++;
        }
        revealAnswer(zEquals, question);
        updateProgressLine();
        persistProgress();
    }

    private void revealAnswer(boolean z, Question question) {
        setOptionsEnabled(false);
        showSlotAction(null, z ? "✓ 已作答 · 上滑查看解析" : "✗ 已作答 · 上滑查看解析");
        int iMin = Math.min(question.options.length, 5);
        if (question.typeCode == 0) {
            for (int i = 0; i < iMin; i++) {
                if (i == question.answer) {
                    styleOption(i, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, -1, UI.CORRECT);
                } else if (z || i != this.singleSelected) {
                    styleOption(i, -1, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
                } else {
                    styleOption(i, UI.WRONG_BG, UI.WRONG, UI.WRONG, -1, UI.WRONG);
                }
            }
        } else {
            int i2 = 1;
            if (question.typeCode == 1) {
                int i3 = question.answersMask;
                for (int i4 = 0; i4 < iMin; i4++) {
                    if (((1 << i4) & i3) != 0) {
                        styleOption(i4, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, -1, UI.CORRECT);
                    } else if (!this.multiSelected[i4] || z) {
                        styleOption(i4, -1, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
                    } else {
                        styleOption(i4, UI.WRONG_BG, UI.WRONG, UI.WRONG, -1, UI.WRONG);
                    }
                }
            } else if (question.typeCode == 2) {
                int i5 = !question.judgeAnswer.equals("√") ? 1 : 0;
                if (this.judgeSelected.equals("√")) {
                    i2 = 0;
                } else if (!this.judgeSelected.equals("×")) {
                    i2 = -1;
                }
                for (int i6 = 0; i6 < 2; i6++) {
                    if (i6 == i5) {
                        styleOption(i6, UI.CORRECT_BG, UI.CORRECT, UI.CORRECT, -1, UI.CORRECT);
                    } else if (z || i6 != i2) {
                        styleOption(i6, -1, UI.DIVIDER, UI.MINT, UI.TEXT_SUB, UI.TEXT_SUB);
                    } else {
                        styleOption(i6, UI.WRONG_BG, UI.WRONG, UI.WRONG, -1, UI.WRONG);
                    }
                }
            }
        }
        this.tvResult.setVisibility(0);
        if (z) {
            this.tvResult.setText("✓ 回答正确");
            this.tvResult.setTextColor(UI.CORRECT);
            this.tvResult.setBackground(UI.rounded(UI.CORRECT_BG, 14.0f, this));
        } else {
            this.tvResult.setText("✗ 回答错误 · 正确答案：" + answerText(question));
            this.tvResult.setTextColor(UI.WRONG);
            this.tvResult.setBackground(UI.rounded(UI.WRONG_BG, 14.0f, this));
        }
        showAnalysis(question, question.analysis.isEmpty() ? "（本题无解析）" : question.analysis);
    }

    private String answerText(Question question) {
        if (question.typeCode == 0) {
            int i = question.answer;
            return (i < 0 || i >= LABELS.length) ? "—" : LABELS[i];
        }
        if (question.typeCode != 1) {
            return question.typeCode == 2 ? question.judgeAnswer : "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i : question.answers) {
            if (i >= 0) {
                String[] strArr = LABELS;
                if (i < strArr.length) {
                    sb.append(strArr[i]);
                }
            }
        }
        return sb.toString();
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
        this.tvAnalysisTitle.setText(zIsEnabled ? "详细解析 / 参考答案" : "精简解析 / 参考答案");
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
                if (!QuizActivity.this.isFinishing() && !QuizActivity.this.isDestroyed()) {
                    QuizActivity.this.renderAnalysis();
                }
            }
        });
    }

    public void revealSubjective() {
        if (this.subjectiveRevealed) {
            return;
        }
        this.subjectiveRevealed = true;
        showReference(this.questions.get(this.index));
    }

    private void showReference(Question question) {
        StringBuilder sb = new StringBuilder();
        if (question.typeCode == 3) {
            sb.append("参考答案：\n");
            int i = 0;
            while (i < question.blanks.length) {
                int i2 = i + 1;
                sb.append("  空").append(i2).append("：").append(question.blanks[i]).append("\n");
                i = i2;
            }
        } else {
            sb.append(question.reference);
        }
        if (question.analysis != null && !question.analysis.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append("【解析】").append(question.analysis);
        }
        showAnalysis(question, sb.toString());
        this.tvResult.setVisibility(0);
        this.tvResult.setText("对照参考答案，评估掌握情况");
        this.tvResult.setTextColor(UI.BLUE);
        this.tvResult.setBackground(UI.rounded(UI.BLUE_BG, 14.0f, this));
        boolean z = this.answered;
        showSlotAction(z ? null : this.selfEvalBox, z ? "已自评 · 上滑查看参考答案" : null);
    }

    public void selfEval(boolean z) {
        if (this.answered) {
            return;
        }
        this.answered = true;
        boolean[] zArr = this.doneFlags;
        int i = this.index;
        zArr[i] = true;
        this.correctFlags[i] = z;
        Store.record(this, this.questions.get(i).id, z);
        if (z) {
            this.correctInSession++;
        }
        showSlotAction(null, z ? "✓ 已标记掌握" : "✗ 已标记未掌握");
        this.tvResult.setText(z ? "✓ 已标记掌握" : "✗ 已标记未掌握（将进入错题本）");
        this.tvResult.setTextColor(z ? UI.CORRECT : UI.WRONG);
        this.tvResult.setBackground(UI.rounded(z ? UI.CORRECT_BG : UI.WRONG_BG, 14.0f, this));
        updateProgressLine();
        persistProgress();
    }

    public void saveCurrentSelection() {
        int i;
        if (this.questions.isEmpty() || this.doneFlags == null || (i = this.index) < 0 || i >= this.questions.size() || this.answered) {
            return;
        }
        int[] iArr = this.selSingle;
        int i2 = this.index;
        iArr[i2] = this.singleSelected;
        this.selMultiMask[i2] = boolToMask(this.multiSelected);
        this.selJudge[this.index] = this.judgeSelected;
    }

    public void nextQuestion() {
        if (acceptNavigationClick()) {
            if (this.index >= this.questions.size() - 1) {
                this.sessionFinished = true;
                QuizSessionStore.clear(this);
                toast("本组练习完成！本次答对 " + this.correctInSession + "/" + this.questions.size() + " 题");
                finish();
                return;
            }
            saveCurrentSelection();
            this.index++;
            loadQuestion();
        }
    }

    public boolean acceptNavigationClick() {
        long jUptimeMillis = SystemClock.uptimeMillis();
        if (jUptimeMillis - this.lastNavigationAt < 300) {
            return false;
        }
        this.lastNavigationAt = jUptimeMillis;
        return true;
    }

    private int[] questionTypeCodes() {
        int[] iArr = new int[this.questions.size()];
        for (int i = 0; i < this.questions.size(); i++) {
            iArr[i] = this.questions.get(i).typeCode;
        }
        return iArr;
    }

    public void openNumberPicker() {
        Sheet.numbers(this, "选择题号", "共 " + this.questions.size() + " 题 · 数字下方为题型 · 点击直接跳转", this.questions.size(), this.index, this.doneFlags, this.correctFlags, questionTypeCodes(), new Sheet.OnPick() {
            @Override
            public void onPick(int i) {
                QuizActivity.this.saveCurrentSelection();
                QuizActivity.this.index = i;
                QuizActivity.this.loadQuestion();
            }
        });
    }

    @Override
    protected void onPause() {
        if (!this.sessionFinished && this.doneFlags != null && !this.questions.isEmpty()) {
            saveCurrentSelection();
            persistProgress();
        }
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle bundle) {
        saveCurrentSelection();
        persistProgress();
        super.onSaveInstanceState(bundle);
        bundle.putIntArray("question_ids", questionIds());
        bundle.putInt("index", this.index);
        bundle.putInt("correct_in_session", this.correctInSession);
        bundle.putBooleanArray("done_flags", this.doneFlags);
        bundle.putBooleanArray("correct_flags", this.correctFlags);
        bundle.putIntArray("selected_single", this.selSingle);
        bundle.putIntArray("selected_multi", this.selMultiMask);
        bundle.putStringArray("selected_judge", this.selJudge);
    }

    private boolean[] maskToBool(int i) {
        boolean[] zArr = new boolean[5];
        for (int i2 = 0; i2 < 5; i2++) {
            boolean z = true;
            if (((1 << i2) & i) == 0) {
                z = false;
            }
            zArr[i2] = z;
        }
        return zArr;
    }

    private int boolToMask(boolean[] zArr) {
        if (zArr == null) {
            return 0;
        }
        int i = 0;
        for (int i2 = 0; i2 < 5; i2++) {
            if (zArr[i2]) {
                i |= 1 << i2;
            }
        }
        return i;
    }

    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }
}
