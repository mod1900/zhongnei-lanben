package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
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
import com.zhongnei.lanben.QuizSessionStore;
import com.zhongnei.lanben.Sheet;
import java.util.ArrayList;

public class MainActivity extends Activity {
    public static final String EXTRA_CHAPTER = "chapter";
    public static final String EXTRA_DISEASE = "disease";
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_TYPE = "question_type";
    public static final String MODE_ALL = "all";
    public static final String MODE_CHAPTER = "chapter";
    public static final String MODE_DISEASE = "disease";
    public static final String MODE_FAV = "fav";
    public static final String MODE_RANDOM = "random";
    public static final String MODE_TYPE = "type";
    public static final String MODE_WRONG = "wrong";
    public static final String MODE_CUSTOM = "custom";
    public static final String EXTRA_IDS = "extra_ids";
    public static final String EXTRA_SHUFFLE = "extra_shuffle";
    public static final String EXTRA_START = "extra_start";
    private View continueCard;
    private ProgressBar headerProgress;
    private TextView tvHeaderProgress;
    private TextView tvAccuracy;
    private TextView tvAnswer;
    private TextView tvContinueSub;
    private TextView tvCorrect;
    private TextView tvDone;
    private TextView tvFavSub;
    private TextView tvUpdateStatus;
    private TextView tvWrongSub;
    private static final String[] TYPE_KEYS = {Question.SINGLE, Question.MULTI, Question.JUDGE, Question.BLANK, Question.TERM, Question.SHORT, Question.ESSAY, Question.CASE};
    private static final int[] TYPE_CODES = {0, 1, 2, 3, 4, 5, 6, 7};
    private static final String[] TYPE_ICONS = {"单", "多", "判", "填", "名", "简", "问", "案"};
    private static final String[] TYPE_HINTS = {"四选一 · 基础辨析", "可选择多个正确答案", "判断正误", "补全题干空缺", "解释核心概念", "简述要点与治法", "完整论述问题", "综合分析临床病案"};
    private static final int[] TYPE_COLORS = {UI.ACCENT, UI.BLUE, UI.GOLD, UI.PRIMARY, UI.PRIMARY_SOFT, UI.BLUE, UI.GOLD, UI.PRIMARY};

    @Override
    protected void onResume() {
        super.onResume();
        refreshStats();
        refreshContinueCard();
        refreshUpdateStatus();
        UpdateManager.checkAuto(this, new Runnable() {
            @Override
            public void run() {
                MainActivity.this.refreshUpdateStatus();
            }
        });
    }

    public void refreshStats() {
        TextView textView = this.tvDone;
        if (textView != null) {
            textView.setText(String.valueOf(Store.doneQuestionCount(this)));
        }
        TextView textView2 = this.tvAccuracy;
        if (textView2 != null) {
            textView2.setText(Store.accuracy(this) + "%");
        }
        TextView textView3 = this.tvCorrect;
        if (textView3 != null) {
            textView3.setText(String.valueOf(Store.correctCount(this)));
        }
        TextView textView4 = this.tvAnswer;
        if (textView4 != null) {
            textView4.setText(String.valueOf(Store.answerCount(this)));
        }
        TextView textView5 = this.tvWrongSub;
        if (textView5 != null) {
            textView5.setText(Store.wrongCount(this) + " 题待攻克");
        }
        TextView textView6 = this.tvFavSub;
        if (textView6 != null) {
            textView6.setText(Store.favCount(this) + " 题已收藏");
        }
        TextView textView7 = this.tvHeaderProgress;
        if (textView7 != null) {
            int iDoneQuestionCount = Store.doneQuestionCount(this);
            int iSize = QuestionBank.size();
            textView7.setText("已做 " + iDoneQuestionCount + " / " + iSize + " 题");
            ProgressBar progressBar = this.headerProgress;
            if (progressBar != null) {
                progressBar.setProgress(iSize <= 0 ? 0 : (iDoneQuestionCount * 100) / iSize);
            }
        }
    }

    public void refreshUpdateStatus() {
        TextView textView = this.tvUpdateStatus;
        if (textView != null) {
            textView.setText(UpdateManager.statusLine(this));
        }
    }

