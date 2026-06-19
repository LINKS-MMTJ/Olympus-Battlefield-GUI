package olympus;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/**
 * 自绘导航图标与表格图标。
 * 所有图标均为 Java2D 基本图形组合，无需外部图片素材。
 */
final class Icons {
    private Icons() {}

    /** 名册图标：三条横线 */
    static void roster(Graphics2D g, float x, float y, float s, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            float yy = y - s / 2f + i * s / 2f;
            g.draw(new Line2D.Float(x - s / 2f, yy, x + s / 2f, yy));
        }
    }

    /** 战斗图标：交叉双剑（X 形） */
    static void battle(Graphics2D g, float x, float y, float s, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(x - s / 2f, y - s / 2f, x + s / 2f, y + s / 2f));
        g.draw(new Line2D.Float(x + s / 2f, y - s / 2f, x - s / 2f, y + s / 2f));
    }

    /** 战利品图标：菱形 + 中竖线 */
    static void loot(Graphics2D g, float x, float y, float s, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2f));
        Path2D diamond = new Path2D.Float();
        diamond.moveTo(x,          y - s / 2f);
        diamond.lineTo(x + s / 2f, y);
        diamond.lineTo(x,          y + s / 2f);
        diamond.lineTo(x - s / 2f, y);
        diamond.closePath();
        g.draw(diamond);
        g.draw(new Line2D.Float(x, y - s / 2f, x, y + s / 2f));
    }

    /** 战绩图标：奖杯（圆角矩形 + 双耳 + 横杠） */
    static void archive(Graphics2D g, float x, float y, float s, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // 杯体
        g.draw(new RoundRectangle2D.Float(
            x - s / 2f, y - s / 2f, s, s * 0.7f, 4, 4));
        // 左耳
        g.draw(new Line2D.Float(
            x - s / 4f, y - s / 2f,
            x - s / 4f, y - s / 2f - s * 0.18f));
        // 右耳
        g.draw(new Line2D.Float(
            x + s / 4f, y - s / 2f,
            x + s / 4f, y - s / 2f - s * 0.18f));
        // 横杠
        g.draw(new Line2D.Float(
            x - s / 4f, y - s / 2f - s * 0.18f,
            x + s / 4f, y - s / 2f - s * 0.18f));
    }

    /** 生成宝石图标 ImageIcon（用于战利品表格） */
    static ImageIcon gemIcon(Color c) {
        int sz = 22;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(sz / 2f, sz / 2f);
        // 主色 + 半透明阴影层，增强立体感
        loot(g, 0, 0, 14, c);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 90));
        loot(g, 0, 0, 14, c);
        g.dispose();
        return new ImageIcon(img);
    }

    /** 生成奖牌图标 ImageIcon（用于战绩表格第一行） */
    static ImageIcon medalIcon(Color c) {
        int sz = 22;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(sz / 2f, sz / 2f);
        archive(g, 0, 0, 15, c);
        g.dispose();
        return new ImageIcon(img);
    }
}
