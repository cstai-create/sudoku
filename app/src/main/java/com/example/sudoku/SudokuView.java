package com.example.sudoku;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

/** 自绘 9x9 棋盘：浅黄底、橙色宫格线、行列/同数/选中高亮、冲突标红、笔记小字。 */
public class SudokuView extends View {

    public interface OnCellTapListener { void onCellTap(int r, int c); }

    private Game game;
    private Theme theme;
    private OnCellTapListener tapListener;

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thin = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint note = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float cell;

    public SudokuView(Context ctx) { super(ctx); init(); }
    public SudokuView(Context ctx, AttributeSet a) { super(ctx, a); init(); }
    public SudokuView(Context ctx, AttributeSet a, int d) { super(ctx, a, d); init(); }

    private void init() {
        thin.setStyle(Paint.Style.STROKE);
        thick.setStyle(Paint.Style.STROKE);
        txt.setTextAlign(Paint.Align.CENTER);
        note.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
    }

    public void setGame(Game g) { game = g; invalidate(); }
    public void setTheme(Theme t) { theme = t; invalidate(); }
    public void setOnCellTapListener(OnCellTapListener l) { tapListener = l; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int size = Math.min(MeasureSpec.getSize(wSpec), MeasureSpec.getSize(hSpec));
        if (MeasureSpec.getMode(wSpec) == MeasureSpec.UNSPECIFIED
                || MeasureSpec.getMode(hSpec) == MeasureSpec.UNSPECIFIED) {
            size = Math.min(getResources().getDisplayMetrics().widthPixels, 900);
        }
        int m = resolveSize(size, wSpec);
        setMeasuredDimension(m, m); // 正方形
    }

    @Override
    protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        if (theme == null) return;
        float side = Math.min(getWidth(), getHeight());
        float ox = (getWidth() - side) / 2f;
        float oy = (getHeight() - side) / 2f;
        cell = side / 9f;

        // 底色
        bg.setStyle(Paint.Style.FILL);
        bg.setColor(theme.boardBg);
        cv.drawRect(ox, oy, ox + side, oy + side, bg);

        int sr = game == null ? -1 : game.selRow();
        int sc = game == null ? -1 : game.selCol();
        int selVal = (sr >= 0) ? game.valueAt(sr, sc) : 0;

        // 高亮：行/列/宫 -> 同数 -> 选中
        if (game != null && sr >= 0) {
            bg.setColor(theme.hlRow);
            for (int i = 0; i < 9; i++) {
                fillCell(cv, ox, oy, sr, i, bg);
                fillCell(cv, ox, oy, i, sc, bg);
            }
            int br = sr / 3 * 3, bc = sc / 3 * 3;
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 3; j++)
                    fillCell(cv, ox, oy, br + i, bc + j, bg);

            if (selVal != 0) {
                bg.setColor(theme.hlSame);
                for (int r = 0; r < 9; r++)
                    for (int c = 0; c < 9; c++)
                        if (game.valueAt(r, c) == selVal)
                            fillCell(cv, ox, oy, r, c, bg);
            }

            bg.setColor(theme.selected);
            fillCell(cv, ox, oy, sr, sc, bg);
        }

        // 网格线
        thin.setStrokeWidth(Math.max(1f, cell * 0.02f));
        thin.setColor(theme.lineThin);
        thick.setStrokeWidth(Math.max(2f, cell * 0.045f));
        thick.setColor(theme.lineThick);

        for (int i = 0; i <= 9; i++) {
            float p = i * cell;
            Paint use = (i % 3 == 0) ? thick : thin;
            cv.drawLine(ox + p, oy, ox + p, oy + side, use);
            cv.drawLine(ox, oy + p, ox + side, oy + p, use);
        }

        // 外框
        cv.drawRect(ox, oy, ox + side, oy + side, thick);

        // 数字与笔记
        if (game != null) {
            for (int r = 0; r < 9; r++) {
                for (int c = 0; c < 9; c++) {
                    int v = game.valueAt(r, c);
                    float cx = ox + c * cell + cell / 2f;
                    float cy = oy + r * cell + cell / 2f;

                    if (v != 0) {
                        boolean selected = (r == sr && c == sc);
                        boolean conflict = game.isConflict(r, c);
                        txt.setColor(conflict ? theme.conflict
                                : selected ? theme.selectedText
                                : game.isGiven(r, c) ? theme.textGiven
                                : theme.textUser);
                        txt.setTextSize(TypedValue.COMPLEX_UNIT_PX, cell * 0.62f);
                        txt.setFakeBoldText(conflict || selected);
                        cv.drawText(String.valueOf(v), cx, cy + txt.getTextSize() * 0.36f, txt);
                    } else {
                        int mask = game.notesAt(r, c);
                        if (mask != 0) {
                            note.setColor(theme.textUser);
                            note.setTextSize(TypedValue.COMPLEX_UNIT_PX, cell * 0.24f);
                            float sub = cell / 3f;
                            for (int n = 1; n <= 9; n++) {
                                if ((mask & (1 << (n - 1))) == 0) continue;
                                int idx = n - 1;
                                float nx = ox + c * cell + (idx % 3) * sub + sub / 2f;
                                float ny = oy + r * cell + (idx / 3) * sub + sub / 2f;
                                cv.drawText(String.valueOf(n), nx, ny + note.getTextSize() * 0.36f, note);
                            }
                        }
                    }
                }
            }
        }
    }

    private void fillCell(Canvas cv, float ox, float oy, int r, int c, Paint p) {
        cv.drawRect(ox + c * cell, oy + r * cell,
                ox + (c + 1) * cell, oy + (r + 1) * cell, p);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_DOWN) return true;
        if (game == null) return true;
        float side = Math.min(getWidth(), getHeight());
        float ox = (getWidth() - side) / 2f;
        float oy = (getHeight() - side) / 2f;
        float x = e.getX() - ox, y = e.getY() - oy;
        if (x < 0 || y < 0 || x >= side || y >= side) return true;
        int c = (int) (x / cell);
        int r = (int) (y / cell);
        if (r >= 0 && r < 9 && c >= 0 && c < 9) {
            game.select(r, c);
            if (tapListener != null) tapListener.onCellTap(r, c);
            invalidate();
        }
        return true;
    }
}