    private View buildContinueCard() {
        RowLayout rowLayoutRow = UI.row(this);
        rowLayoutRow.setPadding(UI.dp(this, 13.0f), UI.dp(this, 15.0f), UI.dp(this, 8.0f), UI.dp(this, 15.0f));
        rowLayoutRow.setBackground(UI.pressable(UI.stroked(-1, UI.HAIRLINE, 1, 18.0f, this), UI.stroked(UI.MINT, UI.ACCENT, 1, 18.0f, this)));
        rowLayoutRow.setElevation(UI.dp(this, 1.0f));
        rowLayoutRow.setClickable(true);
        rowLayoutRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.resumeLastQuiz();
            }
        });
        rowLayoutRow.addFixed(UI.softTile(this, "续", UI.tint(UI.ACCENT, 0.15f), UI.ACCENT, 42.0f), 0, 0);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        FitTextView fitTextViewBody = UI.body(this, 15.0f, UI.TEXT_DARK);
        fitTextViewBody.setText("继续上次答题");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 11.5f, UI.TEXT_FAINT);
        this.tvContinueSub = fitTextViewBody2;
        fitTextViewBody2.setPadding(0, UI.dp(this, 4.0f), 0, 0);
        linearLayout.addView(this.tvContinueSub);
        rowLayoutRow.addFlex(linearLayout, 1.0f, 11, 8);
        rowLayoutRow.addFixed(UI.chevron(this, UI.TEXT_FAINT), 0, 0);
        this.continueCard = rowLayoutRow;
        rowLayoutRow.setVisibility(8);
        return rowLayoutRow;
    }

    public void refreshContinueCard() {
        if (this.continueCard == null) {
            return;
        }
        QuizSessionStore.Summary summary = QuizSessionStore.summary(this);
        if (summary == null) {
            this.continueCard.setVisibility(8);
        } else {
            this.tvContinueSub.setText(sessionScope(summary) + " · 第 " + (summary.index + 1) + " / " + summary.total + " 题 · 已答 " + summary.answered + " 题");
            this.continueCard.setVisibility(0);
        }
    }

    public void resumeLastQuiz() {
        QuizSessionStore.Summary summary = QuizSessionStore.summary(this);
        if (summary == null) {
            refreshContinueCard();
            return;
        }
        Intent intent = new Intent(this, (Class<?>) QuizActivity.class);
        intent.putExtra(QuizActivity.EXTRA_RESUME, true);
        intent.putExtra(QuizActivity.EXTRA_SESSION_ID, summary.sessionId);
        intent.putExtra(EXTRA_MODE, summary.mode);
        intent.putExtra("chapter", summary.chapter);
        intent.putExtra("disease", summary.disease);
        intent.putExtra(EXTRA_TYPE, summary.questionType);
        startActivity(intent);
    }

    private String sessionScope(QuizSessionStore.Summary summary) {
        return "disease".equals(summary.mode) ? summary.disease : "chapter".equals(summary.mode) ? summary.chapter : MODE_TYPE.equals(summary.mode) ? typeLabel(summary.questionType) : MODE_WRONG.equals(summary.mode) ? "错题本" : MODE_FAV.equals(summary.mode) ? "我的收藏" : MODE_CUSTOM.equals(summary.mode) ? "筛选刷题" : "随机刷题";
    }

    public void openTypePicker() {
        ArrayList arrayList = new ArrayList();
        int i = 0;
        while (true) {
            String[] strArr = TYPE_KEYS;
            if (i < strArr.length) {
                arrayList.add(new Sheet.Item(TYPE_ICONS[i], TYPE_COLORS[i], Question.labelOf(TYPE_CODES[i]), TYPE_HINTS[i], QuestionBank.getByType(strArr[i]).size() + " 题"));
                i++;
            } else {
                Sheet.list(this, "选择题型", "八种题型 · 选择后可答题或背题", arrayList, new Sheet.OnPick() {
                    @Override
                    public void onPick(int i2) {
                        MainActivity.this.chooseTypeMode(MainActivity.TYPE_KEYS[i2], MainActivity.TYPE_CODES[i2]);
                    }
                });
                return;
            }
        }
    }

    public void chooseTypeMode(final String str, int i) {
        int size = QuestionBank.getByType(str).size();
        if (size == 0) {
            toast("该题型暂无题目");
            return;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Sheet.Item("答", UI.ACCENT, "开始答题", "作答后查看解析", size + " 题"));
        arrayList.add(new Sheet.Item("背", UI.BLUE, "背题模式", "直接看答案与解析", size + " 题"));
        Sheet.list(this, Question.labelOf(i), size + " 题 · 共两种练习方式", arrayList, new Sheet.OnPick() {
            @Override
            public void onPick(int i2) {
                if (i2 == 0) {
                    MainActivity mainActivity = MainActivity.this;
                    mainActivity.startActivity(QuizActivity.newSessionIntent(mainActivity, MainActivity.MODE_TYPE, null, null, str));
                } else {
                    Intent intent = new Intent(MainActivity.this, (Class<?>) ReviewActivity.class);
                    intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_TYPE);
                    intent.putExtra(MainActivity.EXTRA_TYPE, str);
                    MainActivity.this.startActivity(intent);
                }
            }
        });
    }

    private String typeLabel(String str) {
        int i = 0;
        while (true) {
            String[] strArr = TYPE_KEYS;
            if (i < strArr.length) {
                if (strArr[i].equals(str)) {
                    return Question.labelOf(TYPE_CODES[i]);
                }
                i++;
            } else {
                return "题型专项";
            }
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!Store.hasAgreed(this)) {
            startActivity(new Intent(this, (Class<?>) AgreementActivity.class));
            finish();
            return;
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(UI.BG);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f), UI.dp(this, 32.0f));
        scrollView.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(buildHeader());
        linearLayout.addView(buildStats(), UI.match(this, 12));
        linearLayout.addView(buildContinueCard(), UI.match(this, 12));
        linearLayout.addView(UI.sectionTitle(this, "开始练习"), UI.match(this, 24));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setWeightSum(2.0f);
        linearLayout.addView(linearLayout2, UI.match(this, 12));
        linearLayout2.addView(featureCard("随", UI.ACCENT, "随机刷题", "全部题目 · 随机顺序", null, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity mainActivity = MainActivity.this;
                mainActivity.startActivity(QuizActivity.newSessionIntent(mainActivity, MainActivity.MODE_RANDOM, null, null));
            }
        }), UI.weight(this, 1.0f, 0));
        linearLayout2.addView(featureCard("背", UI.BLUE, "背题模式", "看题看答案 · 快速记忆", new TextView[1], new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.openReviewPicker();
            }
        }), UI.weight(this, 1.0f, 10));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setWeightSum(2.0f);
        linearLayout.addView(linearLayout3, UI.match(this, 10));
        TextView[] textViewArr = new TextView[1];
        linearLayout3.addView(featureCard("错", UI.WRONG, "错题本", "0 题待攻克", textViewArr, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (Store.wrongCount(MainActivity.this) == 0) {
                    MainActivity.this.toast("暂无错题，继续保持！");
                } else {
                    MainActivity mainActivity = MainActivity.this;
                    mainActivity.startActivity(QuizActivity.newSessionIntent(mainActivity, MainActivity.MODE_WRONG, null, null));
                }
            }
        }), UI.weight(this, 1.0f, 0));
        this.tvWrongSub = textViewArr[0];
        TextView[] textViewArr2 = new TextView[1];
        linearLayout3.addView(featureCard("藏", UI.GOLD, "我的收藏", "0 题已收藏", textViewArr2, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (Store.favCount(MainActivity.this) == 0) {
                    MainActivity.this.toast("暂无收藏题目");
                } else {
                    MainActivity mainActivity = MainActivity.this;
                    mainActivity.startActivity(QuizActivity.newSessionIntent(mainActivity, MainActivity.MODE_FAV, null, null));
                }
            }
        }), UI.weight(this, 1.0f, 10));
        this.tvFavSub = textViewArr2[0];
        linearLayout.addView(featureCard("型", UI.BLUE, "按题型刷题", "八种题型 · 专项突破", null, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.openTypePicker();
            }
        }), UI.match(this, 10));
        linearLayout.addView(featureCard("筛", UI.PRIMARY_SOFT, "筛选刷题", "题型 · 分类 · 难度自由组合", null, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.startActivity(new Intent(MainActivity.this, BoardActivity.class));
            }
        }), UI.match(this, 10));
        linearLayout.addView(UI.sectionTitle(this, "章节题库"), UI.match(this, 24));
        linearLayout.addView(buildChapterEntry(), UI.match(this, 12));
        TextView textViewOutlineButton = UI.outlineButton(this, "检查更新", UI.PRIMARY, 14.0f, 14.0f);
        textViewOutlineButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                UpdateManager.checkManual(MainActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        MainActivity.this.refreshUpdateStatus();
                    }
                });
            }
        });
        linearLayout.addView(textViewOutlineButton, UI.match(this, 26));
        linearLayout.addView(buildAutoUpdateRow(), UI.match(this, 10));
        TextView textView = new TextView(this);
        textView.setText("用户协议与免责声明");
        textView.setTextColor(UI.PRIMARY);
        textView.setTextSize(12.5f);
        textView.setGravity(17);
        textView.setPadding(0, UI.dp(this, 14.0f), 0, 0);
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, (Class<?>) AgreementActivity.class);
                intent.putExtra(AgreementActivity.EXTRA_MANDATORY, false);
                MainActivity.this.startActivity(intent);
            }
        });
        linearLayout.addView(textView, UI.match(this, 0));
        TextView textView2 = new TextView(this);
        textView2.setText("清空学习记录");
        textView2.setTextColor(UI.TEXT_FAINT);
        textView2.setTextSize(12.0f);
        textView2.setGravity(17);
        textView2.setPadding(0, UI.dp(this, 14.0f), 0, 0);
        textView2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Sheet.confirm(MainActivity.this, "清空学习记录", "将清除全部答题记录、错题本、收藏及未完成的答题进度，此操作不可恢复。", "确认清空", "取消", new Runnable() {
                    @Override
                    public void run() {
                        Store.clearAll(MainActivity.this);
                        QuizSessionStore.clear(MainActivity.this);
                        MainActivity.this.refreshStats();
                        MainActivity.this.refreshContinueCard();
                        MainActivity.this.toast("学习记录已清空");
                    }
                });
            }
        });
        linearLayout.addView(textView2, UI.match(this, 2));
        setContentView(scrollView);
        refreshStats();
        refreshContinueCard();
        refreshUpdateStatus();
    }

    private View buildAutoUpdateRow() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        UI.styleCard(linearLayout, 14.0f);
        linearLayout.setPadding(UI.dp(this, 16.0f), UI.dp(this, 12.0f), UI.dp(this, 12.0f), UI.dp(this, 12.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        FitTextView fitTextViewBody = UI.body(this, 14.0f, UI.TEXT_DARK);
        fitTextViewBody.setText("自动检查更新");
        linearLayout2.addView(fitTextViewBody, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r1 = new Switch(this);
        r1.setChecked(UpdateManager.isAutoEnabled(this));
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                UpdateManager.setAutoEnabled(MainActivity.this, z);
                MainActivity.this.refreshUpdateStatus();
                if (z) {
                    UpdateManager.checkAuto(MainActivity.this, new Runnable() {
                        @Override
                        public void run() {
                            MainActivity.this.refreshUpdateStatus();
                        }
                    });
                }
            }
        });
        linearLayout2.addView(r1);
        linearLayout.addView(linearLayout2);
        FitTextView fitTextViewBody2 = UI.body(this, 11.5f, UI.TEXT_FAINT);
        this.tvUpdateStatus = fitTextViewBody2;
        fitTextViewBody2.setPadding(0, UI.dp(this, 6.0f), 0, 0);
        linearLayout.addView(this.tvUpdateStatus);
        return linearLayout;
    }

    private LinearLayout buildHeader() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 24.0f, this));
        linearLayout.setPadding(UI.dp(this, 20.0f), UI.dp(this, 22.0f), UI.dp(this, 20.0f), UI.dp(this, 20.0f));
        linearLayout.setElevation(UI.dp(this, 2.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        FitTextView fitTextViewBody = UI.body(this, 26.0f, -1);
        fitTextViewBody.setText("中内蓝本");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(fitTextViewBody, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(UI.pill(this, "v" + BuildConfig.VERSION_NAME, 872415231, -1, 11.5f));
        linearLayout.addView(linearLayout2);
        FitTextView fitTextViewBody2 = UI.body(this, 13.0f, UI.TEXT_ON_PRIMARY);
        fitTextViewBody2.setText("中医内科学 · 章节精练题库");
        fitTextViewBody2.setPadding(0, UI.dp(this, 7.0f), 0, 0);
        linearLayout.addView(fitTextViewBody2);
        int length = 0;
        for (String[] strArr : QuestionBank.SECTIONS) {
            length += strArr.length - 1;
        }
        FitTextView fitTextViewBody3 = UI.body(this, 11.5f, Color.rgb(186, 222, 204));
        fitTextViewBody3.setText(QuestionBank.CHAPTERS.length + " 大类 · " + length + " 病种 · " + QuestionBank.size() + " 题 · 八种题型");
        fitTextViewBody3.setPadding(0, UI.dp(this, 10.0f), 0, 0);
        linearLayout.addView(fitTextViewBody3);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        linearLayout3.setPadding(0, UI.dp(this, 18.0f), 0, 0);
        FitTextView fitTextViewBody4 = UI.body(this, 11.5f, Color.rgb(200, 231, 214));
        this.tvHeaderProgress = fitTextViewBody4;
        linearLayout3.addView(fitTextViewBody4, new LinearLayout.LayoutParams(0, -2, 1.0f));
        FitTextView fitTextViewBody5 = UI.body(this, 11.5f, -1);
        fitTextViewBody5.setText("学习进度");
        fitTextViewBody5.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout3.addView(fitTextViewBody5);
        linearLayout.addView(linearLayout3);
        ProgressBar progressBarProgressOnPrimary = UI.progressOnPrimary(this);
        this.headerProgress = progressBarProgressOnPrimary;
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, UI.dp(this, 6.0f));
        layoutParams.topMargin = UI.dp(this, 8.0f);
        linearLayout.addView(progressBarProgressOnPrimary, layoutParams);
        return linearLayout;
    }

    private LinearLayout buildStats() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        UI.styleCard(linearLayout, 18.0f);
        linearLayout.setPadding(UI.dp(this, 2.0f), UI.dp(this, 16.0f), UI.dp(this, 2.0f), UI.dp(this, 16.0f));
        this.tvDone = statValue(UI.PRIMARY);
        this.tvAccuracy = statValue(UI.ACCENT);
        this.tvCorrect = statValue(UI.CORRECT);
        this.tvAnswer = statValue(UI.BLUE);
        linearLayout.addView(statCell("已做题", this.tvDone), UI.weight(this, 1.0f, 0));
        linearLayout.addView(UI.statDivider(this));
        linearLayout.addView(statCell("正确率", this.tvAccuracy), UI.weight(this, 1.0f, 0));
        linearLayout.addView(UI.statDivider(this));
        linearLayout.addView(statCell("答对", this.tvCorrect), UI.weight(this, 1.0f, 0));
        linearLayout.addView(UI.statDivider(this));
        linearLayout.addView(statCell("作答", this.tvAnswer), UI.weight(this, 1.0f, 0));
        return linearLayout;
    }

    private TextView statValue(int i) {
        FitTextView fitTextViewBody = UI.body(this, 20.0f, i);
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        fitTextViewBody.setGravity(17);
        return fitTextViewBody;
    }

    private LinearLayout statCell(String str, TextView textView) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.addView(textView);
        FitTextView fitTextViewBody = UI.body(this, 11.0f, UI.TEXT_FAINT);
        fitTextViewBody.setText(str);
        fitTextViewBody.setGravity(17);
        fitTextViewBody.setLetterSpacing(0.04f);
        fitTextViewBody.setPadding(0, UI.dp(this, 5.0f), 0, 0);
        linearLayout.addView(fitTextViewBody);
        return linearLayout;
    }

    private LinearLayout featureCard(String str, int i, String str2, String str3, TextView[] textViewArr, View.OnClickListener onClickListener) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(UI.dp(this, 13.0f), UI.dp(this, 15.0f), UI.dp(this, 8.0f), UI.dp(this, 15.0f));
        linearLayout.setBackground(UI.pressable(UI.stroked(-1, UI.HAIRLINE, 1, 18.0f, this), UI.stroked(UI.MINT, UI.ACCENT, 1, 18.0f, this)));
        linearLayout.setElevation(UI.dp(this, 1.0f));
        linearLayout.setClickable(true);
        linearLayout.setOnClickListener(onClickListener);
        linearLayout.addView(UI.softTile(this, str, UI.tint(i, 0.13f), i, 42.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = UI.dp(this, 11.0f);
        FitTextView fitTextViewBody = UI.body(this, 15.0f, UI.TEXT_DARK);
        fitTextViewBody.setText(str2);
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 11.0f, UI.TEXT_FAINT);
        fitTextViewBody2.setText(str3);
        fitTextViewBody2.setPadding(0, UI.dp(this, 4.0f), 0, 0);
        linearLayout2.addView(fitTextViewBody2);
        if (textViewArr != null && textViewArr.length > 0) {
            textViewArr[0] = fitTextViewBody2;
        }
        linearLayout.addView(linearLayout2, layoutParams);
        linearLayout.addView(UI.chevron(this, UI.TEXT_FAINT));
        return linearLayout;
    }

    private LinearLayout buildChapterEntry() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(UI.dp(this, 16.0f), UI.dp(this, 18.0f), UI.dp(this, 14.0f), UI.dp(this, 18.0f));
        linearLayout.setBackground(UI.pressable(UI.gradient(UI.PRIMARY, UI.ACCENT, 18.0f, this), UI.gradient(UI.PRIMARY_DARK, UI.ACCENT_DEEP, 18.0f, this)));
        linearLayout.setElevation(UI.dp(this, 2.0f));
        linearLayout.setClickable(true);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.startActivity(new Intent(MainActivity.this, (Class<?>) ChapterListActivity.class));
            }
        });
        linearLayout.addView(UI.softTile(this, "章", 872415231, -1, 44.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = UI.dp(this, 13.0f);
        FitTextView fitTextViewBody = UI.body(this, 17.0f, -1);
        fitTextViewBody.setText("按病种刷题");
        fitTextViewBody.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(fitTextViewBody);
        FitTextView fitTextViewBody2 = UI.body(this, 11.5f, UI.TEXT_ON_PRIMARY);
        fitTextViewBody2.setText("逐病精练 · 题数与解析一目了然");
        fitTextViewBody2.setPadding(0, UI.dp(this, 4.0f), 0, 0);
        linearLayout2.addView(fitTextViewBody2);
        linearLayout.addView(linearLayout2, layoutParams);
        linearLayout.addView(UI.chevron(this, UI.TEXT_ON_PRIMARY));
        return linearLayout;
    }

    public void openReviewPicker() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Sheet.Item("全", UI.PRIMARY, "全部题目", "顺序背题 · 覆盖全部题型", QuestionBank.size() + " 题"));
        for (String str : QuestionBank.CHAPTERS) {
            arrayList.add(new Sheet.Item(null, 0, str, null, QuestionBank.chapterCount(str) + " 题"));
        }
        arrayList.add(new Sheet.Item("病", UI.ACCENT, "按具体病种背题", "逐个病种突破", QuestionBank.SECTIONS.length + " 大类"));
        arrayList.add(new Sheet.Item("藏", UI.GOLD, "我的收藏", null, Store.favCount(this) + " 题"));
        arrayList.add(new Sheet.Item("错", UI.WRONG, "错题本", null, Store.wrongCount(this) + " 题"));
        final int length = QuestionBank.CHAPTERS.length;
        Sheet.list(this, "选择背题范围", "答案与解析同步展示，可随时选题号跳转", arrayList, new Sheet.OnPick() {
            @Override
            public void onPick(int i) {
                if (i == length + 1) {
                    MainActivity.this.startActivity(new Intent(MainActivity.this, (Class<?>) ChapterListActivity.class));
                    return;
                }
                Intent intent = new Intent(MainActivity.this, (Class<?>) ReviewActivity.class);
                if (i == 0) {
                    intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_ALL);
                } else {
                    int i2 = length;
                    if (i <= i2) {
                        intent.putExtra(MainActivity.EXTRA_MODE, "chapter");
                        intent.putExtra("chapter", QuestionBank.CHAPTERS[i - 1]);
                    } else if (i == i2 + 2) {
                        intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_FAV);
                    } else {
                        intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_WRONG);
                    }
                }
                MainActivity.this.startActivity(intent);
            }
        });
    }

    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }
}
