package com.example.sudoku;

import java.util.ArrayDeque;
import java.util.Deque;

/** 数独对局状态与规则（单机、内存中运行，无存档依赖）。 */
public class Game {

    public interface Listener {
        void onChanged();
        void onMistake(int errors, int maxErrors);
        void onLose();
        void onWin(long elapsedMillis);
    }

    public static final int MAX_ERRORS = 3;
    public static final int MAX_HINTS = 3;

    private int[][] puzzle;    // 题目（0 为空）
    private int[][] solution;  // 唯一解
    private int[][] grid;      // 当前盘面
    private int[][] notes;     // 笔记 bitmask，1<<0 表示数字1
    private boolean[][] given; // 是否题目固定

    private int errors;
    private int hintsLeft = MAX_HINTS;
    private boolean noteMode;
    private int selR = -1, selC = -1;
    private long elapsed;      // 毫秒
    private boolean finished;

    private Deque<int[]> undo = new ArrayDeque<>(); // {r,c,prevVal,prevNotes}
    private Listener listener;

    public Game(int[][] puzzle, int[][] solution) {
        this.puzzle = puzzle;
        this.solution = solution;
        grid = new int[9][9];
        notes = new int[9][9];
        given = new boolean[9][9];
        for (int r = 0; r < 9; r++)
            for (int c = 0; c < 9; c++) {
                grid[r][c] = puzzle[r][c];
                given[r][c] = puzzle[r][c] != 0;
            }
    }

    public void setListener(Listener l) { listener = l; }

    // ---------- 选择 ----------
    public void select(int r, int c) { selR = r; selC = c; fire(); }
    public int selRow() { return selR; }
    public int selCol() { return selC; }
    public boolean hasSelection() { return selR >= 0; }

    // ---------- 输入 ----------
    public void input(int num) { // num: 1~9
        if (finished || selR < 0) return;
        if (given[selR][selC]) return;

        if (noteMode) {
            if (grid[selR][selC] != 0) return; // 已有数字不记笔记
            pushUndo(selR, selC);
            notes[selR][selC] ^= (1 << (num - 1));
            fire();
            return;
        }

        if (grid[selR][selC] == num) return;
        pushUndo(selR, selC);
        grid[selR][selC] = num;
        notes[selR][selC] = 0;
        clearPeerNotes(selR, selC, num);

        if (num == solution[selR][selC]) {
            fire();
            checkWin();
        } else {
            errors++;
            if (listener != null) listener.onMistake(errors, MAX_ERRORS);
            if (errors >= MAX_ERRORS) {
                finished = true;
                if (listener != null) listener.onLose();
            }
            fire();
        }
    }

    public void erase() {
        if (finished || selR < 0) return;
        if (given[selR][selC]) return;
        if (grid[selR][selC] == 0 && notes[selR][selC] == 0) return;
        pushUndo(selR, selC);
        grid[selR][selC] = 0;
        notes[selR][selC] = 0;
        fire();
    }

    public void undo() {
        if (finished || undo.isEmpty()) return;
        int[] s = undo.pop();
        grid[s[0]][s[1]] = s[2];
        notes[s[0]][s[1]] = s[3];
        fire();
    }

    public void hint() {
        if (finished || selR < 0 || hintsLeft <= 0) return;
        if (given[selR][selC]) return;
        if (grid[selR][selC] == solution[selR][selC] && grid[selR][selC] != 0) return;
        pushUndo(selR, selC);
        grid[selR][selC] = solution[selR][selC];
        notes[selR][selC] = 0;
        hintsLeft--;
        clearPeerNotes(selR, selC, grid[selR][selC]);
        fire();
        checkWin();
    }

    private void clearPeerNotes(int r, int c, int num) {
        int bit = 1 << (num - 1);
        for (int i = 0; i < 9; i++) {
            notes[r][i] &= ~bit;
            notes[i][c] &= ~bit;
        }
        int br = r / 3 * 3, bc = c / 3 * 3;
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                notes[br + i][bc + j] &= ~bit;
    }

    private void pushUndo(int r, int c) {
        undo.push(new int[]{r, c, grid[r][c], notes[r][c]});
    }

    private void checkWin() {
        for (int r = 0; r < 9; r++)
            for (int c = 0; c < 9; c++)
                if (grid[r][c] != solution[r][c]) return;
        finished = true;
        if (listener != null) listener.onWin(elapsed);
    }

    private void fire() { if (listener != null) listener.onChanged(); }

    // ---------- 状态读取 ----------
    public int valueAt(int r, int c) { return grid[r][c]; }
    public boolean isGiven(int r, int c) { return given[r][c]; }
    public int notesAt(int r, int c) { return notes[r][c]; }
    public boolean isNoteMode() { return noteMode; }
    public void setNoteMode(boolean on) { noteMode = on; fire(); }
    public int errors() { return errors; }
    public int hintsLeft() { return hintsLeft; }
    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean isFinished() { return finished; }
    public int countOf(int num) {
        int n = 0;
        for (int r = 0; r < 9; r++)
            for (int c = 0; c < 9; c++)
                if (grid[r][c] == num) n++;
        return n;
    }

    /** 该格是否与行/列/宫内其它格冲突 */
    public boolean isConflict(int r, int c) {
        int v = grid[r][c];
        if (v == 0) return false;
        for (int i = 0; i < 9; i++) {
            if (i != c && grid[r][i] == v) return true;
            if (i != r && grid[i][c] == v) return true;
        }
        int br = r / 3 * 3, bc = c / 3 * 3;
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) {
                int rr = br + i, cc = bc + j;
                if ((rr != r || cc != c) && grid[rr][cc] == v) return true;
            }
        return false;
    }

    // ---------- 计时 ----------
    public void addElapsed(long ms) { if (!finished) elapsed += ms; }
    public long elapsed() { return elapsed; }
    public void forceFinish() { finished = true; }
}
