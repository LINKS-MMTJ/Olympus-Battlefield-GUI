package olympus;

import javax.swing.*;
import java.awt.*;

/**
 * 渐变背景面板基类。
 * 重写 paintComponent，绘制自上而下的双色线性渐变作为面板背景。
 * 设置 opaque = false 使子组件可透过半透明层叠。
 */
class GradientPanel extends JPanel {
    private final Color topColor, bottomColor;

    GradientPanel(Color top, Color bottom) {
        this.topColor = top;
        this.bottomColor = bottom;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, topColor, 0, getHeight(), bottomColor));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        // 继续绘制子组件
        super.paintComponent(g);
    }
}
