package olympus;

import java.awt.*;

/**
 * 深色奥林匹斯主题。
 * 统一管理全局配色、字体常量，方便后期调整主题风格。
 *
 * [v3新增] robeTop(String tier) —— 神明法袍顶部颜色按阶位返回
 */
final class Theme {
    private Theme() {}

    // ---- 背景色 ----
    static final Color NIGHT_TOP = new Color(22, 24, 48);
    static final Color NIGHT_BOT = new Color(10, 12, 26);
    static final Color PANEL_BG   = new Color(24, 28, 52);
    static final Color PANEL_BG2  = new Color(32, 36, 66);
    static final Color CARD_BG    = new Color(36, 40, 72);

    // ---- 功能色 ----
    static final Color GOLD       = new Color(242, 202, 92);
    static final Color GOLD_DEEP  = new Color(190, 150, 50);
    static final Color DIVINE     = new Color(96, 158, 228);    // 神明蓝
    static final Color TITAN_RED  = new Color(212, 82, 82);     // 泰坦红

    // ---- 文字色 ----
    static final Color TEXT       = new Color(236, 238, 248);
    static final Color TEXT_DIM   = new Color(168, 176, 204);

    // ---- 辅助色 ----
    static final Color LINE       = new Color(78, 88, 140);

    // ---- 字体 ----
    /** 微软雅黑字体（Windows 系统自带，含中文字形，跨平台兼容性好） */
    static Font yaHei(int style, float size) {
        return new Font("Microsoft YaHei", style, (int) size);
    }

    // ---- 按阶位取色 ----
    static Color tierColor(String tier) {
        switch (tier) {
            case "高阶": return GOLD;
            case "中阶": return DIVINE;
            default:     return new Color(120, 200, 130);   // 低阶：翠绿
        }
    }

    static Color tierBg(String tier) {
        switch (tier) {
            case "高阶": return new Color(58, 46, 18);
            case "中阶": return new Color(28, 42, 70);
            default:     return new Color(22, 46, 28);
        }
    }

    // [v3新增]
    /** 神明法袍顶部颜色（按阶位变化，让不同等级神明视觉上可区分） */
    static Color robeTop(String tier) {
        switch (tier) {
            case "高阶": return new Color(80, 120, 210);    // 亮金蓝
            case "中阶": return new Color(70, 112, 192);    // 天蓝
            default:     return new Color(80, 155, 135);    // 翠绿
        }
    }
}
