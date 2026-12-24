package com.zhongnei.lanben;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 答题卡筛选页：参照刷题 App 的「筛选 + 题号网格」主页结构。
 * 题型 / 分类多选并集，难度 / 模式 / 乱序单选；不同行之间取交集；筛选实时生效。
 * 点击题号即按当前筛选集合进入练习或背题会话。
 */
public class BoardActivity extends Activity {

    private static final String MODE_PRACTICE = "practice";
    private static final String MODE_REVIEW = "review";

    private static final String[] TYPE_KEYS = {Question.SINGLE, Question.MULTI, Question.JUDGE,
            Question.BLANK, Question.TERM, Question.SHORT, Question.ESSAY, Question.CASE};
    private static final int[] TYPE_CODES = {0, 1, 2, 3, 4, 5, 6, 7};
    private static final String[] CAT_KEYS = {BoardFilter.CAT_UNANSWERED, BoardFilter.CAT_WRONG,
            BoardFilter.CAT_FAV, BoardFilter.CAT_ANSWERED};
    private static final String[] CAT_LABELS = {"未做", "做错", "收藏", "已做"};

    private final Set<String> selectedTypes = new LinkedHashSet<>();
    private final Set<String> selectedCats = new LinkedHashSet<>();
    private int difficulty = -1;
    private String mode = MODE_PRACTICE;
    private boolean shuffle = false;

    private List<Question> current = new ArrayList<>();
    private GridView grid;
    private TextView statsText;
    private LinearLayout emptyBox;
    private TextView heroCount;
    private BoardAdapter adapter;

    private TextView typeAllChip;
    private TextView catAllChip;
    private final List<TextView> typeOptionChips = new ArrayList<>();
    private final List<TextView> catOptionChips = new ArrayList<>();
    private final List<TextView> diffChips = new ArrayList<>();
    private final List<TextView> modeChips = new ArrayList<>();
    private final List<TextView> shuffleChips = new ArrayList<>();

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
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
        root.addView(buildLegend(), UI.match(this, 12));
        root.addView(buildGrid(), UI.match(this, 8));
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

    // ---------- 区块 ----------

