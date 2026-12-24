package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * 答题卡筛选页：参照市面刷题 App 的「筛选 + 题号网格」结构。
 *
 * 可作为全题库筛选入口，也可限定到某一章 / 某一病种（章节页与病种页直接进入本页）。
 * 斩题 / 难度 / 模式 / 乱序为单选，题型 / 分类为多选并集，不同行之间取交集，筛选实时生效。
 * 点击题号即按当前筛选结果与顺序进入练习或背题会话。
 */
public class BoardActivity extends Activity {

    private static final String EXTRA_CHAPTER = "board_chapter";
    private static final String EXTRA_DISEASE = "board_disease";

    private static final String MODE_PRACTICE = "practice";
    private static final String MODE_REVIEW = "review";

    private static final String[] TYPE_KEYS = {Question.SINGLE, Question.MULTI, Question.JUDGE,
            Question.BLANK, Question.TERM, Question.SHORT, Question.ESSAY, Question.CASE};
    private static final String[] CAT_KEYS = {BoardFilter.CAT_UNANSWERED, BoardFilter.CAT_WRONG,
            BoardFilter.CAT_FAV, BoardFilter.CAT_ANSWERED};
    private static final String[] CAT_LABELS = {"未做的", "做错的", "收藏的", "已做的"};
    private static final List<String> CAT_KEY_LIST = java.util.Arrays.asList(CAT_KEYS);

    private String chapter;
    private String disease;
    private List<Question> scopeQuestions = new ArrayList<>();
    private final List<String> availableTypes = new ArrayList<>();
    private final List<Integer> availableDiffs = new ArrayList<>();

    private final Set<String> selectedTypes = new LinkedHashSet<>();
    private final Set<String> selectedCats = new LinkedHashSet<>();
    private int difficulty = -1;
    private int masteredFilter = BoardFilter.MASTER_ALL;
    private String mode = MODE_PRACTICE;
    private boolean shuffle = false;
    private long shuffleSeed = 0L;

    private List<Question> current = new ArrayList<>();
    private GridView grid;
    private TextView statsText;
    private LinearLayout emptyBox;
    private TextView heroCount;
    private BoardAdapter adapter;
    private int cellPx;

    private final List<TextView> masterChips = new ArrayList<>();
    private final List<TextView> diffChips = new ArrayList<>();
    private TextView typeAllChip;
    private final List<TextView> typeOptionChips = new ArrayList<>();
    private TextView catAllChip;
    private final List<TextView> catOptionChips = new ArrayList<>();
    private final List<TextView> modeChips = new ArrayList<>();
    private final List<TextView> shuffleChips = new ArrayList<>();

    /** 建立进入答题卡的 Intent；chapter / disease 传 null 表示全题库。 */
    public static Intent intent(Context context, String chapter, String disease) {
        Intent intent = new Intent(context, BoardActivity.class);
        if (chapter != null) {
            intent.putExtra(EXTRA_CHAPTER, chapter);
        }
        if (disease != null) {
            intent.putExtra(EXTRA_DISEASE, disease);
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.chapter = getIntent().getStringExtra(EXTRA_CHAPTER);
        this.disease = getIntent().getStringExtra(EXTRA_DISEASE);
        resolveScope();
        restoreFilterState(bundle);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(UI.BG);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UI.dp(this, 14.0f), UI.dp(this, 12.0f), UI.dp(this, 14.0f), UI.dp(this, 16.0f));

        root.addView(buildHeader());
        root.addView(buildHero(), UI.match(this, 12));
        root.addView(buildFilterCard(), UI.match(this, 12));
        root.addView(buildLegend(), UI.match(this, 10));
        root.addView(buildGrid(), UI.match(this, 6));
        root.addView(buildEmptyBox());

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        page.addView(buildStatsBar());
        scrollView.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(page);
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuild();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList("board_types", new ArrayList<>(selectedTypes));
        outState.putStringArrayList("board_cats", new ArrayList<>(selectedCats));
        outState.putInt("board_diff", difficulty);
        outState.putInt("board_master", masteredFilter);
        outState.putString("board_mode", mode);
        outState.putBoolean("board_shuffle", shuffle);
        outState.putLong("board_seed", shuffleSeed);
    }

