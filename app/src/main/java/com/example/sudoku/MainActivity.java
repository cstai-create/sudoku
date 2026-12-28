package com.example.sudoku;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 单机数独主界面：UI 全部代码构建，参考“经典数独游戏”截图风格。 */
public class MainActivity extends android.app.Activity implements Game.Listener {

    private static final String PREF = "sudoku_pref";
    private static final String KEY_THEME = "theme_idx";
    private static final int GIVENS_HARD = 26; // 高难度目标提示数（越小越难）

    private Theme[] themes = Theme.all();
    private int themeIdx = 0;

    private Game game;
    private SudokuView board;

    private TextView timerText, diffText, errText, noteLabel, noteSwitch, hintBtn;
    private TextView[] numKeys = new TextView[10];
    private View pauseMask;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastTick = 0L;
    private boolean paused = false;
    private boolean generating = false;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            if (!paused && game != null && !game.isFinished()) {
                game.addElapsed(now - lastTick);
                updateTimer();
            }
            lastTick = now;
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        themeIdx = getSharedPreferences(PREF, MODE_PRIVATE).getInt(KEY_THEME, 0);
        if (themeIdx < 0 || themeIdx >= themes.length) themeIdx = 0;

        buildLayout();
        newGame(GIVENS_HARD);
        lastTick = System.currentTimeMillis();
        handler.postDelayed(tick, 1000);
    }

    // ---------------- UI 构建 ----------------

    private void buildLayout() {
        Theme t = themes[themeIdx];

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF6E9CF);
        int pad = dp(12);

        // 顶部蓝色标题栏
        FrameLayout header = new FrameLayout(this);
        GradientDrawable hg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.headerTop, t.headerBottom});
        header.setBackground(hg);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(74)));

        TextView back = txt("←", 30, Color.WHITE);
        back.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("退出游戏")
                    .setMessage("确定要退出本局吗？")
                    .setPositiveButton("退出", (d, w) -> finish())
                    .setNegativeButton("继续玩", null)
                    .show();
        });
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.START | Gravity.CENTER_VERTICAL);
        bl.leftMargin = dp(6);
        header.addView(back, bl);

        TextView title = txt("经典数独游戏", 30, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        tl.leftMargin = dp(24);
        header.addView(title, tl);

        TextView skin = txt("👕", 22, Color.WHITE);
        skin.setOnClickListener(v -> cycleTheme());
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.END | Gravity.CENTER_VERTICAL);
        sl.rightMargin = dp(52);
        header.addView(skin, sl);

        TextView settings = txt("⚙", 22, Color.WHITE);
        settings.setOnClickListener(v -> showSettings());
        FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.END | Gravity.CENTER_VERTICAL);
        gl.rightMargin = dp(8);
        header.addView(settings, gl);

        // 中部滚动容器
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        sv.addView(body, new android.widget.ScrollView.LayoutParams(-1, -2));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // 白色圆角卡片
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cg = new GradientDrawable();
        cg.setColor(t.cardBg);
        cg.setCornerRadius(dp(18));
        cg.setStroke(dp(3), t.cardBorder);
        card.setBackground(cg);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.setMargins(pad, pad, pad, pad);
        body.addView(card, cl);

        // 卡片内第一行：暂停 / 计时 / 换肤+设置提示（与截图对应位置留 icon 区）
        LinearLayout row1 = hRow();
        card.addView(row1, new LinearLayout.LayoutParams(-1, -2));

        TextView pauseBtn = txt("❚❚", 18, Color.WHITE);
        GradientDrawable pg = new GradientDrawable();
        pg.setColor(t.selected);
        pg.setCornerRadius(dp(8));
        pauseBtn.setBackground(pg);
        pauseBtn.setGravity(Gravity.CENTER);
        row1.addView(pauseBtn, new LinearLayout.LayoutParams(dp(44), dp(36)));
        pauseBtn.setOnClickListener(v -> togglePause());

        timerText = txt("00:00", 22, t.cardText);
        timerText.setGravity(Gravity.CENTER);
        row1.addView(timerText, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView dummyRight = txt("★ ⚙", 18, t.cardBorder);
        dummyRight.setGravity(Gravity.CENTER);
        row1.addView(dummyRight, new LinearLayout.LayoutParams(dp(88), dp(36)));

        // 卡片内第二行：难度 / 错误计数
        LinearLayout row2 = hRow();
        row2.setPadding(dp(8), dp(2), dp(8), dp(6));
        card.addView(row2, new LinearLayout.LayoutParams(-1, -2));

        diffText = txt("困难", 20, t.cardText);
        row2.addView(diffText, new LinearLayout.LayoutParams(0, -2, 1f));

        errText = txt("错误：0/" + Game.MAX_ERRORS, 18, t.cardText);
        errText.setGravity(Gravity.CENTER);
        row2.addView(errText, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView blank = txt("", 16, t.cardText);
        row2.addView(blank, new LinearLayout.LayoutParams(0, -2, 1f));

        // 棋盘
        board = new SudokuView(this);
        board.setTheme(t);
        int side = getResources().getDisplayMetrics().widthPixels - pad * 2 - dp(24);
        LinearLayout.LayoutParams bl2 = new LinearLayout.LayoutParams(side, side);
        bl2.gravity = Gravity.CENTER_HORIZONTAL;
        bl2.bottomMargin = dp(10);
        card.addView(board, bl2);

        // 工具行：擦除 / 撤回 / 笔记开关 / 提示
        LinearLayout tools = hRow();
        tools.setPadding(dp(6), dp(4), dp(6), dp(8));
        card.addView(tools, new LinearLayout.LayoutParams(-1, -2));

        addTool(tools, "⌫", "擦除", v -> game.erase());
        addTool(tools, "↺", "撤回", v -> game.undo());
        addToolNote(tools);
        hintBtn = addTool(tools, "💡", "提示 3", v -> game.hint());

        // 底部数字键盘（1-9 半透明大键）
        LinearLayout keys = hRow();
        keys.setPadding(dp(4), dp(10), dp(4), dp(18));
        root.addView(keys, new LinearLayout.LayoutParams(-1, -2));

        for (int n = 1; n <= 9; n++) {
            TextView k = txt(String.valueOf(n), 34, withAlpha(t.textGiven, 0.62f));
            k.setGravity(Gravity.CENTER);
            int num = n;
            k.setOnClickListener(v -> game.input(num));
            numKeys[n] = k;
            keys.addView(k, new LinearLayout.LayoutParams(0, dp(64), 1f));
        }

        // 暂停遮罩
        pauseMask = new View(this);
        pauseMask.setBackgroundColor(0xD8F6E9CF);
        TextView pauseLabel = txt("已暂停 · 点击继续", 24, t.cardText);
        FrameLayout mask = new FrameLayout(this);
        mask.addView(pauseMask, new FrameLayout.LayoutParams(-1, -1));
        mask.addView(pauseLabel, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        mask.setVisibility(View.GONE);
        mask.setOnClickListener(v -> togglePause());
        pauseMask = mask;

        FrameLayout content = new FrameLayout(this);
        content.addView(root, new FrameLayout.LayoutParams(-1, -1));
        content.addView(mask, new FrameLayout.LayoutParams(-1, -1));

        setContentView(content);
    }

    private LinearLayout hRow() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private TextView txt(String s, int sp, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private void addTool(LinearLayout parent, String icon, String label, View.OnClickListener act) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView b = txt(icon, 26, 0xFF6E5A44);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF7B6B58);
        g.setCornerRadius(dp(10));
        b.setBackground(g);
        b.setTextColor(Color.WHITE);
        box.addView(b, new LinearLayout.LayoutParams(dp(54), dp(54)));
        TextView l = txt(label, 14, 0xFF9A7B52);
        box.addView(l, new LinearLayout.LayoutParams(-2, -2));
        box.setOnClickListener(act);
        parent.addView(box, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private void addToolNote(LinearLayout parent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView b = txt("✎", 24, Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF8A5A2B);
        g.setCornerRadius(dp(10));
        b.setBackground(g);
        box.addView(b, new LinearLayout.LayoutParams(dp(54), dp(54)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        noteLabel = txt("笔记 ", 14, 0xFF9A7B52);
        row.addView(noteLabel, new LinearLayout.LayoutParams(-2, -2));
        noteSwitch = txt("关", 13, Color.WHITE);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(0xFF9AA0A6);
        sg.setCornerRadius(dp(9));
        noteSwitch.setBackground(sg);
        noteSwitch.setPadding(dp(10), dp(2), dp(10), dp(2));
        row.addView(noteSwitch, new LinearLayout.LayoutParams(-2, -2));

        box.addView(row, new LinearLayout.LayoutParams(-2, -2));
        box.setOnClickListener(v -> {
            if (game == null) return;
            game.setNoteMode(!game.isNoteMode());
        });
        parent.addView(box, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    // ---------------- 游戏流程 ----------------

    private void newGame(int givens) {
        if (generating) return;
        generating = true;
        diffText.setText("困难 · 生成中…");
        new Thread(() -> {
            SudokuGenerator.Result r = SudokuGenerator.generate(givens);
            runOnUiThread(() -> {
                generating = false;
                game = new Game(r.puzzle, r.solution);
                game.setListener(this);
                board.setGame(game);
                game.select(4, 4);
                onChanged();
                diffText.setText("困难");
            });
        }).start();
    }

    private void updateTimer() {
        long s = game == null ? 0 : game.elapsed() / 1000;
        timerText.setText(String.format("%02d:%02d", s / 60, s % 60));
    }

    private void togglePause() {
        if (game == null || game.isFinished()) return;
        paused = !paused;
        pauseMask.setVisibility(paused ? View.VISIBLE : View.GONE);
        lastTick = System.currentTimeMillis();
    }

    private void cycleTheme() {
        themeIdx = (themeIdx + 1) % themes.length;
        getSharedPreferences(PREF, MODE_PRIVATE).edit().putInt(KEY_THEME, themeIdx).apply();
        Toast.makeText(this, "主题：" + themes[themeIdx].name, Toast.LENGTH_SHORT).show();
        recreate();
    }

    private void showSettings() {
        String[] items = {"重新开始（困难）", "新局（降低提示数，更难）", "显示规则说明"};
        new AlertDialog.Builder(this)
                .setTitle("设置")
                .setItems(items, (d, which) -> {
                    if (which == 0) newGame(GIVENS_HARD);
                    else if (which == 1) newGame(24);
                    else showHelp();
                })
                .show();
    }

    private void showHelp() {
        new AlertDialog.Builder(this)
                .setTitle("玩法说明")
                .setMessage("· 每行、每列、每个 3x3 宫都须填入 1-9，且不重复。
"
                        + "· 深色数字为题目，浅色数字为你填入。
"
                        + "· 填错累计 " + Game.MAX_ERRORS + " 次本局失败；可用“提示”(" + Game.MAX_HINTS + " 次)。
"
                        + "· 开启“笔记”后点数字可记录候选数。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private void endDialog(String title, String msg) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("再来一局", (d, w) -> newGame(GIVENS_HARD))
                .setNegativeButton("退出", (d, w) -> finish())
                .show();
    }

    // ---------------- Game.Listener ----------------

    @Override public void onChanged() {
        if (game == null) return;
        board.invalidate();
        updateTimer();
        errText.setText("错误：" + game.errors() + "/" + Game.MAX_ERRORS);
        TextView hintLabel = (TextView) ((ViewGroup) hintBtn.getParent()).getChildAt(1);
        hintLabel.setText("提示 " + game.hintsLeft());

        boolean note = game.isNoteMode();
        noteLabel.setText(note ? "笔记 " : "笔记 ");
        noteSwitch.setText(note ? "开" : "关");
        GradientDrawable sg = (GradientDrawable) noteSwitch.getBackground();
        sg.setColor(note ? 0xFF3E7C4F : 0xFF9AA0A6);

        // 数字键置灰
        for (int n = 1; n <= 9; n++) {
            boolean full = game.countOf(n) >= 9;
            numKeys[n].setAlpha(full ? 0.18f : 1f);
            numKeys[n].setEnabled(!full);
        }
    }

    @Override public void onMistake(int errors, int maxErrors) {
        Toast.makeText(this, "填错了 " + errors + "/" + maxErrors, Toast.LENGTH_SHORT).show();
    }

    @Override public void onLose() {
        paused = true;
        endDialog("挑战失败", "错误次数已达上限，再接再厉！");
    }

    @Override public void onWin(long elapsedMillis) {
        long s = elapsedMillis / 1000;
        paused = true;
        endDialog("🎉 恭喜通关",
                "难度：困难
用时：" + String.format("%02d:%02d", s / 60, s % 60)
                        + "
错误：" + game.errors() + " 次");
    }

    // ---------------- 生命周期 ----------------

    @Override protected void onPause() {
        super.onPause();
        paused = true;
        pauseMask.setVisibility(View.VISIBLE);
    }

    @Override protected void onResume() {
        super.onResume();
        lastTick = System.currentTimeMillis();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private static int withAlpha(int color, float a) {
        int alpha = Math.round(Color.alpha(color) * a);
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}