    private LinearLayout buildHeader() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UI.gradient(UI.PRIMARY, UI.ACCENT, 24.0f, this));
        card.setPadding(UI.dp(this, 18.0f), UI.dp(this, 18.0f), UI.dp(this, 18.0f), UI.dp(this, 18.0f));
        card.setElevation(UI.dp(this, 2.0f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(-1);
        back.setTextSize(28.0f);
        back.setPadding(UI.dp(this, 2.0f), 0, UI.dp(this, 10.0f), 0);
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(back);

        TextView title = UI.body(this, 21.0f, -1);
        title.setText("题库筛选");
        title.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));

        heroCount = UI.pill(this, QuestionBank.size() + " 题", 872415231, -1, 11.5f);
        row.addView(heroCount);
        card.addView(row);

        TextView sub = UI.body(this, 12.5f, UI.TEXT_ON_PRIMARY);
        sub.setText("按题型与作答状态自由组合，点题号即可进入");
        sub.setPadding(UI.dp(this, 2.0f), UI.dp(this, 7.0f), 0, 0);
        card.addView(sub);
        return card;
    }

    private LinearLayout buildHero() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        UI.styleCard(card, 18.0f);
        card.setPadding(UI.dp(this, 16.0f), UI.dp(this, 16.0f), UI.dp(this, 16.0f), UI.dp(this, 16.0f));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setBackground(UI.gradient(UI.ACCENT, UI.PRIMARY_SOFT, 16.0f, this));
        left.setPadding(UI.dp(this, 16.0f), UI.dp(this, 14.0f), UI.dp(this, 16.0f), UI.dp(this, 14.0f));
        TextView boardTitle = UI.body(this, 17.0f, -1);
        boardTitle.setText("答题卡");
        boardTitle.setTypeface(Typeface.DEFAULT_BOLD);
        left.addView(boardTitle);
        TextView boardSub = UI.body(this, 11.5f, UI.TEXT_ON_PRIMARY);
        boardSub.setText("逐题回顾");
        boardSub.setPadding(0, UI.dp(this, 4.0f), 0, 0);
        left.addView(boardSub);
        card.addView(left, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        rightLp.leftMargin = UI.dp(this, 14.0f);
        TextView rt = UI.body(this, 16.0f, UI.TEXT_DARK);
        rt.setText("组合刷题");
        rt.setTypeface(Typeface.DEFAULT_BOLD);
        right.addView(rt);
        TextView rs = UI.body(this, 12.0f, UI.TEXT_SUB);
        rs.setText("题型、分类、难度可叠加；练习 / 背题随心切换");
        rs.setPadding(0, UI.dp(this, 5.0f), 0, 0);
        right.addView(rs);
        card.addView(right, rightLp);
        return card;
    }

    private LinearLayout buildFilterCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        UI.styleCard(card, 18.0f);
        card.setPadding(UI.dp(this, 16.0f), UI.dp(this, 12.0f), UI.dp(this, 16.0f), UI.dp(this, 14.0f));

        card.addView(buildTypeRow());
        card.addView(buildCatRow());
        card.addView(buildDiffRow());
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

    private LinearLayout buildTypeRow() {
        LinearLayout row = labeledRow("题型");
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));

        typeAllChip = chip("全部", false);
        typeAllChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTypes.clear();
                rebuild();
            }
        });
        chips.addView(typeAllChip);

        for (int i = 0; i < TYPE_KEYS.length; i++) {
            final String key = TYPE_KEYS[i];
            TextView option = chip(Question.labelOf(TYPE_CODES[i]), false);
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
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));

        catAllChip = chip("全部", false);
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
            TextView option = chip(CAT_LABELS[i], false);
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

    private LinearLayout buildDiffRow() {
        LinearLayout row = labeledRow("难度");
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));
        diffChips.add(chips.addChip("全部", false));
        diffChips.add(chips.addChip("1 星", false));
        diffChips.add(chips.addChip("2 星", false));
        diffChips.add(chips.addChip("3 星", false));
        for (int i = 0; i < diffChips.size(); i++) {
            final int value = i - 1;
            diffChips.get(i).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    difficulty = value;
                    rebuild();
                }
            });
        }
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private LinearLayout buildModeRow() {
        LinearLayout row = labeledRow("模式");
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));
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
        FlowLayout chips = new FlowLayout(this);
        chips.setSpacing(UI.dp(this, 8.0f));
        chips.setLineSpacing(UI.dp(this, 8.0f));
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
                rebuild();
            }
        });
        row.addView(chips, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private TextView chip(String text, boolean on) {
        TextView v = UI.filterChip(this, text, on);
        renderChip(v, on);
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
        row.addView(legendDot(-1, "未答"));
        return row;
    }

    private LinearLayout legendDot(int color, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);
        View dot = new View(this);
        if (color == -1) {
            dot.setBackground(UI.stroked(-1, UI.HAIRLINE, 1, 5.0f, this));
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
        grid.setPadding(UI.dp(this, 4.0f), UI.dp(this, 10.0f), UI.dp(this, 4.0f), UI.dp(this, 6.0f));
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
        TextView clear = chip("清空筛选", false);
        clear.setClickable(true);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTypes.clear();
                selectedCats.clear();
                difficulty = -1;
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
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(16);
        bar.setBackgroundColor(-1);
        bar.setPadding(UI.dp(this, 16.0f), UI.dp(this, 12.0f), UI.dp(this, 16.0f), UI.dp(this, 12.0f));
        bar.setElevation(UI.dp(this, 2.0f));
        statsText = UI.body(this, 12.5f, UI.TEXT_BODY);
        statsText.setGravity(16);
        bar.addView(statsText);
        return bar;
    }

    // ---------- 数据与刷新 ----------

    private void rebuild() {
        renderMulti(typeAllChip, typeOptionChips, selectedTypes, TYPE_KEYS);
        renderMulti(catAllChip, catOptionChips, selectedCats, CAT_KEYS);
        renderSingle(diffChips, difficulty + 1);
        renderSingle(modeChips, MODE_REVIEW.equals(mode) ? 1 : 0);
        renderSingle(shuffleChips, shuffle ? 1 : 0);

        BoardFilter filter = new BoardFilter(selectedTypes, selectedCats, difficulty);
        Set<String> done = Store.getDoneSet(this);
        Set<String> wrong = Store.getWrongSet(this);
        Set<String> fav = Store.getFavSet(this);
        current = BoardFilter.apply(QuestionBank.getAll(), filter, done, wrong, fav);
        BoardFilter.Stats stats = BoardFilter.stats(current, done, wrong);

        if (heroCount != null) {
            heroCount.setText(stats.total + " 题");
        }
        adapter.notifyDataSetChanged();
        grid.setVisibility(stats.total == 0 ? View.GONE : View.VISIBLE);
        emptyBox.setVisibility(stats.total == 0 ? View.VISIBLE : View.GONE);

        String accuracy = String.format(Locale.getDefault(), "%.1f", stats.accuracy());
        statsText.setText("已做题正确率 " + accuracy + "%  ·  题量 " + stats.total
                + "  ·  答 " + stats.answered + "  ·  对 " + stats.correct + "  ·  错 " + stats.wrong);
    }

    private void renderMulti(TextView allChip, List<TextView> options, Set<String> selected, String[] keys) {
        renderChip(allChip, selected.isEmpty());
        for (int i = 0; i < options.size(); i++) {
            renderChip(options.get(i), selected.contains(keys[i]));
        }
    }

    private void renderSingle(List<TextView> chips, int active) {
        for (int i = 0; i < chips.size(); i++) {
            renderChip(chips.get(i), i == active);
        }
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
        intent.putExtra(MainActivity.EXTRA_SHUFFLE, shuffle);
        intent.putExtra(MainActivity.EXTRA_START, position);
        startActivity(intent);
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
            TextView cell;
            if (convertView instanceof TextView) {
                cell = (TextView) convertView;
            } else {
                cell = new TextView(BoardActivity.this);
                cell.setGravity(17);
                cell.setTextSize(14.0f);
                cell.setTypeface(Typeface.DEFAULT_BOLD);
                int size = UI.dp(BoardActivity.this, 44.0f);
                cell.setLayoutParams(new AbsListView.LayoutParams(size, size));
                cell.setClickable(true);
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        launch(position);
                    }
                });
            }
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
                cell.setBackground(UI.stroked(-1, UI.HAIRLINE, 1, 99.0f, BoardActivity.this));
                cell.setTextColor(UI.PRIMARY);
            }
            return cell;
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
            int width = MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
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
            setMeasuredDimension(widthMeasureSpec, totalHeight);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int width = r - l - getPaddingLeft() - getPaddingRight();
            int x = getPaddingLeft();
            int y = getPaddingTop();
            int lineHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                int w = child.getMeasuredWidth();
                int h = child.getMeasuredHeight();
                if (x > getPaddingLeft() && x + w > width) {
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
