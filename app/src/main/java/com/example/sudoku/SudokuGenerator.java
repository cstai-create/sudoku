package com.example.sudoku;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 数独生成器：
 * 1) 回溯随机生成完整终盘；
 * 2) 随机挖空，并用“解计数器”保证剩余盘面仍具有唯一解。
 * 高难度 = 目标提示数约 26 个（可调 22~30，越小越难、生成越慢）。
 */
public class SudokuGenerator {

    private static final int ALL = 0x1FF; // 1~9 全置位
    private static final Random rnd = new Random();

    public static final class Result {
        public final int[][] puzzle;
        public final int[][] solution;
        public Result(int[][] p, int[][] s) { puzzle = p; solution = s; }
    }

    public static Result generate(int targetGivens) {
        int[][] full = new int[9][9];
        solveFill(full);                 // 终盘
        int[][] puzzle = dig(full, targetGivens);
        return new Result(puzzle, full);
    }

    /** 随机回溯填满终盘 */
    private static boolean solveFill(int[][] b) {
        int best = -1, bestMask = 0, bestCnt = 10;
        for (int i = 0; i < 81; i++) {
            int r = i / 9, c = i % 9;
            if (b[r][c] != 0) continue;
            int m = candidates(b, r, c);
            int n = Integer.bitCount(m);
            if (n == 0) return false;
            if (n < bestCnt) { bestCnt = n; best = i; bestMask = m; if (n == 1) break; }
        }
        if (best < 0) return true;
        int r = best / 9, c = best % 9;
        List<Integer> list = maskToList(bestMask);
        Collections.shuffle(list, rnd);
        for (int v : list) {
            b[r][c] = v;
            if (solveFill(b)) return true;
            b[r][c] = 0;
        }
        return false;
    }

    /** 挖空：随机顺序尝试移除数字，移除后仍唯一解才真正挖掉 */
    private static int[][] dig(int[][] full, int targetGivens) {
        int[][] p = copy(full);
        int givens = 81;
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < 81; i++) idx.add(i);
        Collections.shuffle(idx, rnd);
        for (int i : idx) {
            if (givens <= targetGivens) break;
            int r = i / 9, c = i % 9;
            if (p[r][c] == 0) continue;
            int v = p[r][c];
            p[r][c] = 0;
            if (isUnique(p)) {
                givens--;
            } else {
                p[r][c] = v; // 会破坏唯一解，回填
            }
        }
        return p;
    }

    /** 解数量是否恰好为 1（上限 2 提前终止） */
    private static boolean isUnique(int[][] b) {
        int[][] g = copy(b);
        int[] cnt = {0};
        dfs(g, cnt, 2);
        return cnt[0] == 1;
    }

    private static void dfs(int[][] g, int[] cnt, int limit) {
        if (cnt[0] >= limit) return;
        int best = -1, bestMask = 0, bestCnt = 10;
        for (int i = 0; i < 81; i++) {
            int r = i / 9, c = i % 9;
            if (g[r][c] != 0) continue;
            int m = candidates(g, r, c);
            int n = Integer.bitCount(m);
            if (n == 0) return;          // 死路
            if (n < bestCnt) { bestCnt = n; best = i; bestMask = m; if (n == 1) break; }
        }
        if (best < 0) { cnt[0]++; return; }
        int r = best / 9, c = best % 9;
        int mm = bestMask;
        while (mm != 0) {
            int bit = mm & -mm; mm -= bit;
            g[r][c] = Integer.numberOfTrailingZeros(bit) + 1;
            dfs(g, cnt, limit);
            g[r][c] = 0;
            if (cnt[0] >= limit) return;
        }
    }

    private static int candidates(int[][] b, int r, int c) {
        int used = 0;
        for (int i = 0; i < 9; i++) {
            int v1 = b[r][i]; if (v1 != 0) used |= 1 << (v1 - 1);
            int v2 = b[i][c]; if (v2 != 0) used |= 1 << (v2 - 1);
        }
        int br = r / 3 * 3, bc = c / 3 * 3;
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) {
                int v = b[br + i][bc + j];
                if (v != 0) used |= 1 << (v - 1);
            }
        return ALL & ~used;
    }

    private static List<Integer> maskToList(int m) {
        List<Integer> l = new ArrayList<>();
        while (m != 0) {
            int bit = m & -m; m -= bit;
            l.add(Integer.numberOfTrailingZeros(bit) + 1);
        }
        return l;
    }

    private static int[][] copy(int[][] b) {
        int[][] r = new int[9][9];
        for (int i = 0; i < 9; i++) System.arraycopy(b[i], 0, r[i], 0, 9);
        return r;
    }
}
