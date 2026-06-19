package olympus;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * 自绘圆角渐变按钮。
 * 绘制流程：圆角矩形底色（竖向渐变）→ 悬停高光 → 半透明边框 → 文字。
 */
class ThemedButton extends JButton {
    private final Color gradientTop, gradientBot;
    private boolean hovered;

    ThemedButton(String text, Color c1, Color c2) {
        super(text);
        this.gradientTop = c1;
        this.gradientBot = c2;
        setFont(Theme.yaHei(Font.BOLD, 14));
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setPreferredSize(new Dimension(112, 36));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        RoundRectangle2D shape = new RoundRectangle2D.Double(
            0.5, 0.5, getWidth() - 1, getHeight() - 1, 12, 12);
        boolean en = isEnabled();

        // 禁用状态下以灰暗色绘制
        Color topC  = en ? gradientTop : new Color(80, 84, 110);
        Color botC  = en ? gradientBot : new Color(60, 64, 90);
        g2.setPaint(new GradientPaint(0, 0, topC, 0, getHeight(), botC));
        g2.fill(shape);

        // 悬停高光
        if (en && hovered) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
            g2.setColor(Color.WHITE);
            g2.fill(shape);
            g2.setComposite(AlphaComposite.SrcOver);
        }

        // 边框
        g2.setColor(new Color(255, 255, 255, en ? 70 : 40));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(shape);

        g2.dispose();
        super.paintComponent(g);   // 绘制按钮文字
    }
}
