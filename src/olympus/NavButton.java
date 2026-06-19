package olympus;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 侧边导航按钮 —— 自绘图标 + 文字。
 * 选中态：金色渐变背景 + 左侧金线指示条。
 * 悬停态：半透明白色高光。
 */
class NavButton extends JButton {

    /** 图标绘制函数式接口 */
    interface IconPainter {
        void paint(Graphics2D g, float x, float y, float size, Color color);
    }

    private final IconPainter iconPainter;
    private final String label;
    private boolean selected;
    private boolean hovered;

    NavButton(String label, IconPainter icon) {
        this.label = label;
        this.iconPainter = icon;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setPreferredSize(new Dimension(180, 56));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
        });
    }

    /** 设置选中态（外部调用） */
    void setActive(boolean active) {
        this.selected = active;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        // 选中态：金色渐变背景 + 左侧指示线
        if (selected) {
            g2.setPaint(new GradientPaint(0, 0,
                new Color(242, 202, 92, 55),
                0, h,
                new Color(242, 202, 92, 15)));
            g2.fill(new RoundRectangle2D.Float(6, 4, w - 12, h - 8, 12, 12));
            g2.setColor(Theme.GOLD);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(10, 10, 10, h - 10));
        }
        // 悬停态：半透明高光
        else if (hovered) {
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(new RoundRectangle2D.Float(6, 4, w - 12, h - 8, 12, 12));
        }

        // 绘制图标
        g2.translate(30, h / 2f);
        iconPainter.paint(g2, 0, 0, 16, selected ? Theme.GOLD : Theme.TEXT_DIM);
        g2.translate(-30, -h / 2f);

        // 绘制文字
        g2.setFont(Theme.yaHei(Font.BOLD, 15));
        g2.setColor(selected ? Theme.GOLD : Theme.TEXT);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, 56, (h - fm.getHeight()) / 2f + fm.getAscent());

        g2.dispose();
    }
}
