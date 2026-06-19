package olympus;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Swing / Java2D 通用绘图辅助函数。
 *
 * [v3新增] lerp(Color, Color, float) —— 颜色线性插值
 */
final class UI {
    private UI() {}

    /** 水平居中绘制字符串（cx 为水平中点，baselineY 为基线纵坐标） */
    static void centerH(Graphics2D g, String s, float cx, float baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2f, baselineY);
    }

    /** 令表格前 ncols 列内容居中显示 */
    static void centerColumns(JTable table, int ncols) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.CENTER);
        for (int c = 0; c < ncols; c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(r);
        }
    }

    /** 根据 HP 百分比返回绿 / 黄 / 红配色（用于血条） */
    static Color hpColor(int hp, int max) {
        double ratio = max <= 0 ? 0 : (double) hp / max;
        if (ratio > 0.5)  return new Color(80, 200, 110);
        if (ratio > 0.2)  return new Color(230, 180, 60);
        return new Color(220, 70, 70);
    }

    // [v3新增]
    /** 两个 Color 之间的线性插值（对 RGBA 各分量按 t 插值） */
    static Color lerp(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
            (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
            (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
            (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t)
        );
    }
}