    /** 恢复筛选条件，保证返回本页或页面重建后仍停留在同一组筛选结果。 */
    private void restoreFilterState(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        ArrayList<String> types = bundle.getStringArrayList("board_types");
        if (types != null) {
            selectedTypes.addAll(types);
        }
        ArrayList<String> cats = bundle.getStringArrayList("board_cats");
        if (cats != null) {
            selectedCats.addAll(cats);
        }
        difficulty = bundle.getInt("board_diff", -1);
        masteredFilter = bundle.getInt("board_master", BoardFilter.MASTER_ALL);
        String savedMode = bundle.getString("board_mode", MODE_PRACTICE);
        mode = MODE_REVIEW.equals(savedMode) ? MODE_REVIEW : MODE_PRACTICE;
        shuffle = bundle.getBoolean("board_shuffle", false);
        shuffleSeed = bundle.getLong("board_seed", 0L);
    }

    // ---------- 范围 ----------

    private void resolveScope() {
        if (this.disease != null && !this.disease.isEmpty()) {
            this.scopeQuestions = new ArrayList<>(QuestionBank.getByDisease(this.disease));
        } else if (this.chapter != null && !this.chapter.isEmpty()) {
            this.scopeQuestions = new ArrayList<>(QuestionBank.getByChapter(this.chapter));
        } else {
            this.scopeQuestions = new ArrayList<>(QuestionBank.getAll());
        }
        // 只列出当前范围内实际存在的题型与难度，避免空选项
        Set<String> typesInScope = new LinkedHashSet<>();
        boolean[] diffSeen = new boolean[6];
        for (Question q : this.scopeQuestions) {
            typesInScope.add(q.type);
            if (q.difficulty >= 1 && q.difficulty <= 5) {
                diffSeen[q.difficulty] = true;
            }
        }
        this.availableTypes.clear();
        for (String key : TYPE_KEYS) {
            if (typesInScope.contains(key)) {
                this.availableTypes.add(key);
            }
        }
        this.availableDiffs.clear();
        for (int d = 1; d <= 5; d++) {
            if (diffSeen[d]) {
                this.availableDiffs.add(d);
            }
        }
    }

    private String scopeTitle() {
        if (this.disease != null && !this.disease.isEmpty()) {
            return this.disease;
        }
        if (this.chapter != null && !this.chapter.isEmpty()) {
            return this.chapter;
        }
        return "筛选刷题";
    }

    private String scopeSubtitle() {
        int total = this.scopeQuestions.size();
        if (this.disease != null && !this.disease.isEmpty()) {
            return "本病种 " + total + " 题 · " + this.availableTypes.size() + " 种题型，点题号开始刷题";
        }
        int diseases = 0;
        Set<String> seen = new LinkedHashSet<>();
        for (Question q : this.scopeQuestions) {
            if (seen.add(q.disease)) {
                diseases++;
            }
        }
        if (this.chapter != null && !this.chapter.isEmpty()) {
            return "本章 " + total + " 题 · " + diseases + " 个病种，点题号开始刷题";
        }
        return "全题库 " + total + " 题 · " + diseases + " 个病种，点题号开始刷题";
    }

    // ---------- 区块 ----------

