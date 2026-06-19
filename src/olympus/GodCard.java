package olympus;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * 神明卡片 —— 展示单一位神明的自绘信息卡。
 * 包含：阴影底板、阶位渐变背景、自绘神明头像、名称、阶位徽章、属性。
 *
 * [v3改动] 头像绘制传入 god.getTier()，使法袍颜色按阶位变化。
 * [v3新增] 设置 ToolTipText 提供详细信息。
 */
class GodCard extends JPanel {
    private final God god;
    private boolean hovered;

    GodCard(God god) {
        this.god = god;
        setOpaque(false);
        setPreferredSize(new Dimension(208, 178));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // [v3新增] 悬停时显示完整属性提示
        setToolTipText("<html><b>" + god.getName()
            + "</b><br>等级 " + god.getLevel() + " · " + god.getTier()
            + "<br>生命 " + god.getMaxHp()
            + "<br>攻击 0~" + god.getAttack() + "</html>");

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color tierCol = Theme.tierColor(god.getTier());
        Color bg1 = Theme.tierBg(god.getTier());
        Color bg2 = bg1.darker().darker();

        // ---- 阴影底板 ----
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(new RoundRectangle2D.Float(4, 6, w - 8, h - 8, 16, 16));

        // ---- 阶位渐变背景 ----
        g2.setPaint(new GradientPaint(0, 0, bg1, 0, h, bg2));
        g2.fill(new RoundRectangle2D.Float(2, 2, w - 6, h - 6, 16, 16));

        // ---- 顶部阶位色条 ----
        g2.setColor(tierCol);
        g2.fill(new RoundRectangle2D.Float(2, 2, w - 6, 5, 4, 4));

        // ---- 悬停高光 ----
        if (hovered) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.12f));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(2, 2, w - 6, h - 6, 16, 16));
            g2.setComposite(AlphaComposite.SrcOver);
        }

        // ---- 边框 ----
        g2.setColor(new Color(tierCol.getRed(), tierCol.getGreen(), tierCol.getBlue(), 120));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new RoundRectangle2D.Float(2, 2, w - 6, h - 6, 16, 16));

        // ---- 神明头像 ----
        // [v3改动] 传入 tier 参数
        Graphics2D ga = (Graphics2D) g2.create();
        ga.translate(w / 2f, h * 0.36f);
        Figures.drawGod(ga, 52, 0, god.getTier());
        ga.dispose();

        // ---- 名称 ----
        g2.setColor(Theme.TEXT);
        g2.setFont(Theme.yaHei(Font.BOLD, 18));
        UI.centerH(g2, god.getName(), w / 2f, h * 0.66f);

        // ---- 阶位徽章 ----
        g2.setColor(tierCol);
        g2.setFont(Theme.yaHei(Font.BOLD, 11));
        UI.centerH(g2, god.getTier() + "  Lv." + god.getLevel(), w / 2f, h * 0.74f);

        // ---- 属性 ----
        g2.setColor(Theme.TEXT_DIM);
        g2.setFont(Theme.yaHei(Font.PLAIN, 12));
        UI.centerH(g2, "生命 " + god.getMaxHp() + "   攻击 0~" + god.getAttack(), w / 2f, h * 0.86f);

        g2.dispose();
    }
}
