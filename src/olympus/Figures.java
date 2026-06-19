package olympus;

import java.awt.*;
import java.awt.geom.*;

/**
 * Java2D 自绘角色形象 —— 使用 GradientPaint、RadialGradientPaint、
 * Path2D 等绘制有辨识度的神明与泰坦形象。
 *
 * [v3改动] drawGod() 增加 tier 参数，法袍顶部颜色按阶位区分。
 */
final class Figures {
    private Figures() {}

    /**
     * 绘制神明形象（中心在原点，高约 size）。
     * 包括：金色光晕 + 渐变法袍 + 头部 + 光环 + 王冠射线 + 受击闪白。
     *
     * @param g     Graphics2D 上下文
     * @param size  整体高度
     * @param flash 受击闪白强度（0~1）
     * @param tier  阶位（用于决定法袍色调） [v3新增参数]
     */
    static void drawGod(Graphics2D g, float size, float flash, String tier) {
        // ---- 金色光晕（RadialGradientPaint 径向渐变） ----
        float glowR = size * 0.62f;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(0, -size * 0.05f), glowR,
            new float[]{0f, 1f},
            new Color[]{
                new Color(255, 232, 150, 120),
                new Color(255, 220, 120, 0)
            }));
        g.fill(new Ellipse2D.Float(-glowR, -glowR - size * 0.05f, glowR * 2, glowR * 2));

        // ---- 渐变法袍（梯形 → 上窄下宽；纵向 GradientPaint） ----
        // [v3改动] 顶部颜色使用 Theme.robeTop(tier)
        float rTop  = -size * 0.05f;
        float rBot  =  size * 0.50f;
        float shW   =  size * 0.16f;   // 肩宽一半
        float bsW   =  size * 0.30f;   // 底宽一半
        Path2D robe  = new Path2D.Float();
        robe.moveTo(-shW, rTop);
        robe.lineTo( shW, rTop);
        robe.lineTo( bsW, rBot);
        robe.lineTo(-bsW, rBot);
        robe.closePath();

        g.setPaint(new GradientPaint(
            0, rTop, Theme.robeTop(tier),   // [v3] 阶位决定的顶部颜色
            0, rBot, Theme.GOLD));
        g.fill(robe);
        g.setColor(new Color(255, 236, 165, 170));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(robe);

        // ---- 头部（竖向渐变圆形） ----
        float hr = size * 0.12f;
        float hy = -size * 0.18f;
        g.setPaint(new GradientPaint(
            0, hy - hr, new Color(255, 236, 172),
            0, hy + hr, new Color(228, 188, 108)));
        g.fill(new Ellipse2D.Float(-hr, hy - hr, hr * 2, hr * 2));

        // ---- 光环（椭圆描边） ----
        g.setColor(new Color(255, 226, 124, 130));
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Float(-hr * 1.85f, hy - hr * 1.85f, hr * 3.7f, hr * 3.7f));

        // ---- 王冠射线（5 条短线） ----
        g.setColor(new Color(255, 232, 144, 210));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -2; i <= 2; i++) {
            float angle = (float) (-Math.PI / 2 + i * 0.32);
            float r1 = hr * 2.0f;
            float r2 = hr * 2.9f;
            g.draw(new Line2D.Float(
                (float) Math.cos(angle) * r1, hy + (float) Math.sin(angle) * r1,
                (float) Math.cos(angle) * r2, hy + (float) Math.sin(angle) * r2));
        }

        // ---- 受击闪白覆盖 ----
        drawFlash(g, robe, new Ellipse2D.Float(-hr * 1.1f, hy - hr * 1.1f, hr * 2.2f, hr * 2.2f), flash);
    }

    /**
     * 绘制泰坦形象（中心在原点，高约 size）。
     * 包括：暗红气场 + 宽壮躯体 + 头部 + 巨角 + 炽红双目 + 受击闪白。
     */
    static void drawTitan(Graphics2D g, float size, float flash) {
        // ---- 暗红气场 ----
        float glowR = size * 0.6f;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(0, -size * 0.05f), glowR,
            new float[]{0f, 1f},
            new Color[]{
                new Color(205, 64, 64, 110),
                new Color(120, 20, 20, 0)
            }));
        g.fill(new Ellipse2D.Float(-glowR, -glowR - size * 0.05f, glowR * 2, glowR * 2));

        // ---- 躯体（比神明更宽壮，肩膀与底边同宽） ----
        float rTop  = -size * 0.02f;
        float rBot  =  size * 0.50f;
        float shW   =  size * 0.30f;
        float bsW   =  size * 0.30f;
        Path2D body  = new Path2D.Float();
        body.moveTo(-shW, rTop);
        body.lineTo( shW, rTop);
        body.lineTo( bsW, rBot);
        body.lineTo(-bsW, rBot);
        body.closePath();

        g.setPaint(new GradientPaint(
            0, rTop, new Color(122, 32, 32),
            0, rBot, new Color(40, 12, 12)));
        g.fill(body);
        g.setColor(new Color(162, 42, 42, 160));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(body);

        // ---- 头部 ----
        float hr = size * 0.14f;
        float hy = -size * 0.16f;
        g.setPaint(new GradientPaint(
            0, hy - hr, new Color(96, 74, 74),
            0, hy + hr, new Color(52, 36, 36)));
        g.fill(new Ellipse2D.Float(-hr, hy - hr, hr * 2, hr * 2));

        // ---- 巨角（左右各一个三角形） ----
        g.setPaint(new Color(74, 54, 54));
        Path2D hornL = new Path2D.Float();
        hornL.moveTo(-hr * 0.8f, hy - hr * 0.5f);
        hornL.lineTo(-hr * 1.9f, hy - hr * 1.7f);
        hornL.lineTo(-hr * 0.3f, hy - hr * 0.9f);
        hornL.closePath();
        g.fill(hornL);
        Path2D hornR = new Path2D.Float();
        hornR.moveTo(hr * 0.8f, hy - hr * 0.5f);
        hornR.lineTo(hr * 1.9f, hy - hr * 1.7f);
        hornR.lineTo(hr * 0.3f, hy - hr * 0.9f);
        hornR.closePath();
        g.fill(hornR);

        // ---- 炽红双目 ----
        g.setColor(new Color(255, 84, 62));
        g.fill(new Ellipse2D.Float(-hr * 0.50f, hy - hr * 0.1f, hr * 0.32f, hr * 0.32f));
        g.fill(new Ellipse2D.Float( hr * 0.18f, hy - hr * 0.1f, hr * 0.32f, hr * 0.32f));

        // ---- 受击闪白覆盖 ----
        drawFlash(g, body,
            new Ellipse2D.Float(-hr * 1.2f, hy - hr * 1.2f, hr * 2.4f, hr * 2.4f), flash);
    }

    /** 受击闪白覆盖：以半透明白色填充角色局部区域，flash 控制强度 */
    private static void drawFlash(Graphics2D g, Shape body, Shape head, float flash) {
        if (flash <= 0f) return;
        g.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, Math.min(0.65f, flash * 0.6f)));
        g.setColor(Color.WHITE);
        g.fill(body);
        g.fill(head);
    }
}