    private LinearLayout buildHeader() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 24.0f, this));
        card.setPadding(UI.dp(this, 18.0f), UI.dp(this, 16.0f), UI.dp(this, 18.0f), UI.dp(this, 16.0f));
        card.setElevation(UI.dp(this, 2.0f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(-1);
        back.setTextSize(28.0f);
        back.setPadding(UI.dp(this, 2.0f), 0, UI.dp(this, 8.0f), 0);
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(back);

        TextView title = UI.body(this, 21.0f, -1);
        title.setText(scopeTitle());
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));

        TextView redo = new TextView(this);
        redo.setText("重做");
        redo.setTextColor(-1);
        redo.setTextSize(12.5f);
        redo.setTypeface(Typeface.DEFAULT_BOLD);
        redo.setGravity(17);
        redo.setPadding(UI.dp(this, 14.0f), UI.dp(this, 6.0f), UI.dp(this, 14.0f), UI.dp(this, 6.0f));
        redo.setMinHeight(UI.dp(this, 36.0f));
        redo.setBackground(UI.pressable(
                UI.stroked(Color.argb(40, 255, 255, 255), Color.argb(150, 255, 255, 255), 1, 99.0f, this),
                UI.stroked(Color.argb(80, 255, 255, 255), Color.argb(220, 255, 255, 255), 1, 99.0f, this)));
        redo.setClickable(true);
        redo.setFocusable(true);
        redo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRedo();
            }
        });
        LinearLayout.LayoutParams redoLp = new LinearLayout.LayoutParams(-2, -2);
        redoLp.leftMargin = UI.dp(this, 8.0f);
        row.addView(redo, redoLp);
        card.addView(row);

        TextView sub = UI.body(this, 12.5f, UI.TEXT_ON_PRIMARY);
        sub.setText(scopeSubtitle());
        sub.setPadding(UI.dp(this, 2.0f), UI.dp(this, 7.0f), 0, 0);
        card.addView(sub);
        return card;
    }

    private LinearLayout buildHero() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(16);
        UI.styleCard(card, 18.0f);
        card.setPadding(UI.dp(this, 14.0f), UI.dp(this, 13.0f), UI.dp(this, 14.0f), UI.dp(this, 13.0f));

        card.addView(UI.softTile(this, "卡", UI.tint(UI.ACCENT, 0.14f), UI.ACCENT_DEEP, 36.0f));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        textsLp.leftMargin = UI.dp(this, 12.0f);
        TextView title = UI.body(this, 16.5f, UI.TEXT_DARK);
        title.setText("答题卡");
        title.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(title);
        TextView sub = UI.body(this, 11.5f, UI.TEXT_FAINT);
        sub.setText("斩题、题型、分类、难度可叠加筛选");
        sub.setPadding(0, UI.dp(this, 3.0f), 0, 0);
        texts.addView(sub);
        card.addView(texts, textsLp);

        heroCount = UI.pill(this, "", UI.MINT, UI.PRIMARY, 12.0f);
        heroCount.setPadding(UI.dp(this, 11.0f), UI.dp(this, 6.0f), UI.dp(this, 11.0f), UI.dp(this, 6.0f));
        card.addView(heroCount);
        return card;
    }

    private LinearLayout buildFilterCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(card, 18.0f);
        card.setPadding(UI.dp(this, 16.0f), UI.dp(this, 8.0f), UI.dp(this, 16.0f), UI.dp(this, 10.0f));

        card.addView(buildMasterRow());
        if (!this.availableDiffs.isEmpty()) {
            card.addView(buildDiffRow());
        }
        card.addView(buildTypeRow());
        card.addView(buildCatRow());
        card.addView(buildModeRow());
        card.addView(buildShuffleRow());
        return card;
    }

    private LinearLayout labeledRow(String label) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, UI.dp(this, 8.0f), 0, UI.dp(this, 4.0f));
        TextView rowTitle = UI.body(this, 13.0f, UI.TEXT_SUB);
        rowTitle.setText(label);
        rowTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(UI.dp(this, 44.0f), -2);
        titleLp.gravity = 16;
        row.addView(rowTitle, titleLp);
        return row;
    }

    private FlowLayout newChipFlow() {
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));
        return chips;
    }

    private LinearLayout buildMasterRow() {
        LinearLayout row = labeledRow("斩题");
        FlowLayout chips = newChipFlow();
        String[] labels = {"全部", "未斩的", "已斩的"};
        final int[] values = {BoardFilter.MASTER_ALL, BoardFilter.MASTER_NO, BoardFilter.MASTER_YES};
        for (int i = 0; i < labels.length; i++) {
            final int value = values[i];
            TextView chip = chip(labels[i]);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    masteredFilter = value;
                    rebuild();
                }
            });
            masterChips.add(chip);
            chips.addView(chip);
        }
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildDiffRow() {
        LinearLayout row = labeledRow("难度");
        FlowLayout chips = newChipFlow();
        TextView all = chip("全部");
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                difficulty = -1;
                rebuild();
            }
        });
        diffChips.add(all);
        chips.addView(all);
        for (int i = 0; i < availableDiffs.size(); i++) {
            final int value = availableDiffs.get(i);
            TextView c = chip(value + " 星");
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    difficulty = value;
                    rebuild();
                }
            });
            diffChips.add(c);
            chips.addView(c);
        }
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildTypeRow() {
        LinearLayout row = labeledRow("题型");
        FlowLayout chips = newChipFlow();

        typeAllChip = chip("全部");
        typeAllChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTypes.clear();
                rebuild();
            }
        });
        chips.addView(typeAllChip);

        for (int i = 0; i < availableTypes.size(); i++) {
            final String key = availableTypes.get(i);
            TextView option = chip(typeLabel(key));
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (selectedTypes.contains(key)) {
                        selectedTypes.remove(key);
                    } else {
                        selectedTypes.add(key);
                    }
                    rebuild();
                }
            });
            typeOptionChips.add(option);
            chips.addView(option);
        }
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildCatRow() {
        LinearLayout row = labeledRow("分类");
        FlowLayout chips = newChipFlow();

        catAllChip = chip("全部");
        catAllChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedCats.clear();
                rebuild();
            }
        });
        chips.addView(catAllChip);

        for (int i = 0; i < CAT_KEYS.length; i++) {
            final String key = CAT_KEYS[i];
            TextView option = chip(CAT_LABELS[i]);
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (selectedCats.contains(key)) {
                        selectedCats.remove(key);
                    } else {
                        selectedCats.add(key);
                    }
                    rebuild();
                }
            });
            catOptionChips.add(option);
            chips.addView(option);
        }
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildModeRow() {
        LinearLayout row = labeledRow("模式");
        FlowLayout chips = newChipFlow();
        modeChips.add(chips.addChip("练习模式", false));
        modeChips.add(chips.addChip("背题模式", false));
        modeChips.get(0).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_PRACTICE;
                rebuild();
            }
        });
        modeChips.get(1).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_REVIEW;
                rebuild();
            }
        });
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildShuffleRow() {
        LinearLayout row = labeledRow("乱序");
        FlowLayout chips = newChipFlow();
        shuffleChips.add(chips.addChip("关闭乱序", false));
        shuffleChips.add(chips.addChip("题号随机", false));
        shuffleChips.get(0).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shuffle = false;
                rebuild();
            }
        });
        shuffleChips.get(1).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shuffle = true;
                shuffleSeed = System.nanoTime();
                rebuild();
            }
        });
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private TextView chip(String text) {
        TextView v = UI.filterChip(this, text, false);
        renderChip(v, false);
        return v;
    }

    private void renderChip(TextView chip, boolean on) {
        if (on) {
            chip.setTextColor(-1);
            chip.setBackground(UI.pressable(UI.rounded(UI.ACCENT, 99.0f, this),
                    UI.rounded(UI.ACCENT_DEEP, 99.0f, this)));
        } else {
            chip.setTextColor(UI.TEXT_SUB);
            chip.setBackground(UI.pressable(UI.rounded(UI.SURFACE_MUTED, 99.0f, this),
                    UI.rounded(UI.MINT, 99.0f, this)));
        }
    }

    private LinearLayout buildLegend() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);
        row.setPadding(UI.dp(this, 4.0f), 0, 0, 0);
        row.addView(legendDot(UI.CORRECT, "答对"));
        row.addView(legendDot(UI.WRONG, "答错"));
        row.addView(legendDot(0, "未答"));
        return row;
    }

    private LinearLayout legendDot(int color, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);
        View dot = new View(this);
        if (color == 0) {
            dot.setBackground(UI.stroked(UI.SURFACE_MUTED, UI.HAIRLINE, 1, 5.0f, this));
        } else {
            dot.setBackground(UI.rounded(color, 5.0f, this));
        }
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(UI.dp(this, 9.0f), UI.dp(this, 9.0f));
        dotLp.rightMargin = UI.dp(this, 6.0f);
        row.addView(dot, dotLp);
        TextView text = UI.body(this, 11.5f, UI.TEXT_FAINT);
        text.setText(label);
        row.addView(text);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-2, -2);
        rowLp.rightMargin = UI.dp(this, 16.0f);
        row.setLayoutParams(rowLp);
        return row;
    }

    private GridView buildGrid() {
        // 按屏宽核算圆形题号直径，窄屏也不会挤出列外
        int available = getResources().getDisplayMetrics().widthPixels
                - UI.dp(this, 28.0f) - UI.dp(this, 8.0f) - UI.dp(this, 50.0f);
        cellPx = Math.min(UI.dp(this, 44.0f), Math.max(UI.dp(this, 32.0f), available / 6));
        grid = new GridView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            }
        };
        grid.setNumColumns(6);
        grid.setStretchMode(2);
        grid.setVerticalSpacing(UI.dp(this, 12.0f));
        grid.setHorizontalSpacing(UI.dp(this, 10.0f));
        grid.setPadding(UI.dp(this, 4.0f), UI.dp(this, 8.0f), UI.dp(this, 4.0f), UI.dp(this, 6.0f));
        grid.setSelector(new ColorDrawable(0));
        adapter = new BoardAdapter();
        grid.setAdapter(adapter);
        return grid;
    }

    private LinearLayout buildEmptyBox() {
        emptyBox = new LinearLayout(this);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(17);
        emptyBox.setPadding(UI.dp(this, 16.0f), UI.dp(this, 28.0f), UI.dp(this, 16.0f), UI.dp(this, 28.0f));
        TextView emptyText = UI.body(this, 14.0f, UI.TEXT_SUB);
        emptyText.setText("当前筛选条件下暂无题目");
        emptyBox.addView(emptyText);
        TextView clear = chip("清空筛选");
        clear.setClickable(true);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTypes.clear();
                selectedCats.clear();
                difficulty = -1;
                masteredFilter = BoardFilter.MASTER_ALL;
                mode = MODE_PRACTICE;
                shuffle = false;
                rebuild();
            }
        });
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(-2, -2);
        clearLp.topMargin = UI.dp(this, 14.0f);
        emptyBox.addView(clear, clearLp);
        emptyBox.setVisibility(View.GONE);
        return emptyBox;
    }

    private LinearLayout buildStatsBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(-1);
        bar.setPadding(UI.dp(this, 16.0f), UI.dp(this, 10.0f), UI.dp(this, 16.0f), UI.dp(this, 10.0f));
        bar.setElevation(UI.dp(this, 2.0f));
        statsText = UI.body(this, 12.5f, UI.TEXT_BODY);
        statsText.setGravity(16);
        bar.addView(statsText);
        return bar;
    }

    // ---------- 数据与刷新 ----------

    private void rebuild() {
        renderMaster();
        renderDiff();
        renderMulti(typeAllChip, typeOptionChips, selectedTypes, availableTypes);
        renderMulti(catAllChip, catOptionChips, selectedCats, CAT_KEY_LIST);
        renderSingle(modeChips, MODE_REVIEW.equals(mode) ? 1 : 0);
        renderSingle(shuffleChips, shuffle ? 1 : 0);

        BoardFilter filter = new BoardFilter(selectedTypes, selectedCats, difficulty, masteredFilter);
        Set<String> done = Store.getDoneSet(this);
        Set<String> wrong = Store.getWrongSet(this);
        Set<String> fav = Store.getFavSet(this);
        Set<String> mastered = Store.getMasteredSet(this);
        List<Question> list = BoardFilter.apply(scopeQuestions, filter, done, wrong, fav, mastered);
        if (shuffle) {
            list = new ArrayList<>(list);
            Collections.shuffle(list, new Random(shuffleSeed));
        }
        current = list;
        BoardFilter.Stats stats = BoardFilter.stats(current, done, wrong);

        if (heroCount != null) {
            heroCount.setText("共 " + stats.total + " 题");
        }
        adapter.notifyDataSetChanged();
        grid.setVisibility(stats.total == 0 ? View.GONE : View.VISIBLE);
        emptyBox.setVisibility(stats.total == 0 ? View.VISIBLE : View.GONE);
        renderStats(stats);
    }

    private void renderStats(BoardFilter.Stats stats) {
        String acc = String.format(Locale.getDefault(), "%.1f%%", stats.accuracy());
        String full = "已做题正确率" + acc + "，题量" + stats.total + "题，答" + stats.answered
                + "道，对" + stats.correct + "题，错" + stats.wrong + "题";
        SpannableString ss = new SpannableString(full);
        int start = full.indexOf(acc);
        if (start >= 0) {
            int end = start + acc.length();
            ss.setSpan(new ForegroundColorSpan(UI.CORRECT), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        statsText.setText(ss);
    }

    private void renderMaster() {
        int active = 0;
        if (masteredFilter == BoardFilter.MASTER_NO) {
            active = 1;
        } else if (masteredFilter == BoardFilter.MASTER_YES) {
            active = 2;
        }
        renderSingle(masterChips, active);
    }

    private void renderDiff() {
        int active = 0;
        if (difficulty >= 0) {
            int idx = availableDiffs.indexOf(difficulty);
            if (idx >= 0) {
                active = idx + 1;
            }
        }
        renderSingle(diffChips, active);
    }

    private void renderMulti(TextView allChip, List<TextView> options, Set<String> selected, List<String> keys) {
        renderChip(allChip, selected.isEmpty());
        for (int i = 0; i < options.size(); i++) {
            renderChip(options.get(i), selected.contains(keys.get(i)));
        }
    }

    private void renderSingle(List<TextView> chips, int active) {
        for (int i = 0; i < chips.size(); i++) {
            renderChip(chips.get(i), i == active);
        }
    }

    private static String typeLabel(String typeKey) {
        return Question.labelOf(Question.codeOf(typeKey));
    }

    private void confirmRedo() {
        if (current == null || current.isEmpty()) {
            return;
        }
        final int[] ids = new int[current.size()];
        boolean hasRecord = false;
        Set<String> done = Store.getDoneSet(this);
        for (int i = 0; i < current.size(); i++) {
            ids[i] = current.get(i).id;
            if (done.contains(String.valueOf(ids[i]))) {
                hasRecord = true;
            }
        }
        if (!hasRecord) {
            toast("当前筛选结果暂无作答记录");
            return;
        }
        Sheet.confirm(this, "重做", "将清空当前筛选结果（" + current.size() + "题）的作答记录，是否继续？",
                "确认重做", "取消", new Runnable() {
                    @Override
                    public void run() {
                        Store.resetAnswers(BoardActivity.this, ids);
                        rebuild();
                        toast("已重置 " + ids.length + " 题的作答记录");
                    }
                });
    }

    private void launch(int position) {
        if (current.isEmpty()) {
            return;
        }
        int[] ids = new int[current.size()];
        for (int i = 0; i < current.size(); i++) {
            ids[i] = current.get(i).id;
        }
        Intent intent;
        if (MODE_REVIEW.equals(mode)) {
            intent = new Intent(this, ReviewActivity.class);
            intent.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_CUSTOM);
        } else {
            intent = QuizActivity.newSessionIntent(this, MainActivity.MODE_CUSTOM, null, null, null);
        }
        intent.putExtra(MainActivity.EXTRA_IDS, ids);
        intent.putExtra(MainActivity.EXTRA_START, position);
        startActivity(intent);
    }

    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }

    // ---------- 网格适配器 ----------

    private final class BoardAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return current.size();
        }

        @Override
        public Object getItem(int position) {
            return current.get(position);
        }

        @Override
        public long getItemId(int position) {
            return current.get(position).id;
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            FrameLayout root;
            TextView cell;
            if (convertView instanceof FrameLayout && convertView.getTag() instanceof CellHolder) {
                root = (FrameLayout) convertView;
                cell = ((CellHolder) convertView.getTag()).number;
            } else {
                root = new FrameLayout(BoardActivity.this);
                root.setLayoutParams(new AbsListView.LayoutParams(-1, cellPx));
                cell = new TextView(BoardActivity.this);
                cell.setGravity(17);
                cell.setTextSize(14.0f);
                cell.setTypeface(Typeface.DEFAULT_BOLD);
                FrameLayout.LayoutParams cellLp = new FrameLayout.LayoutParams(cellPx, cellPx);
                cellLp.gravity = Gravity.CENTER;
                root.addView(cell, cellLp);
                root.setTag(new CellHolder(cell));
            }
            final int pos = position;
            root.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launch(pos);
                }
            });
            Question q = current.get(position);
            cell.setText(String.valueOf(position + 1));
            boolean done = Store.isDone(BoardActivity.this, q.id);
            boolean wrong = Store.isWrong(BoardActivity.this, q.id);
            if (done && wrong) {
                cell.setBackground(UI.rounded(UI.WRONG, 99.0f, BoardActivity.this));
                cell.setTextColor(-1);
            } else if (done) {
                cell.setBackground(UI.rounded(UI.CORRECT, 99.0f, BoardActivity.this));
                cell.setTextColor(-1);
            } else {
                cell.setBackground(UI.rounded(UI.SURFACE_MUTED, 99.0f, BoardActivity.this));
                cell.setTextColor(UI.TEXT_SUB);
            }
            return root;
        }
    }

    private static final class CellHolder {
        final TextView number;

        CellHolder(TextView number) {
            this.number = number;
        }
    }

    // ---------- 可换行布局 ----------

    private static final class FlowLayout extends LinearLayout {
        private int spacing;
        private int lineSpacing;

        FlowLayout(android.content.Context context) {
            super(context);
            setOrientation(HORIZONTAL);
        }

        void setSpacing(int i) {
            this.spacing = i;
        }

        void setLineSpacing(int i) {
            this.lineSpacing = i;
        }

        TextView addChip(String text, boolean on) {
            TextView chip = UI.filterChip(getContext(), text, on);
            addView(chip);
            return chip;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int widthSize = MeasureSpec.getSize(widthMeasureSpec);
            int width = widthSize - getPaddingLeft() - getPaddingRight();
            int x = 0;
            int lineHeight = 0;
            int totalHeight = getPaddingTop();
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                measureChild(child, widthMeasureSpec, heightMeasureSpec);
                int w = child.getMeasuredWidth();
                int h = child.getMeasuredHeight();
                if (x > 0 && x + w > width) {
                    x = 0;
                    totalHeight += lineHeight + lineSpacing;
                    lineHeight = 0;
                }
                x += w + spacing;
                lineHeight = Math.max(lineHeight, h);
            }
            totalHeight += lineHeight + getPaddingBottom();
            setMeasuredDimension(widthSize, totalHeight);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int rightEdge = r - l - getPaddingRight();
            int x = getPaddingLeft();
            int y = getPaddingTop();
            int lineHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                int w = child.getMeasuredWidth();
                int h = child.getMeasuredHeight();
                if (x > getPaddingLeft() && x + w > rightEdge) {
                    x = getPaddingLeft();
                    y += lineHeight + lineSpacing;
                    lineHeight = 0;
                }
                child.layout(x, y, x + w, y + h);
                x += w + spacing;
                lineHeight = Math.max(lineHeight, h);
            }
        }
    }
}