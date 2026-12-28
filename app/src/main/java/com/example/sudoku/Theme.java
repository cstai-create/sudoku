package com.example.sudoku;

import android.graphics.Color;

/** 几套内置配色，可点击右上角“换肤”循环切换。 */
public class Theme {
    public String name;

    public int headerTop;
    public int headerBottom;

    public int cardBg;        // 卡片底色
    public int cardBorder;    // 卡片描边
    public int cardText;      // 卡片上文字

    public int boardBg;       // 棋盘浅黄底
    public int lineThin;      // 细宫格线
    public int lineThick;     // 3x3 粗线
    public int textGiven;     // 题目数字
    public int textUser;      // 玩家填入数字

    public int hlRow;         // 同行/列/宫浅高亮
    public int hlSame;        // 相同数字高亮
    public int selected;      // 选中格橙色
    public int selectedText;  // 选中格文字
    public int conflict;      // 冲突红

    public static Theme[] all() {
        Theme a = new Theme();
        a.name = "暖阳橙";
        a.headerTop = 0xFF4FB3E8; a.headerBottom = 0xFF2F86C4;
        a.cardBg = 0xFFFFFDF6; a.cardBorder = 0xFFE8963C; a.cardText = 0xFF6B4A22;
        a.boardBg = 0xFFFBF1D4; a.lineThin = 0xFFE8C078; a.lineThick = 0xFFD08A33;
        a.textGiven = 0xFF5A3A1A; a.textUser = 0xFFB25B00;
        a.hlRow = 0xFFF9E7BE; a.hlSame = 0xFFF6D79C;
        a.selected = 0xFFF39C2B; a.selectedText = 0xFFFFFFFF;
        a.conflict = 0xFFE23B3B;

        Theme b = new Theme();
        b.name = "青竹绿";
        b.headerTop = 0xFF4CB8A0; b.headerBottom = 0xFF2F8F7A;
        b.cardBg = 0xFFF8FDF6; b.cardBorder = 0xFF7FB069; b.cardText = 0xFF3E5B33;
        b.boardBg = 0xFFEFF6E4; b.lineThin = 0xFFB8D49A; b.lineThick = 0xFF6FA054;
        b.textGiven = 0xFF33452A; b.textUser = 0xFF2E7D4F;
        b.hlRow = 0xFFE0EFD0; b.hlSame = 0xFFCBE6AE;
        b.selected = 0xFF5FA85C; b.selectedText = 0xFFFFFFFF;
        b.conflict = 0xFFD64545;

        Theme c = new Theme();
        c.name = "夜空蓝";
        c.headerTop = 0xFF5A6B8C; c.headerBottom = 0xFF3A4660;
        c.cardBg = 0xFF2E3547; c.cardBorder = 0xFF8FA0C0; c.cardText = 0xFFE8ECF5;
        c.boardBg = 0xFF3B4358; c.lineThin = 0xFF5C6884; c.lineThick = 0xFF9FB2D8;
        c.textGiven = 0xFFF2F4FA; c.textUser = 0xFF9FD0FF;
        c.hlRow = 0xFF454E66; c.hlSame = 0xFF566480;
        c.selected = 0xFF6E9BFF; c.selectedText = 0xFF1B2233;
        c.conflict = 0xFFFF7A7A;

        return new Theme[]{a, b, c};
    }
}
